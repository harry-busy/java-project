# Course26 - Java requirement code guide

Source snapshot: `6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2`. All code is read from this immutable Git commit, not reconstructed pseudocode.

Student and Course Management System - 23BS5PCJAP, B.M.S. College of Engineering, CSBS.

**Team:** Harshal Gandhi - 1BM24CB026; Anuhya G - 1BM24CB011; Anjali - 1BM24CB008; Bhavya Singh - 1BM24CB018

Line numbers refer to original repository files. PDF soft wraps repeat the source line number with a > continuation marker; they do not create new source lines. No credentials or .env files are included.

## Contents

- [Unit 1 - Classes and constructors](#unit1-classes)
- [Unit 1 - Method overloading, this and static](#unit1-overloading)
- [Unit 2 - Two inheritance links and contracts](#unit2-hierarchy)
- [Unit 2 - Actual runtime polymorphism in the console](#unit2-polymorphism)
- [Unit 3 - Package and checked domain exception](#unit3-exceptions)
- [Unit 3 - try, catch and meaningful finally cleanup](#unit3-cleanup)
- [Unit 4 - The synchronized registration critical section](#unit4-synchronization)
- [Unit 4 - Actual HTTP concurrency laboratory](#unit4-laboratory)
- [Unit 4 - Test proof and verified demonstration](#unit4-proof)
- [Unit 5 - Optional status and viva checklist](#unit5-optional)
- [Complete handwritten Java source](#appendix)

<a id="unit1-classes"></a>
## Unit 1 - Classes and constructors

Requirement: at least five classes, constructors, method overloading, and appropriate use of this and static. This snapshot has 15 handwritten main Java source files: 11 ordinary top-level class declarations, two record classes and two interfaces. Even without counting records or interfaces, the five-class threshold is satisfied.

Distinct classes to point out: Person holds identity; Student adds academic fields; ScholarshipStudent specializes behavior; StudentService owns registration rules; ConsoleApp and ApiServer provide two interfaces; FileRepository and JdbcRepository save records.

The full Student constructor first calls super(id, name, email), then assigns academic fields. The shorter constructor delegates to it using this(...), supplies a generated identifier and defaults. These are two constructors with different parameter lists; constructors have no return type.

### Two constructors, super(...), this.field and this(...)

Source: [backend/src/main/java/edu/campus/Student.java, lines 5-24](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/Student.java#L5-L24)

```java
public class Student extends Person {
  private final String usn, department;
  private final int semester;

  public Student(
      String id, String name, String email, String usn, String department, int semester) {
    super(id, name, email);
    this.usn = usn;
    this.department = department;
    this.semester = semester;
  }

  public Student(String name, String email, String usn) {
    this(UUID.randomUUID().toString(), name, email, usn, "Computer Science", 1);
  }

  @Override
  public String role() {
    return "Student";
  }
```

**Viva note:** Why use constructor delegation? It keeps common initialization in one constructor. this.usn refers to the current object field; this(...) invokes another constructor in the same class, while super(...) invokes the parent constructor.

<a id="unit1-overloading"></a>
## Unit 1 - Method overloading, this and static

The saveStudent methods have the same name but different parameter lists. The one-argument version delegates with a null ID for creation; the two-argument version handles creation or editing. The same design appears in the saveCourse pair. This is method overloading, resolved from the method signature; it is distinct from subclass overriding.

MAX_SEMESTER is static final because one class-level limit is shared by every service instance. The StudentService constructor uses this.repository to distinguish the field from the parameter. Its static main entry points are shown in the full ConsoleApp and ApiServer listings.

### Class-level constant, constructor and current-object field

Source: [backend/src/main/java/edu/campus/StudentService.java, lines 8-23](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/StudentService.java#L8-L23)

```java
public final class StudentService {
  public static final int MAX_SEMESTER = 12;
  private final Repository repository;

  public StudentService(Repository repository) {
    this.repository = Objects.requireNonNull(repository);
  }

  private State read() throws IOException {
    return repository.load();
  }

  private void commit(State state) throws IOException, RegistrationException {
    long expected = state.revision;
    state.revision++;
    repository.save(state, expected);
```

### Actual saveStudent overloads

Source: [backend/src/main/java/edu/campus/StudentService.java, lines 91-102](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/StudentService.java#L91-L102)

```java
  public synchronized Map<String, Object> saveStudent(Map<String, Object> input)
      throws IOException, RegistrationException {
    return saveStudent(null, input);
  }

  public synchronized Map<String, Object> saveStudent(String id, Map<String, Object> input)
      throws IOException, RegistrationException {
    fields(input, Set.of("name", "email", "usn", "department", "semester", "type"));
    State s = read();
    Student old = id == null ? null : student(s, id);
    Map<String, Object> m = old == null ? new HashMap<>() : old.toMap();
    m.putAll(input);
```

### Actual saveCourse overloads

Source: [backend/src/main/java/edu/campus/StudentService.java, lines 129-141](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/StudentService.java#L129-L141)

```java
  public synchronized Map<String, Object> saveCourse(Map<String, Object> m)
      throws IOException, RegistrationException {
    return saveCourse(null, m);
  }

  public synchronized Map<String, Object> saveCourse(String id, Map<String, Object> input)
      throws IOException, RegistrationException {
    fields(
        input,
        Set.of(
            "code",
            "title",
            "description",
```

**Viva note:** Can return type alone overload a method? No. Java requires different parameter lists. Why not make the repository static? Each service instance should use its configured repository; the isolated concurrency laboratory depends on this separation.

<a id="unit2-hierarchy"></a>
## Unit 2 - Two inheritance links and contracts

Requirement: inheritance at two levels plus an interface or abstract class. The actual chain is Person -> Student -> ScholarshipStudent. This gives two extends links, not two unrelated subclasses. Person is abstract and implements Reportable; Student extends Person; ScholarshipStudent extends Student.

Reportable declares the summary() contract. Person implements a general summary and leaves role() abstract. ScholarshipStudent overrides role() and summary(); its summary calls super.summary() and appends scholarship-specific information. Course also implements Reportable, although it is not in the Person inheritance hierarchy.

### Behavior contract

Source: [backend/src/main/java/edu/campus/Reportable.java, lines 1-5](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/Reportable.java#L1-L5)

```java
package edu.campus;

public interface Reportable {
  String summary();
}
```

### Abstract base class

Source: [backend/src/main/java/edu/campus/Person.java, lines 1-30](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/Person.java#L1-L30)

```java
package edu.campus;

public abstract class Person implements Reportable {
  protected final String id, name, email;

  protected Person(String id, String name, String email) {
    this.id = id;
    this.name = name;
    this.email = email;
  }

  public String getId() {
    return this.id;
  }

  public String getName() {
    return this.name;
  }

  public String getEmail() {
    return this.email;
  }

  public abstract String role();

  @Override
  public String summary() {
    return name + " (" + role() + ")";
  }
}
```

### First extends link and role override

Source: [backend/src/main/java/edu/campus/Student.java, lines 5-24](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/Student.java#L5-L24)

```java
public class Student extends Person {
  private final String usn, department;
  private final int semester;

  public Student(
      String id, String name, String email, String usn, String department, int semester) {
    super(id, name, email);
    this.usn = usn;
    this.department = department;
    this.semester = semester;
  }

  public Student(String name, String email, String usn) {
    this(UUID.randomUUID().toString(), name, email, usn, "Computer Science", 1);
  }

  @Override
  public String role() {
    return "Student";
  }
```

### Second extends link and overridden behavior

Source: [backend/src/main/java/edu/campus/ScholarshipStudent.java, lines 1-18](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/ScholarshipStudent.java#L1-L18)

```java
package edu.campus;

public final class ScholarshipStudent extends Student {
  public ScholarshipStudent(
      String id, String name, String email, String usn, String department, int semester) {
    super(id, name, email, usn, department, semester);
  }

  @Override
  public String role() {
    return "ScholarshipStudent";
  }

  @Override
  public String summary() {
    return super.summary() + " — scholarship support recorded";
  }
}
```

**Viva note:** Why an abstract class and an interface? Person shares identity state and behavior; Reportable is a contract that unrelated types such as Course can implement. A subclass may extend one class and implement interfaces.

<a id="unit2-polymorphism"></a>
## Unit 2 - Actual runtime polymorphism in the console

The console stores a Student or ScholarshipStudent object behind a Reportable reference and invokes summary(). The actual object determines the overriding implementation at runtime. Student.fromMap returns a ScholarshipStudent when persisted type is ScholarshipStudent; it otherwise returns Student.

The course menu also invokes summary() through Reportable, showing that the interface can cover unrelated model types. The domain test constructs a ScholarshipStudent behind a Reportable variable and checks that its specialized summary is used.

### Console call through an interface reference

Source: [backend/src/main/java/edu/campus/ConsoleApp.java, lines 41-46](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/ConsoleApp.java#L41-L46)

```java
            case "1" -> {
              for (Map<String, Object> m : service.students()) {
                Reportable person = Student.fromMap(m);
                System.out.println(m.get("id") + " | " + person.summary() + " | " + m.get("usn"));
              }
            }
```

### Factory preserves the concrete student type

Source: [backend/src/main/java/edu/campus/Student.java, lines 57-67](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/Student.java#L57-L67)

```java
  public static Student fromMap(Map<String, Object> m) {
    String id = m.get("id").toString(),
        name = m.get("name").toString(),
        email = m.get("email").toString(),
        usn = m.get("usn").toString(),
        department = m.get("department").toString();
    int semester = ((Number) m.get("semester")).intValue();
    return "ScholarshipStudent".equals(m.get("type"))
        ? new ScholarshipStudent(id, name, email, usn, department, semester)
        : new Student(id, name, email, usn, department, semester);
  }
```

### Course summary through the same interface

Source: [backend/src/main/java/edu/campus/ConsoleApp.java, lines 62-73](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/ConsoleApp.java#L62-L73)

```java
            case "3" -> {
              for (Map<String, Object> m : service.courses()) {
                Reportable course = Course.fromMap(m);
                System.out.println(
                    m.get("id")
                        + " | "
                        + course.summary()
                        + " | seats "
                        + m.get("enrolled")
                        + "/"
                        + m.get("capacity"));
              }
```

### Executable evidence for overriding at runtime

Source: [backend/src/test/java/edu/campus/DomainTest.java, lines 149-153](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/test/java/edu/campus/DomainTest.java#L149-L153)

```java
      Reportable student =
          new ScholarshipStudent("x", "Scholar", "s@example.com", "SCH001", "CS", 1);
      check(
          student.summary().contains("scholarship support"),
          "Runtime polymorphism uses scholarship override");
```

**Viva note:** What decides which summary() runs? The object type at runtime, not just the declared variable type. Overloading selects a signature at compile time; overriding supplies subclass behavior for that selected signature.

<a id="unit3-exceptions"></a>
## Unit 3 - Package and checked domain exception

Requirement: a user-defined package, at least one user-defined exception, and meaningful exception handling. Every application source belongs to edu.campus; the directory/package relationship is visible below and in each full listing.

RegistrationException extends Exception rather than RuntimeException, so it is checked. The compiler requires callers to catch it or declare it. Its overloaded constructors carry a message and an HTTP-oriented status, with 400 as the default.

The service validates before committing. These actual lines reject invalid student data and duplicates using throw; the method declaration includes throws. The console catches the checked exception and shows its message so the menu can continue.

### User-defined package declaration

Source: [backend/src/main/java/edu/campus/Student.java, lines 1-7](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/Student.java#L1-L7)

```java
package edu.campus;

import java.util.*;

public class Student extends Person {
  private final String usn, department;
  private final int semester;
```

### Checked exception and overloaded constructors

Source: [backend/src/main/java/edu/campus/RegistrationException.java, lines 1-19](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/RegistrationException.java#L1-L19)

```java
package edu.campus;

/** Checked domain exception: callers must handle rejected registrations explicitly. */
public final class RegistrationException extends Exception {
  private final int status;

  public RegistrationException(String message) {
    this(message, 400);
  }

  public RegistrationException(String message, int status) {
    super(message);
    this.status = status;
  }

  public int status() {
    return status;
  }
}
```

### throws declaration and meaningful throw conditions

Source: [backend/src/main/java/edu/campus/StudentService.java, lines 96-119](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/StudentService.java#L96-L119)

```java
  public synchronized Map<String, Object> saveStudent(String id, Map<String, Object> input)
      throws IOException, RegistrationException {
    fields(input, Set.of("name", "email", "usn", "department", "semester", "type"));
    State s = read();
    Student old = id == null ? null : student(s, id);
    Map<String, Object> m = old == null ? new HashMap<>() : old.toMap();
    m.putAll(input);
    String name = text(m, "name", "", 100),
        email = text(m, "email", "", 254).toLowerCase(Locale.ROOT),
        usn = text(m, "usn", "", 30).toUpperCase(Locale.ROOT),
        dept = text(m, "department", "Computer Science", 100),
        type = text(m, "type", "Student", 30);
    int semester = integer(m, "semester", 1, 1, MAX_SEMESTER);
    if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
      throw new RegistrationException("Enter a valid email address");
    if (!usn.matches("[A-Z0-9-]{3,30}"))
      throw new RegistrationException("USN must contain 3–30 letters, digits or hyphens");
    if (!Set.of("Student", "ScholarshipStudent").contains(type))
      throw new RegistrationException("Unknown student type");
    for (Student v : s.students.values())
      if (!v.getId().equals(id)
          && (v.getUsn().equalsIgnoreCase(usn) || v.getEmail().equalsIgnoreCase(email)))
        throw new RegistrationException("A student with this USN or email already exists", 409);
    String key = id == null ? UUID.randomUUID().toString() : id;
```

### Domain failure recovery in the console

Source: [backend/src/main/java/edu/campus/ConsoleApp.java, lines 151-155](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/ConsoleApp.java#L151-L155)

```java
        } catch (RegistrationException e) {
          System.out.println("Cannot complete request: " + e.getMessage());
        } catch (java.io.IOException e) {
          System.out.println("Storage unavailable. No successful save was reported.");
        }
```

**Viva note:** What is the difference between throw and throws? throw raises one exception object; throws declares that a method may propagate an exception. This project uses checked exceptions for expected registration failures and IOException for storage failures.

<a id="unit3-cleanup"></a>
## Unit 3 - try, catch and meaningful finally cleanup

The console handles registration/storage failures without claiming an unsaved change succeeded. The outer finally closes its Scanner and prints a session-close message even if input ends. The API boundary closes each HttpExchange in finally, including validation and storage failures.

FileRepository uses try-with-resources for FileChannel/FileLock and an inner finally to delete the temporary snapshot file. It compares revisions, writes the candidate file and replaces the original atomically where the filesystem supports it. Cleanup has a concrete purpose; finally is not included as an empty demonstration.

### Catch expected failures; close input in finally

Source: [backend/src/main/java/edu/campus/ConsoleApp.java, lines 151-164](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/ConsoleApp.java#L151-L164)

```java
        } catch (RegistrationException e) {
          System.out.println("Cannot complete request: " + e.getMessage());
        } catch (java.io.IOException e) {
          System.out.println("Storage unavailable. No successful save was reported.");
        }
      }
    } catch (NoSuchElementException e) {
      System.out.println("Input ended.");
    } finally {
      in.close();
      System.out.println("Session closed. Committed records remain in the configured store.");
    }
  }
}
```

### HTTP boundary translates failures and always closes the exchange

Source: [backend/src/main/java/edu/campus/ApiServer.java, lines 109-136](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/ApiServer.java#L109-L136)

```java
  }

  void handle(HttpExchange x) {
    try {
      x.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
      x.getResponseHeaders().set("Referrer-Policy", "strict-origin-when-cross-origin");
      x.getResponseHeaders().set("X-Frame-Options", "DENY");
      x.getResponseHeaders().set("Content-Security-Policy", contentSecurityPolicy);
      String path = x.getRequestURI().getPath();
      if (path.startsWith("/api/")) {
        x.getResponseHeaders().set("Cache-Control", "no-store");
        api(x, path);
      } else staticFile(x, path);
    } catch (RegistrationException e) {
      send(x, e.status(), Map.of("error", e.getMessage()));
    } catch (IllegalArgumentException e) {
      send(x, 400, Map.of("error", e.getMessage() == null ? "Invalid request" : e.getMessage()));
    } catch (Exception e) {
      System.err.println("Request failed: " + e.getClass().getSimpleName());
      send(
          x,
          503,
          Map.of(
              "error",
              "The record store is unavailable. No unsaved change was reported as successful."));
    } finally {
      x.close();
    }
```

### Resource safety and temporary-file cleanup

Source: [backend/src/main/java/edu/campus/FileRepository.java, lines 32-56](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/FileRepository.java#L32-L56)

```java
  public synchronized void save(State next, long expected)
      throws IOException, RegistrationException {
    Files.createDirectories(file.getParent());
    Path lock = file.resolveSibling(file.getFileName() + ".lock");
    try (FileChannel channel =
            FileChannel.open(lock, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        FileLock ignored = channel.lock()) {
      if (read().revision != expected)
        throw new RegistrationException(
            "Records changed in another request. Refresh and try again.", 409);
      Path temp = Files.createTempFile(file.getParent(), "campus-", ".tmp");
      try {
        Files.writeString(temp, Json.stringify(next.toMap()));
        try {
          Files.move(
              temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
          Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
      } finally {
        Files.deleteIfExists(temp);
      }
    }
  }
}
```

**Viva note:** Does finally mean the operation succeeded? No. It executes cleanup whether the try body succeeds or fails. A failed save is propagated, and the API reports storage unavailability instead of success.

<a id="unit4-synchronization"></a>
## Unit 4 - The synchronized registration critical section

The assignment makes Unit 4 mandatory only for topics marked as requiring multithreading; Topic 1 is not one of those marked topics. It is nevertheless implemented here because the user explicitly requested every circled technical feature.

enroll is synchronized on the StudentService instance. The same critical section loads the state, validates the student/course, checks existing registrations, checks capacity, creates the Enrollment and commits it. Keeping the check and commit together prevents two threads sharing this service from both taking the last seat.

An instance monitor coordinates one service object inside one JVM. It does not lock different JVMs. PostgreSQL uses a separate revision-row transaction for cross-instance conflicts; the full JdbcRepository listing shows SELECT ... FOR UPDATE, revision comparison, commit and rollback.

### Actual atomic check-and-commit operation

Source: [backend/src/main/java/edu/campus/StudentService.java, lines 188-211](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/StudentService.java#L188-L211)

```java
  public synchronized Map<String, Object> enroll(String studentId, String courseId)
      throws IOException, RegistrationException {
    State s = read();
    student(s, studentId);
    Course c = course(s, courseId);
    for (Enrollment e : s.enrollments.values())
      if (e.studentId().equals(studentId)
          && e.courseId().equals(courseId)
          && !e.status().equals("Withdrawn"))
        throw new RegistrationException("Student is already registered for this course", 409);
    if (enrolled(s, courseId) >= c.capacity())
      throw new RegistrationException("This course is full", 409);
    Enrollment e =
        new Enrollment(
            UUID.randomUUID().toString(),
            studentId,
            courseId,
            Instant.now().toString(),
            "Enrolled",
            "");
    s.enrollments.put(e.id(), e);
    commit(s);
    return e.toMap();
  }
```

**Viva note:** What goes wrong if only the insertion is synchronized? Two threads could both observe a free seat before either inserts. The validation and persistence decision must be coordinated together. What about multiple servers? They also need database-level coordination.

<a id="unit4-laboratory"></a>
## Unit 4 - Actual HTTP concurrency laboratory

POST /api/demo/concurrency accepts bounded capacity and contender counts. Demo mode uses synthetic records; live mode requires a verified allowlisted administrator (missing session 401, nonadministrator 403). The laboratory creates a temporary directory and a separate StudentService/FileRepository, creates synthetic students and one capacity-limited course, then submits genuine Java worker tasks.

CountDownLatch holds the workers until start.countDown(). Every worker calls the same isolated.enroll method. The response records the real thread name, success/rejection, domain message and measured duration; these are not staged frontend results. Futures collect task results, and the invariant checks committed registrations against the count of successes.

The finally block shuts down workers and deletes only the temporary laboratory directory. Main student/course records are not used. The complete setup and result aggregation are included in the ApiServer appendix listing.

### Administrator authorization and validated request boundary

Source: [backend/src/main/java/edu/campus/ApiServer.java, lines 176-188](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/ApiServer.java#L176-L188)

```java
  private void api(HttpExchange x, String path) throws Exception {
    String method = x.getRequestMethod();
    if (method.equals("POST") && path.equals("/api/demo/concurrency")) {
      if (live) authorize(x);
      Map<String, Object> input = body(x);
      if (!input.keySet().equals(Set.of("capacity", "contenders")))
        throw new RegistrationException("Provide capacity and contenders only");
      int capacity = demoInteger(input, "capacity", 1, 10);
      int contenders = demoInteger(input, "contenders", 2, 12);
      send(x, 200, Map.of("data", concurrencyDemo(capacity, contenders)));
      return;
    }
    if (method.equals("GET") && path.equals("/api/config")) {
```

### Isolated temporary repository and worker pool

Source: [backend/src/main/java/edu/campus/ApiServer.java, lines 376-383](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/ApiServer.java#L376-L383)

```java
  private static Map<String, Object> concurrencyDemo(int capacity, int contenders)
      throws Exception {
    Path directory = Files.createTempDirectory("course26-concurrency-");
    ExecutorService workers = Executors.newFixedThreadPool(contenders);
    try {
      StudentService isolated =
          new StudentService(new FileRepository(directory.resolve("lab.json")));
      List<String> students = new ArrayList<>();
```

### Latch, real worker calls, measured events and invariant

Source: [backend/src/main/java/edu/campus/ApiServer.java, lines 416-455](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/ApiServer.java#L416-L455)

```java
      CountDownLatch start = new CountDownLatch(1);
      List<Future<Map<String, Object>>> futures = new ArrayList<>();
      for (int i = 0; i < contenders; i++) {
        final int index = i;
        futures.add(
            workers.submit(
                () -> {
                  start.await();
                  long began = System.nanoTime();
                  String result, message;
                  try {
                    isolated.enroll(students.get(index), course);
                    result = "success";
                    message = "Registration committed to the isolated laboratory file";
                  } catch (RegistrationException error) {
                    if (error.status() != 409) throw error;
                    result = "rejected";
                    message = error.getMessage();
                  }
                  return Map.<String, Object>of(
                      "student",
                      "Lab Student " + (index + 1),
                      "thread",
                      Thread.currentThread().getName(),
                      "result",
                      result,
                      "message",
                      message,
                      "durationMs",
                      (System.nanoTime() - began) / 1_000_000.0);
                }));
      }
      start.countDown();
      List<Map<String, Object>> events = new ArrayList<>();
      for (Future<Map<String, Object>> future : futures)
        events.add(future.get(15, TimeUnit.SECONDS));
      long successes =
          events.stream().filter(event -> event.get("result").equals("success")).count();
      if (successes != isolated.enrollments().size() || successes > capacity)
        throw new IllegalStateException("Concurrency invariant failed");
```

### Worker shutdown and isolated file cleanup

Source: [backend/src/main/java/edu/campus/ApiServer.java, lines 467-475](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/ApiServer.java#L467-L475)

```java
    } finally {
      workers.shutdownNow();
      workers.awaitTermination(5, TimeUnit.SECONDS);
      try (var paths = Files.walk(directory)) {
        for (Path path : paths.sorted(Comparator.reverseOrder()).toList())
          Files.deleteIfExists(path);
      }
    }
  }
```

**Viva note:** Why use CountDownLatch? It makes the contenders start from the same gate instead of submitting an entirely sequential demonstration. Does this guarantee a particular student wins? No. Scheduling may change; the safety invariant, not winner identity, is what must remain stable.

<a id="unit4-proof"></a>
## Unit 4 - Test proof and verified demonstration

DomainTest launches two tasks for one last seat and asserts one success, one conflict and no overselling. HttpTest calls the real laboratory endpoint with capacity 1 and five contenders, checks one success/four rejections and verifies the main student records are unchanged.

Verification evidence for this snapshot: 93 local backend checks passed - 56 domain/persistence/JSON/JDBC/concurrency, 26 HTTP integration and 11 authorization checks against a mock identity provider. These are assertions and integration checks, not a claim of 93 separate test classes.

Published Java demo: https://course26-ruddy.vercel.app. Its health endpoint verified Java 21.0.13.1. The published /demo ran five contenders for one seat and returned one success and four rejections. A real local Supabase preflight verified TLS, the database password, schema and RLS checks; JDBC write/read verified six courses and zero student records. Production health confirms mode live, PostgreSQL persistence and Java 21.0.13.1; the catalogue returns six Supabase courses. Unauthenticated student, enrollment and laboratory requests return 401. The user confirmed administrator sign-in opens the live workspace. Mock authorization checks are identified separately.

### Two real threads and a last-seat invariant

Source: [backend/src/test/java/edu/campus/DomainTest.java, lines 81-108](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/test/java/edu/campus/DomainTest.java#L81-L108)

```java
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
```

### HTTP endpoint, actual result counts and isolation checks

Source: [backend/src/test/java/edu/campus/HttpTest.java, lines 162-186](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/test/java/edu/campus/HttpTest.java#L162-L186)

```java
      String studentsBefore = request(base, "/api/students", "GET", null).body();
      HttpResponse<String> race =
          request(base, "/api/demo/concurrency", "POST", "{\"capacity\":1,\"contenders\":5}");
      check(race.statusCode() == 200, "Real concurrency laboratory responds");
      Map<String, Object> result = (Map<String, Object>) Json.object(race.body()).get("data");
      check(
          ((Number) result.get("successes")).intValue() == 1
              && ((Number) result.get("rejected")).intValue() == 4,
          "Exactly one of five contenders receives the last seat");
      List<Map<String, Object>> events = (List<Map<String, Object>>) result.get("events");
      check(
          events.size() == 5
              && events.stream()
                  .allMatch(
                      event -> event.containsKey("thread") && event.containsKey("durationMs")),
          "Laboratory returns actual worker events and timings");
      check(
          request(base, "/api/students", "GET", null).body().equals(studentsBefore),
          "Laboratory does not change main student records");
      check(
          request(base, "/api/demo/concurrency", "POST", "{\"capacity\":0,\"contenders\":5}")
                  .statusCode()
              == 400,
          "Laboratory bounds are validated");
      System.out.println("PASS: " + checks + " HTTP integration checks.");
```

**Viva note:** What is proved? At most capacity registrations commit in the exercised scenarios; duplicate and storage rules also pass their checks. What is not proved? Every possible schedule, production throughput, or institution-specific workflow approvals outside this mini-project.

<a id="unit5-optional"></a>
## Unit 5 - Optional status and viva checklist

The supplied assignment labels Unit 5 optional (not mandatory) and does not specify a compulsory Unit 5 feature for this topic. No additional requirement is invented in this guide. Course and Enrollment happen to use Java records as implementation choices; this is not presented as a made-up Unit 5 grading criterion.

For the viva, open the same source snapshot used here. Point to the two Student constructors and overloaded service methods; trace Person -> Student -> ScholarshipStudent; explain Reportable and the console summary() call; show the checked RegistrationException; explain catch versus finally; and run /demo while describing synchronized, CountDownLatch and the repository boundary.

Keep the limits clear: demo mode uses synthetic file-backed records; the PostgreSQL repository has passed a real local Supabase connection and six-course write/read preflight; production health now confirms live PostgreSQL; the user confirmed administrator sign-in opens the live workspace. The web interface supplements the independently runnable Java console. The six-page project report and the slide deck are separate deliverables; this code guide is the source evidence companion.

### Optional modern Java implementation detail: a record class

Source: [backend/src/main/java/edu/campus/Course.java, lines 5-20](https://github.com/harry-busy/java-project/blob/6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2/backend/src/main/java/edu/campus/Course.java#L5-L20)

```java
public record Course(
    String id,
    String code,
    String title,
    String description,
    String category,
    int credits,
    int capacity,
    String instructor,
    String schedule,
    String color)
    implements Reportable {
  @Override
  public String summary() {
    return code + " · " + title + " · " + credits + " credits";
  }
```

**Viva note:** How should you prepare? Explain what each selected line does in this project rather than reciting definitions. The appendix contains complete handwritten Java source so the surrounding code can be reviewed without guessing what was omitted.

<a id="appendix"></a>
## Complete handwritten Java source

These full listings include all 15 main Java files and the three backend check programs. Vendor libraries, frontend bundles, build artifacts, credentials and environment files are excluded.

### backend/src/main/java/edu/campus/ApiServer.java

Snapshot `6be2051` - lines 1-476 - normalized-text SHA-256 `95e5090a9997036dc1faf9a3c9d56db73eea0702f1fbf90a8d81a76d2a577832`.

```java
package edu.campus;

import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

public final class ApiServer {
  private final StudentService service;
  private final boolean live;
  private final String supabase, key;
  private final Set<String> admins;
  private final Path frontend;
  private final String contentSecurityPolicy;
  private final HttpClient client =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

  public ApiServer(StudentService service, boolean live, Path frontend) {
    this.service = service;
    this.live = live;
    this.frontend = frontend.toAbsolutePath().normalize();
    this.supabase = env("SUPABASE_URL", "").replaceAll("/+$", "");
    this.key = env("SUPABASE_ANON_KEY", env("SUPABASE_PUBLISHABLE_KEY", ""));
    if (live && (key.startsWith("sb_secret_") || serviceRoleKey(key)))
      throw new IllegalStateException(
          "Use a publishable/anon Supabase key, never a service-role key");
    this.admins =
        new HashSet<>(
            Arrays.stream(env("ADMIN_USER_IDS", "").split(","))
                .map(String::strip)
                .filter(s -> !s.isBlank())
                .toList());
    if (live && (supabase.isBlank() || key.isBlank() || admins.isEmpty()))
      throw new IllegalStateException(
          "Live mode requires SUPABASE_URL, SUPABASE_ANON_KEY and ADMIN_USER_IDS");
    String authOrigin = "";
    if (live) {
      URI endpoint = URI.create(supabase);
      if (!Set.of("http", "https").contains(endpoint.getScheme())
          || endpoint.getHost() == null
          || endpoint.getUserInfo() != null) {
        throw new IllegalStateException("SUPABASE_URL must be a valid HTTP(S) origin");
      }
      authOrigin = " " + endpoint.getScheme() + "://" + endpoint.getRawAuthority();
    }
    this.contentSecurityPolicy =
        "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; "
            + "img-src 'self' data: blob:; font-src 'self' data:; media-src 'self' blob:; "
            + "connect-src 'self'"
            + authOrigin
            + "; object-src 'none'; base-uri 'self'; "
            + "frame-ancestors 'none'; form-action 'self'";
  }

  private static boolean serviceRoleKey(String key) {
    try {
      String[] parts = key.split("\\.");
      return parts.length == 3
          && "service_role"
              .equals(
                  Json.object(
                          new String(
                              Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8))
                      .get("role"));
    } catch (RuntimeException e) {
      return false;
    }
  }

  public static String env(String key, String fallback) {
    return System.getenv().getOrDefault(key, fallback);
  }

  public static void main(String[] args) throws Exception {
    boolean live = env("APP_MODE", "demo").equals("live");
    if (!Set.of("demo", "live").contains(env("APP_MODE", "demo")))
      throw new IllegalStateException("APP_MODE must be demo or live");
    if (!live && !env("DATABASE_URL", "").isBlank())
      throw new IllegalStateException("Set APP_MODE=live to use DATABASE_URL");
    Repository repository;
    if (live) {
      String url = env("DATABASE_URL", "");
      if (url.isBlank()) throw new IllegalStateException("Live mode requires DATABASE_URL");
      repository = new JdbcRepository(url, env("DATABASE_USER", ""), env("DATABASE_PASSWORD", ""));
    } else repository = new FileRepository(Path.of(env("DATA_FILE", "data/demo.json")));
    StudentService service = new StudentService(repository);
    if (!live) service.seedDemo();
    else service.courses();
    ApiServer app = new ApiServer(service, live, Path.of(env("FRONTEND_DIR", "frontend")));
    HttpServer server =
        HttpServer.create(new InetSocketAddress(Integer.parseInt(env("PORT", "8080"))), 0);
    server.createContext("/", app::handle);
    server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
    Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(1)));
    server.start();
    System.out.println(
        "Campus API listening on port "
            + server.getAddress().getPort()
            + " ("
            + (live
                ? "live PostgreSQL; authenticated administrators"
                : "synthetic demo; local file persistence")
            + ")");
  }

  void handle(HttpExchange x) {
    try {
      x.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
      x.getResponseHeaders().set("Referrer-Policy", "strict-origin-when-cross-origin");
      x.getResponseHeaders().set("X-Frame-Options", "DENY");
      x.getResponseHeaders().set("Content-Security-Policy", contentSecurityPolicy);
      String path = x.getRequestURI().getPath();
      if (path.startsWith("/api/")) {
        x.getResponseHeaders().set("Cache-Control", "no-store");
        api(x, path);
      } else staticFile(x, path);
    } catch (RegistrationException e) {
      send(x, e.status(), Map.of("error", e.getMessage()));
    } catch (IllegalArgumentException e) {
      send(x, 400, Map.of("error", e.getMessage() == null ? "Invalid request" : e.getMessage()));
    } catch (Exception e) {
      System.err.println("Request failed: " + e.getClass().getSimpleName());
      send(
          x,
          503,
          Map.of(
              "error",
              "The record store is unavailable. No unsaved change was reported as successful."));
    } finally {
      x.close();
    }
  }

  private void authorize(HttpExchange x) throws Exception {
    if (!live) return;
    String auth = x.getRequestHeaders().getFirst("Authorization");
    if (auth == null || !auth.startsWith("Bearer ") || auth.length() > 8192)
      throw new RegistrationException("Sign in to access student records", 401);
    HttpRequest req =
        HttpRequest.newBuilder(URI.create(supabase + "/auth/v1/user"))
            .timeout(Duration.ofSeconds(15))
            .header("apikey", key)
            .header("Authorization", auth)
            .GET()
            .build();
    HttpResponse<String> response = client.send(req, HttpResponse.BodyHandlers.ofString());
    if (response.statusCode() != 200)
      throw new RegistrationException("Your session has expired. Sign in again.", 401);
    Map<String, Object> user = Json.object(response.body());
    if (!admins.contains(Objects.toString(user.get("id"), "")))
      throw new RegistrationException("This account is not an authorized administrator", 403);
  }

  private static Map<String, Object> body(HttpExchange x)
      throws IOException, RegistrationException {
    String ct = x.getRequestHeaders().getFirst("Content-Type");
    if (ct == null || !ct.toLowerCase(Locale.ROOT).startsWith("application/json"))
      throw new RegistrationException("Content-Type must be application/json", 415);
    byte[] bytes = x.getRequestBody().readNBytes(65537);
    if (bytes.length > 65536) throw new RegistrationException("Request body is too large", 413);
    return Json.object(new String(bytes, StandardCharsets.UTF_8));
  }

  private static String required(Map<String, Object> m, String field) throws RegistrationException {
    Object v = m.get(field);
    if (!(v instanceof String s) || s.isBlank())
      throw new RegistrationException(field + " is required");
    return s;
  }

  private void api(HttpExchange x, String path) throws Exception {
    String method = x.getRequestMethod();
    if (method.equals("POST") && path.equals("/api/demo/concurrency")) {
      if (live) authorize(x);
      Map<String, Object> input = body(x);
      if (!input.keySet().equals(Set.of("capacity", "contenders")))
        throw new RegistrationException("Provide capacity and contenders only");
      int capacity = demoInteger(input, "capacity", 1, 10);
      int contenders = demoInteger(input, "contenders", 2, 12);
      send(x, 200, Map.of("data", concurrencyDemo(capacity, contenders)));
      return;
    }
    if (method.equals("GET") && path.equals("/api/config")) {
      send(
          x,
          200,
          Map.of(
              "data",
              Map.of(
                  "mode",
                  live ? "live" : "demo",
                  "supabaseUrl",
                  live ? supabase : "",
                  "supabasePublishableKey",
                  live ? key : "")));
      return;
    }
    if (method.equals("GET") && path.equals("/api/health")) {
      service.courses();
      send(
          x,
          200,
          Map.of(
              "data",
              Map.of(
                  "status",
                  "ok",
                  "mode",
                  live ? "live" : "demo",
                  "persistence",
                  live ? "PostgreSQL" : "local file",
                  "javaVersion",
                  System.getProperty("java.version"))));
      return;
    }
    if (method.equals("GET") && path.equals("/api/courses")) {
      send(x, 200, Map.of("data", service.courses()));
      return;
    }
    authorize(x);
    Object result = null;
    int status = 200;
    String[] parts = path.split("/");
    String id = parts.length == 4 ? parts[3] : null;
    if (path.equals("/api/students") && method.equals("GET")) result = service.students();
    else if (path.equals("/api/students") && method.equals("POST")) {
      result = service.saveStudent(body(x));
      status = 201;
    } else if (parts.length == 4 && parts[2].equals("students") && method.equals("PATCH"))
      result = service.saveStudent(id, body(x));
    else if (parts.length == 4 && parts[2].equals("students") && method.equals("DELETE")) {
      service.deleteStudent(id);
      result = Map.of("deleted", true);
    } else if (path.equals("/api/courses") && method.equals("POST")) {
      result = service.saveCourse(body(x));
      status = 201;
    } else if (parts.length == 4 && parts[2].equals("courses") && method.equals("PATCH"))
      result = service.saveCourse(id, body(x));
    else if (parts.length == 4 && parts[2].equals("courses") && method.equals("DELETE")) {
      service.deleteCourse(id);
      result = Map.of("deleted", true);
    } else if (path.equals("/api/enrollments") && method.equals("GET"))
      result = service.enrollments();
    else if (path.equals("/api/enrollments") && method.equals("POST")) {
      Map<String, Object> b = body(x);
      if (!b.keySet().equals(Set.of("studentId", "courseId")))
        throw new RegistrationException("Provide studentId and courseId only");
      result = service.enroll(required(b, "studentId"), required(b, "courseId"));
      status = 201;
    } else if (parts.length == 4 && parts[2].equals("enrollments") && method.equals("PATCH"))
      result = service.updateEnrollment(id, body(x));
    else if (parts.length == 4 && parts[2].equals("enrollments") && method.equals("DELETE")) {
      service.withdraw(id);
      result = Map.of("withdrawn", true);
    } else if (path.equals("/api/records") && method.equals("GET")) {
      String query = x.getRequestURI().getRawQuery(), studentId = null;
      if (query != null)
        for (String pair : query.split("&")) {
          String[] kv = pair.split("=", 2);
          if (URLDecoder.decode(kv[0], StandardCharsets.UTF_8).equals("studentId")
              && kv.length == 2) studentId = URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
        }
      if (studentId == null) throw new RegistrationException("Choose a student to view records");
      result = service.records(studentId);
    } else throw new RegistrationException("API route or method not found", 404);
    send(x, status, Map.of("data", result));
  }

  private void staticFile(HttpExchange x, String path) throws IOException, RegistrationException {
    if (!x.getRequestMethod().equals("GET") && !x.getRequestMethod().equals("HEAD"))
      throw new RegistrationException("Method not allowed", 405);
    Path file = frontend.resolve(path.startsWith("/") ? path.substring(1) : path).normalize();
    if (!file.startsWith(frontend)) throw new RegistrationException("Not found", 404);
    String page =
        switch (path.replaceAll("/$", "")) {
          case "" -> "reference-home.html";
          case "/courses" -> "reference-catalog.html";
          case "/about" -> "reference-about.html";
          case "/demo" -> "demo.html";
          default -> path.startsWith("/courses/") ? "reference-course.html" : "";
        };
    if (!page.isEmpty() && Files.isRegularFile(frontend.resolve(page)))
      file = frontend.resolve(page);
    if (Files.isDirectory(file)) file = file.resolve("index.html");
    if (!Files.isRegularFile(file)) {
      if (path.contains(".")) throw new RegistrationException("Not found", 404);
      file = frontend.resolve("index.html");
    }
    if (!Files.isRegularFile(file))
      throw new RegistrationException("Frontend has not been built", 404);
    String name = file.getFileName().toString();
    String extension = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    String type =
        switch (extension) {
          case "html" -> "text/html; charset=utf-8";
          case "css" -> "text/css; charset=utf-8";
          case "js" -> "text/javascript; charset=utf-8";
          case "svg" -> "image/svg+xml";
          case "png" -> "image/png";
          case "webp" -> "image/webp";
          case "jpg", "jpeg" -> "image/jpeg";
          case "avif" -> "image/avif";
          case "ico" -> "image/x-icon";
          case "mp4" -> "video/mp4";
          case "woff" -> "font/woff";
          case "woff2" -> "font/woff2";
          case "otf" -> "font/otf";
          default -> "application/octet-stream";
        };
    x.getResponseHeaders().set("Content-Type", type);
    x.getResponseHeaders().set("Cache-Control", "no-cache");
    if (name.startsWith("reference-") && extension.equals("html")) {
      String nonce = UUID.randomUUID().toString().replace("-", "");
      String policy =
          contentSecurityPolicy
              .replace("script-src 'self'", "script-src 'self' 'nonce-" + nonce + "'")
              .replace(
                  "img-src 'self' data: blob:",
                  "img-src 'self' data: blob: https://cdn.prod.website-files.com")
              .replace(
                  "font-src 'self' data:",
                  "font-src 'self' data: https://cdn.prod.website-files.com")
              .replace(
                  "media-src 'self' blob:",
                  "media-src 'self' blob: https://cdn.prod.website-files.com");
      x.getResponseHeaders().set("Content-Security-Policy", policy);
      byte[] html =
          Files.readString(file, StandardCharsets.UTF_8)
              .replace("<script", "<script nonce=\"" + nonce + "\"")
              .getBytes(StandardCharsets.UTF_8);
      if (x.getRequestMethod().equals("HEAD")) x.sendResponseHeaders(200, -1);
      else {
        x.sendResponseHeaders(200, html.length);
        x.getResponseBody().write(html);
      }
      return;
    }
    if (x.getRequestMethod().equals("HEAD")) {
      x.sendResponseHeaders(200, -1);
      return;
    }
    x.sendResponseHeaders(200, Files.size(file));
    Files.copy(file, x.getResponseBody());
  }

  private static void send(HttpExchange x, int status, Object value) {
    try {
      byte[] bytes = Json.stringify(value).getBytes(StandardCharsets.UTF_8);
      x.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
      x.sendResponseHeaders(status, bytes.length);
      x.getResponseBody().write(bytes);
    } catch (IOException ignored) {
      /* Disconnected clients must not crash other requests. */
    }
  }

  private static int demoInteger(Map<String, Object> input, String key, int min, int max)
      throws RegistrationException {
    Object value = input.get(key);
    try {
      if (!(value instanceof Number)) throw new ArithmeticException();
      int number = new java.math.BigDecimal(value.toString()).intValueExact();
      if (number < min || number > max) throw new ArithmeticException();
      return number;
    } catch (RuntimeException error) {
      throw new RegistrationException(key + " must be an integer from " + min + " to " + max);
    }
  }

  /** An actual last-seat race against an isolated copy of the same production domain service. */
  private static Map<String, Object> concurrencyDemo(int capacity, int contenders)
      throws Exception {
    Path directory = Files.createTempDirectory("course26-concurrency-");
    ExecutorService workers = Executors.newFixedThreadPool(contenders);
    try {
      StudentService isolated =
          new StudentService(new FileRepository(directory.resolve("lab.json")));
      List<String> students = new ArrayList<>();
      for (int i = 1; i <= contenders; i++) {
        students.add(
            isolated
                .saveStudent(
                    Map.of(
                        "name",
                        "Lab Student " + i,
                        "email",
                        "lab" + i + "@example.com",
                        "usn",
                        "LAB" + String.format("%03d", i),
                        "department",
                        "Concurrency Laboratory",
                        "semester",
                        1))
                .get("id")
                .toString());
      }
      String course =
          isolated
              .saveCourse(
                  Map.of(
                      "code",
                      "LABJAVA",
                      "title",
                      "Java Concurrency Laboratory",
                      "capacity",
                      capacity,
                      "credits",
                      1))
              .get("id")
              .toString();
      CountDownLatch start = new CountDownLatch(1);
      List<Future<Map<String, Object>>> futures = new ArrayList<>();
      for (int i = 0; i < contenders; i++) {
        final int index = i;
        futures.add(
            workers.submit(
                () -> {
                  start.await();
                  long began = System.nanoTime();
                  String result, message;
                  try {
                    isolated.enroll(students.get(index), course);
                    result = "success";
                    message = "Registration committed to the isolated laboratory file";
                  } catch (RegistrationException error) {
                    if (error.status() != 409) throw error;
                    result = "rejected";
                    message = error.getMessage();
                  }
                  return Map.<String, Object>of(
                      "student",
                      "Lab Student " + (index + 1),
                      "thread",
                      Thread.currentThread().getName(),
                      "result",
                      result,
                      "message",
                      message,
                      "durationMs",
                      (System.nanoTime() - began) / 1_000_000.0);
                }));
      }
      start.countDown();
      List<Map<String, Object>> events = new ArrayList<>();
      for (Future<Map<String, Object>> future : futures)
        events.add(future.get(15, TimeUnit.SECONDS));
      long successes =
          events.stream().filter(event -> event.get("result").equals("success")).count();
      if (successes != isolated.enrollments().size() || successes > capacity)
        throw new IllegalStateException("Concurrency invariant failed");
      return Map.of(
          "capacity",
          capacity,
          "contenders",
          contenders,
          "successes",
          successes,
          "rejected",
          contenders - successes,
          "events",
          events);
    } finally {
      workers.shutdownNow();
      workers.awaitTermination(5, TimeUnit.SECONDS);
      try (var paths = Files.walk(directory)) {
        for (Path path : paths.sorted(Comparator.reverseOrder()).toList())
          Files.deleteIfExists(path);
      }
    }
  }
}
```

### backend/src/main/java/edu/campus/ConsoleApp.java

Snapshot `6be2051` - lines 1-164 - normalized-text SHA-256 `4979e58fb93dd465e890e0237473dd4e66c8c0045c78691980cb97447f423fac`.

```java
package edu.campus;

import java.nio.file.Path;
import java.util.*;

/** Independently runnable console application required by the assignment. */
public final class ConsoleApp {
  private static String prompt(Scanner in, String label) {
    System.out.print(label + ": ");
    return in.nextLine().strip();
  }

  public static void main(String[] args) throws Exception {
    boolean live = ApiServer.env("APP_MODE", "demo").equals("live");
    Repository repository =
        live
            ? new JdbcRepository(
                ApiServer.env("DATABASE_URL", ""),
                ApiServer.env("DATABASE_USER", ""),
                ApiServer.env("DATABASE_PASSWORD", ""))
            : new FileRepository(Path.of(ApiServer.env("DATA_FILE", "data/demo.json")));
    StudentService service = new StudentService(repository);
    if (!live) service.seedDemo();
    Scanner in = new Scanner(System.in);
    try {
      System.out.println("CAMPUS / Student and Course Management");
      System.out.println(
          live
              ? "Live database · trusted local console access"
              : "Synthetic demo · data is saved to the local file");
      boolean open = true;
      while (open) {
        System.out.println(
            "\n"
                + "1 Students   2 Add student   3 Courses   4 Add course\n"
                + "5 Enroll     6 Withdraw      7 Records   8 Edit student\n"
                + "9 Grade      10 Delete student   11 Edit course   12 Delete course   0 Exit");
        String choice = prompt(in, "Choose");
        try {
          switch (choice) {
            case "1" -> {
              for (Map<String, Object> m : service.students()) {
                Reportable person = Student.fromMap(m);
                System.out.println(m.get("id") + " | " + person.summary() + " | " + m.get("usn"));
              }
            }
            case "2" ->
                System.out.println(
                    Json.stringify(
                        service.saveStudent(
                            Map.of(
                                "name",
                                prompt(in, "Full name"),
                                "email",
                                prompt(in, "Email"),
                                "usn",
                                prompt(in, "USN"),
                                "department",
                                prompt(in, "Department"),
                                "semester",
                                prompt(in, "Semester")))));
            case "3" -> {
              for (Map<String, Object> m : service.courses()) {
                Reportable course = Course.fromMap(m);
                System.out.println(
                    m.get("id")
                        + " | "
                        + course.summary()
                        + " | seats "
                        + m.get("enrolled")
                        + "/"
                        + m.get("capacity"));
              }
            }
            case "4" ->
                System.out.println(
                    Json.stringify(
                        service.saveCourse(
                            Map.of(
                                "code",
                                prompt(in, "Code"),
                                "title",
                                prompt(in, "Title"),
                                "credits",
                                prompt(in, "Credits"),
                                "capacity",
                                prompt(in, "Capacity")))));
            case "5" ->
                System.out.println(
                    Json.stringify(
                        service.enroll(prompt(in, "Student ID"), prompt(in, "Course ID"))));
            case "6" -> {
              service.withdraw(prompt(in, "Enrollment ID"));
              System.out.println("Registration withdrawn; its history is preserved.");
            }
            case "7" ->
                System.out.println(Json.stringify(service.records(prompt(in, "Student ID"))));
            case "8" -> {
              String id = prompt(in, "Student ID");
              System.out.println(
                  Json.stringify(
                      service.saveStudent(
                          id,
                          Map.of(
                              "name",
                              prompt(in, "Full name"),
                              "email",
                              prompt(in, "Email"),
                              "usn",
                              prompt(in, "USN"),
                              "department",
                              prompt(in, "Department"),
                              "semester",
                              prompt(in, "Semester")))));
            }
            case "9" ->
                System.out.println(
                    Json.stringify(
                        service.updateEnrollment(
                            prompt(in, "Enrollment ID"),
                            Map.of(
                                "grade",
                                prompt(in, "Grade (O/A+/A/B+/B/C/P/F)"),
                                "status",
                                prompt(in, "Status (Enrolled/Completed/Withdrawn)")))));
            case "10" -> {
              service.deleteStudent(prompt(in, "Student ID"));
              System.out.println("Student deleted.");
            }
            case "11" -> {
              String id = prompt(in, "Course ID");
              System.out.println(
                  Json.stringify(
                      service.saveCourse(
                          id,
                          Map.of(
                              "title",
                              prompt(in, "Title"),
                              "capacity",
                              prompt(in, "Capacity"),
                              "credits",
                              prompt(in, "Credits")))));
            }
            case "12" -> {
              service.deleteCourse(prompt(in, "Course ID"));
              System.out.println("Course deleted.");
            }
            case "0" -> open = false;
            default -> System.out.println("Choose one of the displayed menu numbers.");
          }
        } catch (RegistrationException e) {
          System.out.println("Cannot complete request: " + e.getMessage());
        } catch (java.io.IOException e) {
          System.out.println("Storage unavailable. No successful save was reported.");
        }
      }
    } catch (NoSuchElementException e) {
      System.out.println("Input ended.");
    } finally {
      in.close();
      System.out.println("Session closed. Committed records remain in the configured store.");
    }
  }
}
```

### backend/src/main/java/edu/campus/Course.java

Snapshot `6be2051` - lines 1-60 - normalized-text SHA-256 `a1a2121e0cd2ad11c9d4ddcb3c3b334556973fbff43583d3a25261cdfaeed54a`.

```java
package edu.campus;

import java.util.*;

public record Course(
    String id,
    String code,
    String title,
    String description,
    String category,
    int credits,
    int capacity,
    String instructor,
    String schedule,
    String color)
    implements Reportable {
  @Override
  public String summary() {
    return code + " · " + title + " · " + credits + " credits";
  }

  public Map<String, Object> toMap() {
    return new LinkedHashMap<>(
        Map.of(
            "id",
            id,
            "code",
            code,
            "title",
            title,
            "description",
            description,
            "category",
            category,
            "credits",
            credits,
            "capacity",
            capacity,
            "instructor",
            instructor,
            "schedule",
            schedule,
            "color",
            color));
  }

  public static Course fromMap(Map<String, Object> m) {
    return new Course(
        m.get("id").toString(),
        m.get("code").toString(),
        m.get("title").toString(),
        m.get("description").toString(),
        m.get("category").toString(),
        ((Number) m.get("credits")).intValue(),
        ((Number) m.get("capacity")).intValue(),
        m.get("instructor").toString(),
        m.get("schedule").toString(),
        m.get("color").toString());
  }
}
```

### backend/src/main/java/edu/campus/Enrollment.java

Snapshot `6be2051` - lines 1-37 - normalized-text SHA-256 `88fc342f8d6544da27376eded9f38c35d8852e2a76dca57b2ef2c8e9d1eae005`.

```java
package edu.campus;

import java.util.*;

public record Enrollment(
    String id,
    String studentId,
    String courseId,
    String registeredAt,
    String status,
    String grade) {
  public Map<String, Object> toMap() {
    return Map.of(
        "id",
        id,
        "studentId",
        studentId,
        "courseId",
        courseId,
        "registeredAt",
        registeredAt,
        "status",
        status,
        "grade",
        grade);
  }

  public static Enrollment fromMap(Map<String, Object> m) {
    return new Enrollment(
        m.get("id").toString(),
        m.get("studentId").toString(),
        m.get("courseId").toString(),
        m.get("registeredAt").toString(),
        m.get("status").toString(),
        m.get("grade").toString());
  }
}
```

### backend/src/main/java/edu/campus/FileRepository.java

Snapshot `6be2051` - lines 1-56 - normalized-text SHA-256 `fffd11b70d9eac5641968ca305e2c2d2f790be64bd14dd08c49102142f0321b7`.

```java
package edu.campus;

import java.io.*;
import java.nio.channels.*;
import java.nio.file.*;

/**
 * Atomic file snapshots plus an OS lock; no successful write is acknowledged before persistence.
 */
public final class FileRepository implements Repository {
  private final Path file;

  public FileRepository(Path file) {
    this.file = file.toAbsolutePath();
  }

  @Override
  public synchronized State load() throws IOException {
    return read();
  }

  private State read() throws IOException {
    if (!Files.exists(file)) return new State();
    try {
      return State.fromMap(Json.object(Files.readString(file)));
    } catch (RuntimeException e) {
      throw new IOException("Stored data is invalid; the original file was preserved", e);
    }
  }

  @Override
  public synchronized void save(State next, long expected)
      throws IOException, RegistrationException {
    Files.createDirectories(file.getParent());
    Path lock = file.resolveSibling(file.getFileName() + ".lock");
    try (FileChannel channel =
            FileChannel.open(lock, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        FileLock ignored = channel.lock()) {
      if (read().revision != expected)
        throw new RegistrationException(
            "Records changed in another request. Refresh and try again.", 409);
      Path temp = Files.createTempFile(file.getParent(), "campus-", ".tmp");
      try {
        Files.writeString(temp, Json.stringify(next.toMap()));
        try {
          Files.move(
              temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
          Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
      } finally {
        Files.deleteIfExists(temp);
      }
    }
  }
}
```

### backend/src/main/java/edu/campus/JdbcRepository.java

Snapshot `6be2051` - lines 1-351 - normalized-text SHA-256 `65751da868c068a812305c086daf026e3db09d6bbddd9fda7ef0ff5d566b2fbe`.

```java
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
```

### backend/src/main/java/edu/campus/Json.java

Snapshot `6be2051` - lines 1-197 - normalized-text SHA-256 `33dbcc06f75caace9ec0cf171fa3282bbea2152cb7b48f520cb71f340918f501`.

```java
package edu.campus;

import java.util.*;

/** Small strict JSON codec, keeping the classroom build dependency free. */
public final class Json {
  private Json() {}

  public static Object parse(String source) {
    Parser p = new Parser(source);
    Object result = p.value();
    p.space();
    if (p.i != source.length()) throw new IllegalArgumentException("Unexpected JSON content");
    return result;
  }

  @SuppressWarnings("unchecked")
  public static Map<String, Object> object(String source) {
    Object v = parse(source);
    if (!(v instanceof Map)) throw new IllegalArgumentException("A JSON object is required");
    return (Map<String, Object>) v;
  }

  public static String stringify(Object value) {
    if (value == null) return "null";
    if (value instanceof String s) {
      StringBuilder b = new StringBuilder("\"");
      for (char c : s.toCharArray())
        switch (c) {
          case '"' -> b.append("\\\"");
          case '\\' -> b.append("\\\\");
          case '\n' -> b.append("\\n");
          case '\r' -> b.append("\\r");
          case '\t' -> b.append("\\t");
          default -> {
            if (c < 32) b.append(String.format("\\u%04x", (int) c));
            else b.append(c);
          }
        }
      return b.append('"').toString();
    }
    if (value instanceof Number || value instanceof Boolean) return value.toString();
    if (value instanceof Map<?, ?> m) {
      StringJoiner j = new StringJoiner(",", "{", "}");
      m.forEach((k, v) -> j.add(stringify(k.toString()) + ":" + stringify(v)));
      return j.toString();
    }
    if (value instanceof Iterable<?> a) {
      StringJoiner j = new StringJoiner(",", "[", "]");
      a.forEach(v -> j.add(stringify(v)));
      return j.toString();
    }
    throw new IllegalArgumentException("Unsupported JSON type: " + value.getClass());
  }

  private static final class Parser {
    final String s;
    int i;
    int depth;

    Parser(String s) {
      this.s = Objects.requireNonNull(s);
    }

    void space() {
      while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
    }

    char take() {
      if (i >= s.length()) throw new IllegalArgumentException("Incomplete JSON");
      return s.charAt(i++);
    }

    Object value() {
      space();
      if (++depth > 64) throw new IllegalArgumentException("JSON nesting is too deep");
      try {
        if (i >= s.length()) throw new IllegalArgumentException("Missing JSON value");
        char c = s.charAt(i);
        if (c == '"') return string();
        if (c == '{') return object();
        if (c == '[') return array();
        if (s.startsWith("true", i)) {
          i += 4;
          return true;
        }
        if (s.startsWith("false", i)) {
          i += 5;
          return false;
        }
        if (s.startsWith("null", i)) {
          i += 4;
          return null;
        }
        int start = i;
        if (c == '-') i++;
        if (i < s.length() && s.charAt(i) == '0') i++;
        else {
          int digits = i;
          while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
          if (i == digits) throw new IllegalArgumentException("Invalid JSON number");
        }
        if (i < s.length() && s.charAt(i) == '.') {
          i++;
          int digits = i;
          while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
          if (i == digits) throw new IllegalArgumentException("Invalid decimal");
        }
        if (i < s.length() && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
          i++;
          if (i < s.length() && (s.charAt(i) == '+' || s.charAt(i) == '-')) i++;
          int digits = i;
          while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
          if (i == digits) throw new IllegalArgumentException("Invalid exponent");
        }
        String n = s.substring(start, i);
        try {
          return new java.math.BigDecimal(n);
        } catch (NumberFormatException e) {
          throw new IllegalArgumentException("Invalid JSON value");
        }
      } finally {
        depth--;
      }
    }

    String string() {
      if (take() != '"') throw new IllegalArgumentException("Expected string");
      StringBuilder b = new StringBuilder();
      while (true) {
        char c = take();
        if (c == '"') return b.toString();
        if (c < 32) throw new IllegalArgumentException("Unescaped control character");
        if (c == '\\') {
          char e = take();
          switch (e) {
            case '"', '\\', '/' -> b.append(e);
            case 'b' -> b.append('\b');
            case 'f' -> b.append('\f');
            case 'n' -> b.append('\n');
            case 'r' -> b.append('\r');
            case 't' -> b.append('\t');
            case 'u' -> {
              if (i + 4 > s.length()) throw new IllegalArgumentException("Invalid unicode escape");
              try {
                b.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
              } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Invalid unicode escape");
              }
              i += 4;
            }
            default -> throw new IllegalArgumentException("Invalid JSON escape");
          }
        } else b.append(c);
      }
    }

    Map<String, Object> object() {
      take();
      Map<String, Object> m = new LinkedHashMap<>();
      space();
      if (i < s.length() && s.charAt(i) == '}') {
        i++;
        return m;
      }
      while (true) {
        space();
        String k = string();
        space();
        if (take() != ':') throw new IllegalArgumentException("Expected colon");
        if (m.containsKey(k)) throw new IllegalArgumentException("Duplicate JSON key");
        m.put(k, value());
        space();
        char c = take();
        if (c == '}') return m;
        if (c != ',') throw new IllegalArgumentException("Expected comma");
      }
    }

    List<Object> array() {
      take();
      List<Object> a = new ArrayList<>();
      space();
      if (i < s.length() && s.charAt(i) == ']') {
        i++;
        return a;
      }
      while (true) {
        a.add(value());
        space();
        char c = take();
        if (c == ']') return a;
        if (c != ',') throw new IllegalArgumentException("Expected comma");
      }
    }
  }
}
```

### backend/src/main/java/edu/campus/Person.java

Snapshot `6be2051` - lines 1-30 - normalized-text SHA-256 `ce17c8d006ddf385f5cd489d7ba771fcf81157896b2e2c04eda5bb69d760dad3`.

```java
package edu.campus;

public abstract class Person implements Reportable {
  protected final String id, name, email;

  protected Person(String id, String name, String email) {
    this.id = id;
    this.name = name;
    this.email = email;
  }

  public String getId() {
    return this.id;
  }

  public String getName() {
    return this.name;
  }

  public String getEmail() {
    return this.email;
  }

  public abstract String role();

  @Override
  public String summary() {
    return name + " (" + role() + ")";
  }
}
```

### backend/src/main/java/edu/campus/RegistrationException.java

Snapshot `6be2051` - lines 1-19 - normalized-text SHA-256 `f35d83383128049191fdff7ad22e64f00d8de9a629c9efc66fe82868b8d2861d`.

```java
package edu.campus;

/** Checked domain exception: callers must handle rejected registrations explicitly. */
public final class RegistrationException extends Exception {
  private final int status;

  public RegistrationException(String message) {
    this(message, 400);
  }

  public RegistrationException(String message, int status) {
    super(message);
    this.status = status;
  }

  public int status() {
    return status;
  }
}
```

### backend/src/main/java/edu/campus/Reportable.java

Snapshot `6be2051` - lines 1-5 - normalized-text SHA-256 `fef0952895d51d91aa80ed55c3e6c0845462788d23769dffe2e5389c6b5eaebd`.

```java
package edu.campus;

public interface Reportable {
  String summary();
}
```

### backend/src/main/java/edu/campus/Repository.java

Snapshot `6be2051` - lines 1-9 - normalized-text SHA-256 `789008da5b308492d043d66fd958a7b1df917da6d41ab3a541ac9ee2984c822a`.

```java
package edu.campus;

import java.io.IOException;

public interface Repository {
  State load() throws IOException;

  void save(State next, long expectedRevision) throws IOException, RegistrationException;
}
```

### backend/src/main/java/edu/campus/ScholarshipStudent.java

Snapshot `6be2051` - lines 1-18 - normalized-text SHA-256 `4b699f1c7f7ca17581f8e8d552d5a7a0b0b6bd87601d2aa4117646e14b8c7e39`.

```java
package edu.campus;

public final class ScholarshipStudent extends Student {
  public ScholarshipStudent(
      String id, String name, String email, String usn, String department, int semester) {
    super(id, name, email, usn, department, semester);
  }

  @Override
  public String role() {
    return "ScholarshipStudent";
  }

  @Override
  public String summary() {
    return super.summary() + " — scholarship support recorded";
  }
}
```

### backend/src/main/java/edu/campus/State.java

Snapshot `6be2051` - lines 1-50 - normalized-text SHA-256 `a9c90735c9dbb13056326561d4d70587a319545ee560ef5a07f37a988b194145`.

```java
package edu.campus;

import java.util.*;

public final class State {
  public long revision;
  public final Map<String, Student> students = new LinkedHashMap<>();
  public final Map<String, Course> courses = new LinkedHashMap<>();
  public final Map<String, Enrollment> enrollments = new LinkedHashMap<>();

  public State copy() {
    State n = new State();
    n.revision = revision;
    n.students.putAll(students);
    n.courses.putAll(courses);
    n.enrollments.putAll(enrollments);
    return n;
  }

  public Map<String, Object> toMap() {
    return Map.of(
        "revision",
        revision,
        "students",
        students.values().stream().map(Student::toMap).toList(),
        "courses",
        courses.values().stream().map(Course::toMap).toList(),
        "enrollments",
        enrollments.values().stream().map(Enrollment::toMap).toList());
  }

  @SuppressWarnings("unchecked")
  public static State fromMap(Map<String, Object> m) {
    State n = new State();
    n.revision = ((Number) m.getOrDefault("revision", 0)).longValue();
    for (Object x : (List<Object>) m.getOrDefault("students", List.of())) {
      Student s = Student.fromMap((Map<String, Object>) x);
      n.students.put(s.getId(), s);
    }
    for (Object x : (List<Object>) m.getOrDefault("courses", List.of())) {
      Course c = Course.fromMap((Map<String, Object>) x);
      n.courses.put(c.id(), c);
    }
    for (Object x : (List<Object>) m.getOrDefault("enrollments", List.of())) {
      Enrollment e = Enrollment.fromMap((Map<String, Object>) x);
      n.enrollments.put(e.id(), e);
    }
    return n;
  }
}
```

### backend/src/main/java/edu/campus/Student.java

Snapshot `6be2051` - lines 1-68 - normalized-text SHA-256 `71eea59b076fe0a976f9b95ff80530adc987e38fee17990c308c867408045f4a`.

```java
package edu.campus;

import java.util.*;

public class Student extends Person {
  private final String usn, department;
  private final int semester;

  public Student(
      String id, String name, String email, String usn, String department, int semester) {
    super(id, name, email);
    this.usn = usn;
    this.department = department;
    this.semester = semester;
  }

  public Student(String name, String email, String usn) {
    this(UUID.randomUUID().toString(), name, email, usn, "Computer Science", 1);
  }

  @Override
  public String role() {
    return "Student";
  }

  public String getUsn() {
    return usn;
  }

  public String getDepartment() {
    return department;
  }

  public int getSemester() {
    return semester;
  }

  public Map<String, Object> toMap() {
    return new LinkedHashMap<>(
        Map.of(
            "id",
            id,
            "name",
            name,
            "email",
            email,
            "usn",
            usn,
            "department",
            department,
            "semester",
            semester,
            "type",
            role()));
  }

  public static Student fromMap(Map<String, Object> m) {
    String id = m.get("id").toString(),
        name = m.get("name").toString(),
        email = m.get("email").toString(),
        usn = m.get("usn").toString(),
        department = m.get("department").toString();
    int semester = ((Number) m.get("semester")).intValue();
    return "ScholarshipStudent".equals(m.get("type"))
        ? new ScholarshipStudent(id, name, email, usn, department, semester)
        : new Student(id, name, email, usn, department, semester);
  }
}
```

### backend/src/main/java/edu/campus/StudentService.java

Snapshot `6be2051` - lines 1-364 - normalized-text SHA-256 `5215d55bc348f77fac0fc4a3f96152488e9470186a20f0830596a3dbaf6c5049`.

```java
package edu.campus;

import java.io.*;
import java.time.Instant;
import java.util.*;

/** All console and HTTP entry points share these validated, synchronized operations. */
public final class StudentService {
  public static final int MAX_SEMESTER = 12;
  private final Repository repository;

  public StudentService(Repository repository) {
    this.repository = Objects.requireNonNull(repository);
  }

  private State read() throws IOException {
    return repository.load();
  }

  private void commit(State state) throws IOException, RegistrationException {
    long expected = state.revision;
    state.revision++;
    repository.save(state, expected);
  }

  private static String text(Map<String, Object> m, String key, String fallback, int max)
      throws RegistrationException {
    Object raw = m.getOrDefault(key, fallback);
    if (!(raw instanceof String)) throw new RegistrationException(key + " must be text");
    String v = ((String) raw).strip();
    if (v.isEmpty() || v.length() > max)
      throw new RegistrationException(key + " must contain 1–" + max + " characters");
    return v;
  }

  private static int integer(Map<String, Object> m, String key, int fallback, int min, int max)
      throws RegistrationException {
    Object v = m.getOrDefault(key, fallback);
    try {
      int n = new java.math.BigDecimal(v.toString()).intValueExact();
      if (n < min || n > max) throw new ArithmeticException();
      return n;
    } catch (Exception e) {
      throw new RegistrationException(key + " must be an integer from " + min + " to " + max);
    }
  }

  private static void fields(Map<String, Object> m, Set<String> allowed)
      throws RegistrationException {
    for (String k : m.keySet())
      if (!allowed.contains(k)) throw new RegistrationException("Unknown field: " + k);
  }

  private static Student student(State s, String id) throws RegistrationException {
    Student v = s.students.get(id);
    if (v == null) throw new RegistrationException("Student not found", 404);
    return v;
  }

  private static Course course(State s, String id) throws RegistrationException {
    Course v = s.courses.get(id);
    if (v == null) throw new RegistrationException("Course not found", 404);
    return v;
  }

  private static long enrolled(State s, String id) {
    return s.enrollments.values().stream()
        .filter(e -> e.courseId().equals(id) && !e.status().equals("Withdrawn"))
        .count();
  }

  private static Map<String, Object> courseMap(State s, Course c) {
    Map<String, Object> m = c.toMap();
    m.put("enrolled", enrolled(s, c.id()));
    return m;
  }

  public synchronized List<Map<String, Object>> students() throws IOException {
    return read().students.values().stream().map(Student::toMap).toList();
  }

  public synchronized List<Map<String, Object>> courses() throws IOException {
    State s = read();
    return s.courses.values().stream().map(c -> courseMap(s, c)).toList();
  }

  public synchronized List<Map<String, Object>> enrollments() throws IOException {
    return read().enrollments.values().stream().map(Enrollment::toMap).toList();
  }

  public synchronized Map<String, Object> saveStudent(Map<String, Object> input)
      throws IOException, RegistrationException {
    return saveStudent(null, input);
  }

  public synchronized Map<String, Object> saveStudent(String id, Map<String, Object> input)
      throws IOException, RegistrationException {
    fields(input, Set.of("name", "email", "usn", "department", "semester", "type"));
    State s = read();
    Student old = id == null ? null : student(s, id);
    Map<String, Object> m = old == null ? new HashMap<>() : old.toMap();
    m.putAll(input);
    String name = text(m, "name", "", 100),
        email = text(m, "email", "", 254).toLowerCase(Locale.ROOT),
        usn = text(m, "usn", "", 30).toUpperCase(Locale.ROOT),
        dept = text(m, "department", "Computer Science", 100),
        type = text(m, "type", "Student", 30);
    int semester = integer(m, "semester", 1, 1, MAX_SEMESTER);
    if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
      throw new RegistrationException("Enter a valid email address");
    if (!usn.matches("[A-Z0-9-]{3,30}"))
      throw new RegistrationException("USN must contain 3–30 letters, digits or hyphens");
    if (!Set.of("Student", "ScholarshipStudent").contains(type))
      throw new RegistrationException("Unknown student type");
    for (Student v : s.students.values())
      if (!v.getId().equals(id)
          && (v.getUsn().equalsIgnoreCase(usn) || v.getEmail().equalsIgnoreCase(email)))
        throw new RegistrationException("A student with this USN or email already exists", 409);
    String key = id == null ? UUID.randomUUID().toString() : id;
    Student v =
        type.equals("ScholarshipStudent")
            ? new ScholarshipStudent(key, name, email, usn, dept, semester)
            : new Student(key, name, email, usn, dept, semester);
    s.students.put(key, v);
    commit(s);
    return v.toMap();
  }

  public synchronized Map<String, Object> saveCourse(Map<String, Object> m)
      throws IOException, RegistrationException {
    return saveCourse(null, m);
  }

  public synchronized Map<String, Object> saveCourse(String id, Map<String, Object> input)
      throws IOException, RegistrationException {
    fields(
        input,
        Set.of(
            "code",
            "title",
            "description",
            "category",
            "credits",
            "capacity",
            "instructor",
            "schedule",
            "color"));
    State s = read();
    Course old = id == null ? null : course(s, id);
    Map<String, Object> m = old == null ? new HashMap<>() : old.toMap();
    m.putAll(input);
    String code = text(m, "code", "", 30).toUpperCase(Locale.ROOT),
        title = text(m, "title", "", 150),
        description =
            text(m, "description", "Course information will be updated by the department.", 3000),
        category = text(m, "category", "Computer Science", 100),
        instructor = text(m, "instructor", "To be assigned", 100),
        schedule = text(m, "schedule", "To be announced", 150),
        color = text(m, "color", "#85CED1", 20);
    int credits = integer(m, "credits", 3, 1, 12), capacity = integer(m, "capacity", 40, 1, 1000);
    if (!code.matches("[A-Z0-9-]{2,30}"))
      throw new RegistrationException("Course code must contain letters, digits or hyphens");
    if (!color.matches("#[0-9a-fA-F]{6}"))
      throw new RegistrationException("Color must be a six-digit hex color");
    for (Course c : s.courses.values())
      if (!c.id().equals(id) && c.code().equalsIgnoreCase(code))
        throw new RegistrationException("Course code already exists", 409);
    if (id != null && enrolled(s, id) > capacity)
      throw new RegistrationException("Capacity cannot be lower than existing registrations", 409);
    String key = id == null ? UUID.randomUUID().toString() : id;
    Course c =
        new Course(
            key,
            code,
            title,
            description,
            category,
            credits,
            capacity,
            instructor,
            schedule,
            color);
    s.courses.put(key, c);
    commit(s);
    return courseMap(s, c);
  }

  public synchronized Map<String, Object> enroll(String studentId, String courseId)
      throws IOException, RegistrationException {
    State s = read();
    student(s, studentId);
    Course c = course(s, courseId);
    for (Enrollment e : s.enrollments.values())
      if (e.studentId().equals(studentId)
          && e.courseId().equals(courseId)
          && !e.status().equals("Withdrawn"))
        throw new RegistrationException("Student is already registered for this course", 409);
    if (enrolled(s, courseId) >= c.capacity())
      throw new RegistrationException("This course is full", 409);
    Enrollment e =
        new Enrollment(
            UUID.randomUUID().toString(),
            studentId,
            courseId,
            Instant.now().toString(),
            "Enrolled",
            "");
    s.enrollments.put(e.id(), e);
    commit(s);
    return e.toMap();
  }

  public synchronized Map<String, Object> updateEnrollment(String id, Map<String, Object> input)
      throws IOException, RegistrationException {
    fields(input, Set.of("grade", "status"));
    State s = read();
    Enrollment old = s.enrollments.get(id);
    if (old == null) throw new RegistrationException("Enrollment not found", 404);
    if (input.containsKey("grade") && !(input.get("grade") instanceof String)
        || input.containsKey("status") && !(input.get("status") instanceof String))
      throw new RegistrationException("Grade and status must be text");
    String
        grade =
            input.getOrDefault("grade", old.grade()).toString().strip().toUpperCase(Locale.ROOT),
        status = input.getOrDefault("status", old.status()).toString();
    if (!Set.of("", "O", "A+", "A", "B+", "B", "C", "P", "F").contains(grade))
      throw new RegistrationException("Choose a valid grade: O, A+, A, B+, B, C, P or F");
    if (!Set.of("Enrolled", "Completed", "Withdrawn").contains(status))
      throw new RegistrationException("Choose Enrolled, Completed or Withdrawn");
    if (old.status().equals("Withdrawn") && !status.equals("Withdrawn")) {
      for (Enrollment e : s.enrollments.values())
        if (!e.id().equals(id)
            && e.studentId().equals(old.studentId())
            && e.courseId().equals(old.courseId())
            && !e.status().equals("Withdrawn"))
          throw new RegistrationException("Student already has an active registration", 409);
      if (enrolled(s, old.courseId()) >= course(s, old.courseId()).capacity())
        throw new RegistrationException("This course is full", 409);
    }
    if (status.equals("Completed") && grade.isEmpty())
      throw new RegistrationException("A completed course needs a grade");
    Enrollment e =
        new Enrollment(id, old.studentId(), old.courseId(), old.registeredAt(), status, grade);
    s.enrollments.put(id, e);
    commit(s);
    return e.toMap();
  }

  public synchronized void withdraw(String id) throws IOException, RegistrationException {
    updateEnrollment(id, Map.of("status", "Withdrawn"));
  }

  public synchronized void deleteStudent(String id) throws IOException, RegistrationException {
    State s = read();
    student(s, id);
    if (s.enrollments.values().stream().anyMatch(e -> e.studentId().equals(id)))
      throw new RegistrationException(
          "This profile is retained because it has academic history. Withdrawals preserve that"
              + " history.",
          409);
    s.students.remove(id);
    commit(s);
  }

  public synchronized void deleteCourse(String id) throws IOException, RegistrationException {
    State s = read();
    course(s, id);
    if (s.enrollments.values().stream().anyMatch(e -> e.courseId().equals(id)))
      throw new RegistrationException(
          "This course has academic records and cannot be deleted", 409);
    s.courses.remove(id);
    commit(s);
  }

  public synchronized Map<String, Object> records(String studentId)
      throws IOException, RegistrationException {
    State s = read();
    Student student = student(s, studentId);
    List<Map<String, Object>> records = new ArrayList<>();
    int credits = 0;
    for (Enrollment e : s.enrollments.values())
      if (e.studentId().equals(studentId)) {
        Map<String, Object> m = new LinkedHashMap<>(e.toMap());
        Course c = course(s, e.courseId());
        m.put("course", courseMap(s, c));
        records.add(m);
        if (!e.status().equals("Withdrawn")) credits += c.credits();
      }
    return Map.of("student", student.toMap(), "records", records, "totalCredits", credits);
  }

  public synchronized void seedDemo() throws IOException, RegistrationException {
    State s = read();
    if (!s.students.isEmpty() || !s.courses.isEmpty()) return;
    String[] titles = {
      "Java Programming",
      "Data Structures",
      "Database Management",
      "Web Development",
      "Business Analytics",
      "Computer Networks"
    };
    String[] codes = {"23BS5PCJAP", "CS302", "CS303", "CS304", "BS305", "CS306"};
    String[] descriptions = {
      "Build object-oriented applications with classes, inheritance, exceptions and concurrent"
          + " programming.",
      "Organize information with lists, stacks, queues, trees and practical algorithm analysis.",
      "Design relational schemas, write SQL and preserve consistent records through transactions.",
      "Create accessible interfaces and understand the request and response cycle of web"
          + " applications.",
      "Explore data, compare business decisions and communicate results with clear visual"
          + " evidence.",
      "Understand protocols, routing and the network foundations behind connected applications."
    };
    for (int i = 0; i < titles.length; i++) {
      String id = "course-" + (i + 1);
      s.courses.put(
          id,
          new Course(
              id,
              codes[i],
              titles[i],
              descriptions[i],
              i == 4 ? "Business Systems" : "Computer Science",
              i == 0 ? 4 : 3,
              40,
              "Faculty coordinator",
              "Mon & Wed · " + (9 + i) + ":00",
              "#85CED1"));
    }
    s.students.put(
        "student-1",
        new ScholarshipStudent(
            "student-1",
            "Aditi Rao",
            "aditi.rao@example.com",
            "DEMO001",
            "Computer Science and Business Systems",
            5));
    s.students.put(
        "student-2",
        new Student(
            "student-2",
            "Rohan Mehta",
            "rohan.mehta@example.com",
            "DEMO002",
            "Computer Science and Business Systems",
            5));
    s.students.put(
        "student-3",
        new Student(
            "student-3",
            "Sara Khan",
            "sara.khan@example.com",
            "DEMO003",
            "Computer Science and Business Systems",
            5));
    s.enrollments.put(
        "enrollment-1",
        new Enrollment(
            "enrollment-1", "student-1", "course-1", Instant.now().toString(), "Enrolled", ""));
    commit(s);
  }
}
```

### backend/src/test/java/edu/campus/DomainTest.java

Snapshot `6be2051` - lines 1-346 - normalized-text SHA-256 `766ef3de2bb6ae36ccc3750d1e643016b02b7e17261fef108b9a4352c1383854`.

```java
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
```

### backend/src/test/java/edu/campus/HttpTest.java

Snapshot `6be2051` - lines 1-198 - normalized-text SHA-256 `33179de1b71d89b46648ce5cdb29d550150aaa53442ff52a4cf0cc573c37928a`.

```java
package edu.campus;

import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;

public final class HttpTest {
  private static final HttpClient client = HttpClient.newHttpClient();
  private static int checks;

  private static void check(boolean ok, String label) {
    checks++;
    if (!ok) throw new AssertionError(label);
  }

  private static HttpResponse<String> request(String base, String path, String method, String body)
      throws Exception {
    HttpRequest.Builder b =
        HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(5));
    if (body != null) b.header("Content-Type", "application/json");
    return client.send(
        b.method(
                method,
                body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body))
            .build(),
        HttpResponse.BodyHandlers.ofString());
  }

  @SuppressWarnings("unchecked")
  public static void main(String[] args) throws Exception {
    Path dir = Files.createTempDirectory("campus-http-");
    Process process = null;
    try {
      int port;
      try (ServerSocket socket = new ServerSocket(0)) {
        port = socket.getLocalPort();
      }
      Path frontend = dir.resolve("frontend");
      Files.createDirectories(frontend);
      Files.writeString(
          frontend.resolve("index.html"), "<!doctype html><title>Campus integration</title>");
      for (String extension : List.of("mp4", "woff", "otf", "ico")) {
        Files.writeString(frontend.resolve("fixture." + extension), "asset fixture");
      }
      ProcessBuilder pb =
          new ProcessBuilder(
              Path.of(
                      System.getProperty("java.home"),
                      "bin",
                      System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java")
                  .toString(),
              "-cp",
              System.getProperty("java.class.path"),
              "edu.campus.ApiServer");
      pb.environment().put("PORT", Integer.toString(port));
      pb.environment().put("APP_MODE", "demo");
      pb.environment().put("DATA_FILE", dir.resolve("data.json").toString());
      pb.environment().put("FRONTEND_DIR", frontend.toString());
      pb.environment().remove("DATABASE_URL");
      pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
      pb.redirectErrorStream(true);
      process = pb.start();
      String base = "http://127.0.0.1:" + port;
      boolean ready = false;
      for (int i = 0; i < 100; i++) {
        try {
          if (request(base, "/api/health", "GET", null).statusCode() == 200) {
            ready = true;
            break;
          }
        } catch (Exception ignored) {
        }
        Thread.sleep(50);
      }
      check(ready, "HTTP server starts");
      var health = request(base, "/api/health", "GET", null);
      check(
          health.body().contains("local file") && health.body().contains("demo"),
          "Demo mode is explicit");
      check(
          health.headers().firstValue("Cache-Control").orElse("").equals("no-store"),
          "Private API is not cached");
      String policy = health.headers().firstValue("Content-Security-Policy").orElse("");
      check(
          policy.contains("script-src 'self'") && policy.contains("object-src 'none'"),
          "CSP permits local modules and blocks plugins");
      Map<String, String> expectedTypes =
          Map.of("mp4", "video/mp4", "woff", "font/woff", "otf", "font/otf", "ico", "image/x-icon");
      for (var asset : expectedTypes.entrySet()) {
        check(
            request(base, "/fixture." + asset.getKey(), "GET", null)
                .headers()
                .firstValue("Content-Type")
                .orElse("")
                .equals(asset.getValue()),
            "Static MIME type: " + asset.getKey());
      }
      check(
          request(base, "/app/students", "GET", null).body().contains("Campus integration"),
          "SPA route fallback");
      check(request(base, "/missing.css", "GET", null).statusCode() == 404, "Missing asset is 404");
      check(
          request(base, "/api/config", "GET", null).body().contains("supabasePublishableKey"),
          "Public login configuration");
      var created =
          request(
              base,
              "/api/students",
              "POST",
              "{\"name\":\"HTTP"
                  + " Student\",\"email\":\"http@example.com\",\"usn\":\"HTTP001\",\"department\":\"CSBS\",\"semester\":5}");
      check(created.statusCode() == 201, "Create student HTTP 201");
      Map<String, Object> data = (Map<String, Object>) Json.object(created.body()).get("data");
      String id = data.get("id").toString();
      check(
          request(base, "/api/students/" + id, "PATCH", "{\"name\":\"Updated HTTP\"}").statusCode()
              == 200,
          "Edit student");
      check(
          request(
                      base,
                      "/api/enrollments",
                      "POST",
                      Json.stringify(Map.of("studentId", id, "courseId", "course-1")))
                  .statusCode()
              == 201,
          "Enroll through API");
      check(
          request(
                      base,
                      "/api/enrollments",
                      "POST",
                      Json.stringify(Map.of("studentId", id, "courseId", "course-1")))
                  .statusCode()
              == 409,
          "Duplicate returns HTTP 409");
      var records = request(base, "/api/records?studentId=" + id, "GET", null);
      check(
          records.statusCode() == 200
              && records.body().contains("Updated HTTP")
              && records.body().contains("Java Programming"),
          "Records join student and course");
      check(
          request(base, "/api/students/" + id, "DELETE", null).statusCode() == 409,
          "Delete protects academic history");
      check(
          request(base, "/api/students", "POST", "{broken}").statusCode() == 400,
          "Malformed JSON returns HTTP 400");
      check(
          request(base, "/api/nope", "GET", null).statusCode() == 404,
          "Unknown API returns HTTP 404");
      check(
          request(base, "/api/courses", "GET", null).body().contains("enrolled"),
          "Course capacity derives from registrations");
      check(
          request(base, "/api/courses", "GET", null).body().contains("#85CED1"),
          "Synthetic courses use the approved flat blue");
      String studentsBefore = request(base, "/api/students", "GET", null).body();
      HttpResponse<String> race =
          request(base, "/api/demo/concurrency", "POST", "{\"capacity\":1,\"contenders\":5}");
      check(race.statusCode() == 200, "Real concurrency laboratory responds");
      Map<String, Object> result = (Map<String, Object>) Json.object(race.body()).get("data");
      check(
          ((Number) result.get("successes")).intValue() == 1
              && ((Number) result.get("rejected")).intValue() == 4,
          "Exactly one of five contenders receives the last seat");
      List<Map<String, Object>> events = (List<Map<String, Object>>) result.get("events");
      check(
          events.size() == 5
              && events.stream()
                  .allMatch(
                      event -> event.containsKey("thread") && event.containsKey("durationMs")),
          "Laboratory returns actual worker events and timings");
      check(
          request(base, "/api/students", "GET", null).body().equals(studentsBefore),
          "Laboratory does not change main student records");
      check(
          request(base, "/api/demo/concurrency", "POST", "{\"capacity\":0,\"contenders\":5}")
                  .statusCode()
              == 400,
          "Laboratory bounds are validated");
      System.out.println("PASS: " + checks + " HTTP integration checks.");
    } finally {
      if (process != null) {
        process.destroy();
        if (!process.waitFor(3, java.util.concurrent.TimeUnit.SECONDS))
          process.destroyForcibly().waitFor();
      }
      try (var paths = Files.walk(dir)) {
        for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
      }
    }
  }
}
```

### backend/src/test/java/edu/campus/AuthTest.java

Snapshot `6be2051` - lines 1-165 - normalized-text SHA-256 `d40118819eae1e1a6b9977c932511331268ac262ebdc5ad538641182c8846271`.

```java
package edu.campus;

import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

/** Tests the live HTTP authorization boundary against a controlled identity provider. */
public final class AuthTest {
  private static void check(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
  }

  private static HttpResponse<String> get(HttpClient client, String base, String path, String token)
      throws Exception {
    var b = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(5));
    if (token != null) b.header("Authorization", "Bearer " + token);
    return client.send(b.GET().build(), HttpResponse.BodyHandlers.ofString());
  }

  private static HttpResponse<String> laboratory(HttpClient client, String base, String token)
      throws Exception {
    var request =
        HttpRequest.newBuilder(URI.create(base + "/api/demo/concurrency"))
            .timeout(Duration.ofSeconds(10))
            .header("Content-Type", "application/json");
    if (token != null) request.header("Authorization", "Bearer " + token);
    return client.send(
        request
            .POST(HttpRequest.BodyPublishers.ofString("{\"capacity\":1,\"contenders\":2}"))
            .build(),
        HttpResponse.BodyHandlers.ofString());
  }

  public static void main(String[] args) throws Exception {
    if (args.length > 0 && args[0].equals("fixture")) {
      StudentService service =
          new StudentService(new FileRepository(Path.of(System.getenv("DATA_FILE"))));
      service.seedDemo();
      ApiServer app = new ApiServer(service, true, Path.of(System.getenv("FRONTEND_DIR")));
      HttpServer server =
          HttpServer.create(
              new InetSocketAddress("127.0.0.1", Integer.parseInt(System.getenv("PORT"))), 0);
      server.createContext("/", app::handle);
      server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
      server.start();
      new CountDownLatch(1).await();
      return;
    }
    Path dir = Files.createTempDirectory("campus-auth-");
    Process process = null;
    HttpServer identity = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    identity.createContext(
        "/auth/v1/user",
        x -> {
          String bearer = x.getRequestHeaders().getFirst("Authorization");
          boolean known =
              "Bearer verified-admin".equals(bearer) || "Bearer verified-outsider".equals(bearer);
          String payload =
              known
                  ? "{\"id\":\""
                      + (bearer.endsWith("admin") ? "allowed-uuid" : "other-uuid")
                      + "\"}"
                  : "{\"error\":\"invalid token\"}";
          byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
          x.getResponseHeaders().set("Content-Type", "application/json");
          x.sendResponseHeaders(known ? 200 : 401, bytes.length);
          try (var out = x.getResponseBody()) {
            out.write(bytes);
          } finally {
            x.close();
          }
        });
    identity.start();
    try {
      int port;
      try (ServerSocket socket = new ServerSocket(0)) {
        port = socket.getLocalPort();
      }
      ProcessBuilder pb =
          new ProcessBuilder(
              Path.of(
                      System.getProperty("java.home"),
                      "bin",
                      System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java")
                  .toString(),
              "-cp",
              System.getProperty("java.class.path"),
              AuthTest.class.getName(),
              "fixture");
      pb.environment().put("PORT", Integer.toString(port));
      pb.environment().put("SUPABASE_URL", "http://127.0.0.1:" + identity.getAddress().getPort());
      pb.environment().put("SUPABASE_ANON_KEY", "sb_publishable_test_only");
      pb.environment().put("ADMIN_USER_IDS", " allowed-uuid ");
      pb.environment().put("DATA_FILE", dir.resolve("auth.json").toString());
      pb.environment().put("FRONTEND_DIR", dir.toString());
      pb.redirectErrorStream(true);
      pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
      process = pb.start();
      HttpClient client = HttpClient.newHttpClient();
      String base = "http://127.0.0.1:" + port;
      boolean ready = false;
      for (int i = 0; i < 100; i++) {
        try {
          if (get(client, base, "/api/health", null).statusCode() == 200) {
            ready = true;
            break;
          }
        } catch (Exception ignored) {
        }
        Thread.sleep(50);
      }
      check(ready, "Live-mode auth fixture starts");
      check(
          get(client, base, "/api/courses", null).statusCode() == 200,
          "Public catalogue remains public");
      check(get(client, base, "/api/students", null).statusCode() == 401, "Missing token rejected");
      check(
          get(client, base, "/api/students", "forged-token").statusCode() == 401,
          "Unverified token rejected");
      check(
          get(client, base, "/api/students", "verified-outsider").statusCode() == 403,
          "Verified outsider rejected");
      var allowed = get(client, base, "/api/students", "verified-admin");
      check(
          allowed.statusCode() == 200 && allowed.body().contains("DEMO001"),
          "Verified allowlisted user succeeds");
      var config = get(client, base, "/api/config", null);
      check(
          config.body().contains("sb_publishable_test_only")
              && !config.body().contains("allowed-uuid"),
          "Public config excludes admin allowlist");
      check(
          laboratory(client, base, null).statusCode() == 401,
          "Live laboratory rejects a missing administrator session");
      check(
          laboratory(client, base, "verified-outsider").statusCode() == 403,
          "Live laboratory rejects a verified nonadministrator");
      var allowedLab = laboratory(client, base, "verified-admin");
      check(
          allowedLab.statusCode() == 200, "Verified administrator may run the isolated laboratory");
      Object experiment = Json.object(allowedLab.body()).get("data");
      check(
          experiment instanceof Map<?, ?> data
              && ((Number) data.get("successes")).intValue() == 1
              && ((Number) data.get("rejected")).intValue() == 1,
          "Authorized live-mode laboratory runs the actual one-seat two-contender experiment");
      System.out.println(
          "PASS: 11 live-mode authorization checks against a mock identity provider.");
    } finally {
      identity.stop(0);
      if (process != null) {
        process.destroy();
        if (!process.waitFor(3, TimeUnit.SECONDS)) process.destroyForcibly().waitFor();
      }
      try (var paths = Files.walk(dir)) {
        for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
      }
    }
  }
}
```
