package edu.campus;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** PostgreSQL snapshots serialized by one revision row, including across different JVMs. */
public final class JdbcRepository implements Repository {
  private final String url, user, password;
  private final String rootCertificate;
  private volatile boolean configurationVerified;

  public JdbcRepository(String raw, String user, String password) {
    this(raw, user, password, System.getenv("DATABASE_SSL_ROOT_CERT"));
  }

  public JdbcRepository(String raw, String user, String password, String rootCertificate) {
    if (raw == null || raw.isBlank())
      throw new IllegalArgumentException("DATABASE_URL is required");
    URI uri;
    try {
      uri = URI.create(raw.startsWith("jdbc:") ? raw.substring(5) : raw);
    } catch (IllegalArgumentException invalid) {
      // Do not include a possibly credential-bearing URL in the error or its cause.
      throw new IllegalArgumentException(
          "Invalid PostgreSQL URL; keep credentials in separate environment variables");
    }
    if (uri.getScheme() == null || !Set.of("postgres", "postgresql").contains(uri.getScheme()))
      throw new IllegalArgumentException("DATABASE_URL must use PostgreSQL");
    String host = uri.getHost();
    if (host == null || uri.getFragment() != null)
      throw new IllegalArgumentException(
          "Invalid PostgreSQL endpoint; percent-encode URL characters or use separate credentials");
    if (host.contains(":") && !host.startsWith("[")) host = "[" + host + "]";
    String urlUser = null, urlPassword = null;
    if (uri.getRawUserInfo() != null) {
      String[] credentials = uri.getRawUserInfo().split(":", 2);
      // A literal + is part of URI userinfo, whereas query parameters use form decoding.
      urlUser = decode(credentials[0].replace("+", "%2B"));
      if (credentials.length == 2) urlPassword = decode(credentials[1].replace("+", "%2B"));
    }
    List<String> parameters = new ArrayList<>();
    if (uri.getRawQuery() != null) {
      for (String parameter : uri.getRawQuery().split("&")) {
        if (parameter.isEmpty()) continue;
        String[] parts = parameter.split("=", 2);
        String key = decode(parts[0]).toLowerCase(Locale.ROOT);
        String value = parts.length == 2 ? decode(parts[1]) : "";
        if (key.equals("user")) urlUser = value;
        else if (key.equals("password")) urlPassword = value;
        else if (!Set.of("ssl", "sslmode", "sslfactory", "sslhostnameverifier", "sslrootcert")
            .contains(key)) parameters.add(parameter);
      }
    }
    // pgJDBC gives URL parameters priority over Properties, so remove URL credentials
    // and TLS overrides before supplying the explicitly configured server properties.
    this.url =
        "jdbc:postgresql://"
            + host
            + (uri.getPort() > 0 ? ":" + uri.getPort() : "")
            + (uri.getRawPath().isEmpty() ? "/postgres" : uri.getRawPath())
            + (parameters.isEmpty() ? "" : "?" + String.join("&", parameters));
    this.user = user != null && !user.isBlank() ? user.strip() : urlUser;
    this.password = password != null && !password.isBlank() ? password : urlPassword;
    if (placeholder(this.user) || placeholder(this.password))
      throw new IllegalArgumentException(
          "Replace database credential placeholders or set DATABASE_USER and DATABASE_PASSWORD");
    if (rootCertificate == null || rootCertificate.isBlank()) {
      this.rootCertificate = null;
    } else {
      Path certificate;
      try {
        certificate = Path.of(rootCertificate).toAbsolutePath().normalize();
      } catch (InvalidPathException invalid) {
        throw new IllegalArgumentException(
            "DATABASE_SSL_ROOT_CERT must name a readable CA certificate file");
      }
      if (!Files.isRegularFile(certificate) || !Files.isReadable(certificate))
        throw new IllegalArgumentException(
            "DATABASE_SSL_ROOT_CERT must name a readable CA certificate file");
      this.rootCertificate = certificate.toString();
    }
  }

  private static String decode(String value) {
    try {
      return URLDecoder.decode(value, StandardCharsets.UTF_8);
    } catch (IllegalArgumentException invalid) {
      throw new IllegalArgumentException(
          "Invalid percent encoding in PostgreSQL connection parameters");
    }
  }

  private static boolean placeholder(String value) {
    return value != null
        && (value.toUpperCase(Locale.ROOT).contains("[YOUR-")
            || value.toUpperCase(Locale.ROOT).contains("[PROJECT-REF]"));
  }

  String connectionUrl() {
    return url;
  }

  Properties connectionProperties() {
    Properties p = new Properties();
    if (user != null && !user.isBlank()) p.setProperty("user", user);
    if (password != null && !password.isBlank()) p.setProperty("password", password);
    p.setProperty("sslmode", "verify-full");
    if (rootCertificate == null) {
      p.setProperty("sslfactory", "org.postgresql.ssl.DefaultJavaSSLFactory");
    } else {
      // Trust is scoped to this database connection; no global Java/OS store is changed.
      p.setProperty("sslfactory", "org.postgresql.ssl.LibPQFactory");
      p.setProperty("sslrootcert", rootCertificate);
    }
    return p;
  }

  private Connection connection() throws SQLException {
    Connection connection = DriverManager.getConnection(url, connectionProperties());
    try {
      verifyConfiguration(connection);
      return connection;
    } catch (SQLException e) {
      connection.close();
      throw e;
    }
  }

  /** Check actual connected role, grants and RLS rather than trusting deployment notes. */
  private synchronized void verifyConfiguration(Connection connection) throws SQLException {
    if (configurationVerified) return;
    String role;
    boolean bypass;
    try (Statement query = connection.createStatement();
        ResultSet result =
            query.executeQuery(
                "SELECT current_user, session_user, r.rolsuper OR r.rolbypassrls AS bypass "
                    + "FROM pg_roles r WHERE r.rolname = current_user")) {
      if (!result.next()) throw new SQLException("Unable to inspect database login role");
      role = result.getString(1);
      Set<String> browserRoles = Set.of("anon", "authenticated", "service_role");
      if (browserRoles.contains(role) || browserRoles.contains(result.getString(2))) {
        throw new SQLException(
            "JDBC requires a private server database login, not a browser API role");
      }
      bypass = result.getBoolean("bypass");
    }
    Set<String> found = new HashSet<>();
    try (Statement query = connection.createStatement();
        ResultSet result =
            query.executeQuery(
                """
SELECT c.relname, c.relrowsecurity, c.relforcerowsecurity,
       pg_get_userbyid(c.relowner) AS owner,
       coalesce(has_table_privilege(to_regrole('anon')::oid, c.oid,
         'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER'), false) AS anon_access,
       coalesce(has_table_privilege(to_regrole('authenticated')::oid, c.oid,
         'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER'), false) AS user_access
FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
WHERE n.nspname='public' AND c.relkind='r'
  AND c.relname IN ('campus_meta','students','courses','enrollments')
""")) {
      while (result.next()) {
        String table = result.getString("relname");
        found.add(table);
        if (!result.getBoolean("relrowsecurity")) {
          throw new SQLException("RLS must be enabled on public." + table);
        }
        if (result.getBoolean("anon_access") || result.getBoolean("user_access")) {
          throw new SQLException(
              "Browser roles must not have direct table grants: public." + table);
        }
        if (!bypass
            && (!role.equals(result.getString("owner"))
                || result.getBoolean("relforcerowsecurity"))) {
          throw new SQLException("Server database login must own tables or have BYPASSRLS");
        }
      }
    }
    if (!found.equals(Set.of("campus_meta", "students", "courses", "enrollments"))) {
      throw new SQLException("Required tables are missing; run database/schema.sql");
    }
    configurationVerified = true;
  }

  @Override
  public State load() throws IOException {
    try (Connection c = connection()) {
      c.setAutoCommit(false);
      c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
      try {
        State s = new State();
        try (Statement q = c.createStatement();
            ResultSet r = q.executeQuery("SELECT revision FROM campus_meta WHERE id=1")) {
          if (!r.next())
            throw new SQLException("Run database/schema.sql before starting live mode");
          s.revision = r.getLong(1);
        }
        try (Statement q = c.createStatement();
            ResultSet r = q.executeQuery("SELECT * FROM students ORDER BY id")) {
          while (r.next()) {
            Student v =
                r.getString("student_type").equals("ScholarshipStudent")
                    ? new ScholarshipStudent(
                        r.getString("id"),
                        r.getString("name"),
                        r.getString("email"),
                        r.getString("usn"),
                        r.getString("department"),
                        r.getInt("semester"))
                    : new Student(
                        r.getString("id"),
                        r.getString("name"),
                        r.getString("email"),
                        r.getString("usn"),
                        r.getString("department"),
                        r.getInt("semester"));
            s.students.put(v.getId(), v);
          }
        }
        try (Statement q = c.createStatement();
            ResultSet r = q.executeQuery("SELECT * FROM courses ORDER BY code")) {
          while (r.next()) {
            Course v =
                new Course(
                    r.getString("id"),
                    r.getString("code"),
                    r.getString("title"),
                    r.getString("description"),
                    r.getString("category"),
                    r.getInt("credits"),
                    r.getInt("capacity"),
                    r.getString("instructor"),
                    r.getString("schedule"),
                    r.getString("color"));
            s.courses.put(v.id(), v);
          }
        }
        try (Statement q = c.createStatement();
            ResultSet r = q.executeQuery("SELECT * FROM enrollments ORDER BY registered_at")) {
          while (r.next()) {
            Enrollment v =
                new Enrollment(
                    r.getString("id"),
                    r.getString("student_id"),
                    r.getString("course_id"),
                    r.getString("registered_at"),
                    r.getString("status"),
                    r.getString("grade"));
            s.enrollments.put(v.id(), v);
          }
        }
        c.commit();
        return s;
      } catch (SQLException | RuntimeException e) {
        c.rollback();
        throw e;
      }
    } catch (SQLException e) {
      throw new IOException("Database read failed; no fallback was used", e);
    }
  }

  @Override
  public void save(State s, long expected) throws IOException, RegistrationException {
    try (Connection c = connection()) {
      c.setAutoCommit(false);
      try {
        try (PreparedStatement q =
                c.prepareStatement("SELECT revision FROM campus_meta WHERE id=1 FOR UPDATE");
            ResultSet r = q.executeQuery()) {
          if (!r.next()) throw new SQLException("Database schema is missing");
          if (r.getLong(1) != expected)
            throw new RegistrationException(
                "Records changed in another request. Refresh and try again.", 409);
        }
        try (Statement q = c.createStatement()) {
          q.executeUpdate("DELETE FROM enrollments");
          q.executeUpdate("DELETE FROM students");
          q.executeUpdate("DELETE FROM courses");
        }
        try (PreparedStatement q =
            c.prepareStatement(
                "INSERT INTO students(id,name,email,usn,department,semester,student_type)"
                    + " VALUES(?,?,?,?,?,?,?)")) {
          for (Student v : s.students.values()) {
            q.setString(1, v.getId());
            q.setString(2, v.getName());
            q.setString(3, v.getEmail());
            q.setString(4, v.getUsn());
            q.setString(5, v.getDepartment());
            q.setInt(6, v.getSemester());
            q.setString(7, v.role());
            q.addBatch();
          }
          q.executeBatch();
        }
        try (PreparedStatement q =
            c.prepareStatement(
                "INSERT INTO"
                    + " courses(id,code,title,description,category,credits,capacity,instructor,schedule,color)"
                    + " VALUES(?,?,?,?,?,?,?,?,?,?)")) {
          for (Course v : s.courses.values()) {
            q.setString(1, v.id());
            q.setString(2, v.code());
            q.setString(3, v.title());
            q.setString(4, v.description());
            q.setString(5, v.category());
            q.setInt(6, v.credits());
            q.setInt(7, v.capacity());
            q.setString(8, v.instructor());
            q.setString(9, v.schedule());
            q.setString(10, v.color());
            q.addBatch();
          }
          q.executeBatch();
        }
        try (PreparedStatement q =
            c.prepareStatement(
                "INSERT INTO enrollments(id,student_id,course_id,registered_at,status,grade)"
                    + " VALUES(?,?,?,?,?,?)")) {
          for (Enrollment v : s.enrollments.values()) {
            q.setString(1, v.id());
            q.setString(2, v.studentId());
            q.setString(3, v.courseId());
            q.setString(4, v.registeredAt());
            q.setString(5, v.status());
            q.setString(6, v.grade());
            q.addBatch();
          }
          q.executeBatch();
        }
        try (PreparedStatement q =
            c.prepareStatement("UPDATE campus_meta SET revision=? WHERE id=1")) {
          q.setLong(1, s.revision);
          q.executeUpdate();
        }
        c.commit();
      } catch (SQLException | RegistrationException | RuntimeException e) {
        c.rollback();
        throw e;
      }
    } catch (SQLException e) {
      throw new IOException("Database write failed; the transaction was rolled back", e);
    }
  }
}
