package edu.campus;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Dependency-free integration assertions; throws on failure even without -ea. */
public final class DomainTest {
  private static int checks;

  private static void check(boolean ok, String label) {
    checks++;
    if (!ok) throw new AssertionError(label);
  }

  @FunctionalInterface
  interface Action {
    void run() throws Exception;
  }

  private static void rejected(int status, Action action) throws Exception {
    try {
      action.run();
      throw new AssertionError("Expected domain rejection " + status);
    } catch (RegistrationException e) {
      check(e.status() == status, "Expected " + status + ", got " + e.status());
    }
  }

  private static Map<String, Object> person(String usn) {
    return Map.of(
        "name",
        "Test " + usn,
        "email",
        usn.toLowerCase() + "@example.com",
        "usn",
        usn,
        "department",
        "CSBS",
        "semester",
        5);
  }

  public static void main(String[] args) throws Exception {
    Path dir = Files.createTempDirectory("campus-tests-");
    Path file = dir.resolve("state.json");
    try {
      StudentService service = new StudentService(new FileRepository(file));
      String a = service.saveStudent(person("TEST001")).get("id").toString(),
          b = service.saveStudent(person("TEST002")).get("id").toString();
      rejected(409, () -> service.saveStudent(person("TEST001")));
      rejected(
          400, () -> service.saveStudent(Map.of("name", "Bad", "email", "wrong", "usn", "BAD001")));
      rejected(
          400,
          () ->
              service.saveStudent(
                  Map.of(
                      "name",
                      "Bad",
                      "email",
                      "valid@example.com",
                      "usn",
                      "BAD002",
                      "semester",
                      1.5)));
      rejected(400, () -> service.saveStudent(Map.of("unknown", "field")));
      service.saveStudent(a, Map.of("name", "Renamed student"));
      check(
          service.students().stream().anyMatch(s -> s.get("name").equals("Renamed student")),
          "Student edit persists");
      String course =
          service
              .saveCourse(Map.of("code", "JAVA21", "title", "Java", "capacity", 1, "credits", 4))
              .get("id")
              .toString();
      rejected(409, () -> service.saveCourse(Map.of("code", "JAVA21", "title", "Duplicate")));
      rejected(400, () -> service.saveCourse(Map.of("code", "BAD", "title", "Bad", "capacity", 0)));
      CountDownLatch start = new CountDownLatch(1);
      AtomicInteger succeeded = new AtomicInteger(), conflicts = new AtomicInteger();
      List<Throwable> failures = Collections.synchronizedList(new ArrayList<>());
      ExecutorService pool = Executors.newFixedThreadPool(2);
      for (String student : List.of(a, b))
        pool.submit(
            () -> {
              try {
                start.await();
                service.enroll(student, course);
                succeeded.incrementAndGet();
              } catch (RegistrationException e) {
                if (e.status() == 409) conflicts.incrementAndGet();
                else failures.add(e);
              } catch (Throwable e) {
                failures.add(e);
              }
            });
      start.countDown();
      pool.shutdown();
      check(pool.awaitTermination(10, TimeUnit.SECONDS), "Concurrent tasks finish");
      check(failures.isEmpty(), "No unexpected concurrency exceptions");
      check(succeeded.get() == 1 && conflicts.get() == 1, "Exactly one request gets the last seat");
      check(
          ((Number) service.courses().getFirst().get("enrolled")).intValue() == 1,
          "Capacity never oversells");
      Map<String, Object> registration = service.enrollments().getFirst();
      String enrolledStudent = registration.get("studentId").toString(),
          registrationId = registration.get("id").toString();
      rejected(409, () -> service.enroll(enrolledStudent, course));
      rejected(404, () -> service.enroll("missing", course));
      rejected(409, () -> service.deleteStudent(enrolledStudent));
      rejected(409, () -> service.deleteCourse(course));
      service.updateEnrollment(registrationId, Map.of("status", "Completed", "grade", "A+"));
      check(
          service.records(enrolledStudent).get("totalCredits").equals(4), "Record credits correct");
      rejected(400, () -> service.updateEnrollment(registrationId, Map.of("grade", "INVALID")));
      Map<String, Object> nullGrade = new HashMap<>();
      nullGrade.put("grade", null);
      rejected(400, () -> service.updateEnrollment(registrationId, nullGrade));
      service.withdraw(registrationId);
      check(
          ((Number) service.courses().getFirst().get("enrolled")).intValue() == 0,
          "Withdrawal releases seat");
      check(service.enrollments().size() == 1, "Withdrawal preserves history");
      service.enroll(enrolledStudent, course);
      check(service.enrollments().size() == 2, "Re-enrollment creates distinct record");
      StudentService restarted = new StudentService(new FileRepository(file));
      check(
          restarted.students().size() == 2 && restarted.enrollments().size() == 2,
          "File survives restart");
      check(
          restarted.records(enrolledStudent).get("totalCredits").equals(4),
          "Withdrawn record does not duplicate credits");
      State stale = new FileRepository(file).load();
      State newer = stale.copy();
      newer.revision++;
      new FileRepository(file).save(newer, stale.revision);
      State staleWrite = stale.copy();
      staleWrite.revision++;
      rejected(409, () -> new FileRepository(file).save(staleWrite, stale.revision));
      String free = service.saveStudent(person("FREE001")).get("id").toString();
      service.deleteStudent(free);
      check(service.students().size() == 2, "Unlinked student deletion");
      String freeCourse =
          service.saveCourse(Map.of("code", "FREE", "title", "Unused course")).get("id").toString();
      service.deleteCourse(freeCourse);
      check(service.courses().size() == 1, "Unused course deletion");
      Reportable student =
          new ScholarshipStudent("x", "Scholar", "s@example.com", "SCH001", "CS", 1);
      check(
          student.summary().contains("scholarship support"),
          "Runtime polymorphism uses scholarship override");
      new JdbcRepository("postgresql://user:password@localhost:5432/postgres", "", "");
      new JdbcRepository("jdbc:postgresql://localhost:5432/postgres", "user", "password");
      checks += 2;
      jdbcConfigurationChecks();
      try {
        new JdbcRepository("https://wrong.example", "", "");
        throw new AssertionError("Accepted non-PostgreSQL URL");
      } catch (IllegalArgumentException expected) {
        checks++;
      }
      String unicode = "Hello \"world\"\n\\ Ω";
      check(
          Json.parse(Json.stringify(Map.of("text", unicode))).equals(Map.of("text", unicode)),
          "JSON escapes roundtrip");
      for (String invalid :
          List.of("{\"x\":1,\"x\":2}", "[1,]", "01", "true false", "\"bad\ntext\"")) {
        try {
          Json.parse(invalid);
          throw new AssertionError("Accepted invalid JSON");
        } catch (IllegalArgumentException expected) {
          checks++;
        }
      }
      Repository failed =
          new Repository() {
            public State load() {
              return new State();
            }

            public void save(State s, long expected) throws IOException {
              throw new IOException("Simulated disk failure");
            }
          };
      try {
        new StudentService(failed).saveStudent(person("FAIL001"));
        throw new AssertionError("Write failure was hidden");
      } catch (IOException expected) {
        checks++;
      }
      Path corrupt = dir.resolve("corrupt.json");
      Files.writeString(corrupt, "broken");
      try {
        new FileRepository(corrupt).load();
        throw new AssertionError("Corrupt storage was reset");
      } catch (IOException expected) {
        check(Files.readString(corrupt).equals("broken"), "Corrupt storage is preserved");
      }
      System.out.println(
          "PASS: "
              + checks
              + " domain, persistence, JSON, JDBC configuration and synchronized concurrency"
              + " checks.");
    } finally {
      try (var paths = Files.walk(dir)) {
        for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
      }
    }
  }

  /** Offline assertions: no network connection and no real credentials are used. */
  private static void jdbcConfigurationChecks() throws Exception {
    String endpoint = "jdbc:postgresql://pooler.example.com:5432/postgres";
    JdbcRepository query =
        new JdbcRepository(endpoint + "?user=postgres.projectref&password=url-fixture", "", "");
    check(
        query.connectionUrl().equals(endpoint)
            && query.connectionProperties().getProperty("user").equals("postgres.projectref")
            && query.connectionProperties().getProperty("password").equals("url-fixture"),
        "Session-pooler URL credentials are extracted and removed from URL");
    JdbcRepository overridden =
        new JdbcRepository(
            endpoint + "?user=wrong-role&password=[YOUR-PASSWORD]",
            "postgres.projectref",
            "env-fixture");
    check(
        overridden.connectionProperties().getProperty("user").equals("postgres.projectref")
            && overridden.connectionProperties().getProperty("password").equals("env-fixture"),
        "Explicit environment credentials override copied query placeholders");
    JdbcRepository uri =
        new JdbcRepository(
            "postgresql://url-role:url-fixture@pooler.example.com:5432/postgres",
            "postgres.projectref",
            "env-fixture");
    check(
        uri.connectionProperties().getProperty("user").equals("postgres.projectref")
            && uri.connectionProperties().getProperty("password").equals("env-fixture"),
        "Explicit credentials also override URI userinfo");
    JdbcRepository encoded =
        new JdbcRepository(
            endpoint + "?user=postgres.projectref&password=fixture%2B%26%20value", "", "");
    check(
        encoded.connectionProperties().getProperty("password").equals("fixture+& value"),
        "URL credentials are percent-decoded exactly once");
    JdbcRepository plus =
        new JdbcRepository(
            "postgres://postgres.projectref:fixture+plus@pooler.example.com:5432/postgres", "", "");
    check(
        plus.connectionProperties().getProperty("password").equals("fixture+plus"),
        "Literal plus in URI userinfo remains a plus");
    JdbcRepository options =
        new JdbcRepository(
            endpoint
                + "?user=postgres.projectref&password=fixture&connectTimeout=7&ApplicationName=Course%2026",
            "",
            "");
    check(
        options.connectionUrl().equals(endpoint + "?connectTimeout=7&ApplicationName=Course%2026"),
        "Noncredential connection parameters retain their encoding");
    JdbcRepository tls =
        new JdbcRepository(
            endpoint
                + "?sslmode=require&ssl=false&sslfactory=NonValidatingFactory&sslhostnameverifier=NoCheck",
            "postgres.projectref",
            "fixture",
            null);
    check(
        tls.connectionUrl().equals(endpoint),
        "URL parameters cannot override verified TLS settings");
    check(
        tls.connectionProperties().getProperty("sslmode").equals("verify-full"),
        "Certificate and hostname verification remain required");
    check(
        tls.connectionProperties()
            .getProperty("sslfactory")
            .equals("org.postgresql.ssl.DefaultJavaSSLFactory"),
        "TLS uses the Java trust store");
    JdbcRepository rawPassword =
        new JdbcRepository(endpoint, "postgres.projectref", " fixture +&=# ");
    check(
        rawPassword.connectionProperties().getProperty("password").equals(" fixture +&=# "),
        "Separate environment passwords are not trimmed or URL-decoded");
    try {
      new JdbcRepository(endpoint + "?user=postgres.projectref&password=[YOUR-PASSWORD]", "", "");
      throw new AssertionError("Unreplaced password placeholder accepted");
    } catch (IllegalArgumentException expected) {
      check(
          expected.getMessage().contains("placeholders"),
          "Unreplaced credentials fail before connecting");
    }
    try {
      new JdbcRepository(endpoint + "?password=private-fixture%", "", "");
      throw new AssertionError("Malformed URL accepted");
    } catch (IllegalArgumentException expected) {
      check(
          !expected.getMessage().contains("private-fixture") && expected.getCause() == null,
          "Invalid URL errors do not expose URL credentials");
    }
    JdbcRepository ipv6 =
        new JdbcRepository("jdbc:postgresql://[::1]:5432/postgres", "test", "fixture");
    check(
        ipv6.connectionUrl().equals("jdbc:postgresql://[::1]:5432/postgres"),
        "IPv6 endpoints keep exactly one bracket pair");
    try {
      new JdbcRepository("not-a-postgresql-url", "", "");
      throw new AssertionError("Missing URL scheme accepted");
    } catch (IllegalArgumentException expected) {
      check(true, "Missing URL scheme reports a configuration error");
    }
    Path rootCertificate = Path.of("database/supabase-ca.crt").toAbsolutePath().normalize();
    check(Files.isRegularFile(rootCertificate), "The project CA certificate is present");
    JdbcRepository scoped =
        new JdbcRepository(
            endpoint + "?sslmode=require&sslrootcert=untrusted-query-file.crt",
            "postgres.projectref",
            "fixture",
            rootCertificate.toString());
    check(
        scoped.connectionUrl().equals(endpoint)
            && scoped
                .connectionProperties()
                .getProperty("sslrootcert")
                .equals(rootCertificate.toString()),
        "Explicit root certificate cannot be overridden by URL parameters");
    check(
        scoped.connectionProperties().getProperty("sslmode").equals("verify-full")
            && scoped
                .connectionProperties()
                .getProperty("sslfactory")
                .equals("org.postgresql.ssl.LibPQFactory"),
        "Scoped CA configuration retains certificate and hostname verification");
    try {
      new JdbcRepository(
          endpoint,
          "postgres.projectref",
          "fixture",
          rootCertificate.resolveSibling("missing-course26-ca.crt").toString());
      throw new AssertionError("Missing explicit CA file accepted");
    } catch (IllegalArgumentException expected) {
      check(
          expected.getMessage().contains("readable CA"), "Missing CA file fails before connecting");
    }
  }
}
