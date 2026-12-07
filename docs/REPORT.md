# Course26

**Student and Course Management System**

**Java Programming mini-project - Topic 1: registration and records**

B.M.S. College of Engineering, Bengaluru - Department of Computer Science and Business Systems

Course: **23BS5PCJAP: Java Programming**

**Team members and USNs:** Harshal Gandhi - 1BM24CB026; Anuhya G - 1BM24CB011; Anjali - 1BM24CB008; Bhavya Singh - 1BM24CB018

## 1. Problem statement

Student information, course details and enrollment records need to remain consistent while users create, update and search them. A registration must identify a real student and course, reject duplicates, respect course capacity and preserve a useful academic record when a student withdraws. Keeping separate lists makes these relationships difficult to maintain and verify.

This project implements those operations in Java. A console interface satisfies the assignment's core requirement, while a responsive web interface provides a second way to use the same service. Supabase PostgreSQL is the active hosted store; an explicitly labeled local file mode supports demonstrations with synthetic data.

## 2. Objectives and scope

- Create, find and update student records with unique USNs and email addresses.
- Maintain a course catalog with credits, capacity, instructor and schedule information.
- Register students, reject duplicate/full-course requests, withdraw registrations and retain their history.
- View a student's courses, registration status, grades and total counted credits.
- Demonstrate constructors, overloading, inheritance, interfaces, polymorphism, packages, checked exceptions and synchronized multithreading.
- Keep the console and web API consistent by calling one Java service.

The system is a small academic records application. In live mode, protected records and mutations are restricted to approved administrators. Student self-service accounts, timetable conflict detection and prerequisites are not claimed as implemented.

<!-- PAGE -->

## 3. System design

The application separates domain objects, business operations, storage and user interfaces. The Java package is `edu.campus`. The console entry point and HTTP server call `StudentService`; the service reads and saves a `State` through the `Repository` interface.

| Layer | Main elements | Responsibility |
| --- | --- | --- |
| Model | Person, Student, ScholarshipStudent, Course, Enrollment | Academic data and reportable descriptions |
| Service | StudentService | Validation, duplicate checks, capacity, record operations |
| Storage | Repository, FileRepository, JdbcRepository, State | Local persistence or PostgreSQL persistence |
| Interfaces | ConsoleApp, ApiServer | Console input/output and HTTP routes |
| Support | Json, RegistrationException | Request/data encoding and meaningful failures |

### Main flow

The user finds a student and a course, then submits a registration. The service validates both identifiers, rejects an existing non-withdrawn enrollment and checks capacity. A valid enrollment receives an ID and timestamp, is persisted, and is returned to the caller. The records view combines the student, related courses and enrollment information.

### Database relationships

One student can have many enrollments, and one course can have many enrollments. The enrollment table connects the two. Foreign keys protect these relationships; student USN/email and course code uniqueness protect their identities. An enrollment has the status `Enrolled`, `Completed` or `Withdrawn`. Completing a course requires a grade. Withdrawing preserves the history row.

### Deployment

The live Java application is deployed at [Course26](https://course26-ruddy.vercel.app), with Java **21.0.13.1** verified through its health endpoint. One container serves the frontend and API on the same origin. Production health confirms live PostgreSQL persistence. Real JDBC checks verified TLS, credentials, schema/RLS and six-course write/read; no student records were seeded. Container-local files are not used as the live record store.

The large editable diagram is provided in `system-flow.excalidraw`; its SVG companion and the Mermaid definitions in `DIAGRAMS.md` support reports and presentations.

<!-- PAGE -->

## 4. Java concepts and source mapping

All paths below are relative to `backend/src/main/java/edu/campus/`.

| Requirement | Source and concrete example |
| --- | --- |
| Five or more classes | Person, Student, ScholarshipStudent, StudentService, FileRepository, JdbcRepository, ApiServer and others |
| Constructors | Student has a full constructor and a shorter constructor that delegates with `this(...)` |
| `this` | Student assigns `this.usn`, `this.department`, `this.semester`; Person assigns its common fields |
| `static` | `StudentService.MAX_SEMESTER`, API/console `main`, and model `fromMap` factory methods |
| Overloading | `saveStudent(Map)` / `saveStudent(String, Map)` and corresponding `saveCourse` methods |
| Two inheritance links | `Person -> Student -> ScholarshipStudent` |
| Abstract class | Person defines abstract `role()` and common identity fields |
| Interface | Reportable declares `summary()`; Repository declares storage operations |
| Overriding | Student and ScholarshipStudent override `role()`; ScholarshipStudent overrides `summary()` |
| Runtime polymorphism | A Person or Reportable reference calls the subclass's summary/role behavior |
| User-defined package | `package edu.campus;` groups application classes |
| Custom exception | RegistrationException extends Exception and carries a response status |
| Exception handling | Service methods declare `throws`; validation throws; CLI/API catch; HTTP exchange closes in `finally` |
| Multithreading | Concurrent registration tasks share one service in the final-seat demonstration |
| Synchronization | Public StudentService operations are synchronized |

### Class relationships

```text
Reportable <--- Person (abstract) <--- Student <--- ScholarshipStudent
Reportable <--- Course
Student 1 -------- many Enrollment many -------- 1 Course
ConsoleApp / ApiServer ---> StudentService ---> Repository
                                      |          |-- FileRepository
                                      |          |-- JdbcRepository
                                      |-- throws RegistrationException
```

Course and Enrollment are Java records: their components represent compact data carriers. A record is still a class, with generated component accessors, equality and string representation. Enrollment does not implement Reportable in this implementation.

<!-- PAGE -->

## 5. Key implementation

### Constructor delegation and inheritance

The shorter Student constructor supplies an ID and default department/semester, while the full constructor initializes academic fields. ScholarshipStudent adds a different role and summary through overriding.

```java
public Student(String name, String email, String usn) {
    this(UUID.randomUUID().toString(), name, email,
         usn, "Computer Science", 1);
}
@Override public String role() { return "Student"; }
```

### Meaningful registration failures

`StudentService.enroll(studentId, courseId)` checks that the student and course exist. It rejects a duplicate non-withdrawn enrollment and rejects a full course before creating a saved Enrollment. The checked RegistrationException communicates the failure to the CLI/API boundary.

```java
public synchronized Map<String,Object> enroll(
    String studentId, String courseId)
    throws IOException, RegistrationException {
    // Load state, validate references, check duplicate and capacity.
    // Create the enrollment, commit it, then return the saved record.
}
```

The abbreviated method above explains the sequence; the full implementation is in StudentService.java. The API maps expected failures to useful HTTP responses and closes the exchange in a `finally` block.

### Concurrency and persistence

Synchronized service operations protect shared state inside one JVM. In PostgreSQL mode, JdbcRepository reads a consistent snapshot and saves within a transaction. It locks the single `campus_meta` revision row with `FOR UPDATE`, compares the expected revision, and rejects stale writes with a conflict. A successful save writes the state and advances the revision. A failed transaction rolls back.

This global revision design is straightforward for a small project and protects against lost updates between server instances. It serializes writes across the dataset and rewrites the snapshot, so it is not intended as a high-volume registration architecture. A larger system should use targeted row updates and narrower transactions. The implementation must be explained as revision-based coordination, not as per-course row locking.

<!-- PAGE -->

## 6. Demonstration and verification record

The backend passed **93 local checks**: **56** domain/persistence/JSON/JDBC/concurrency, **26** HTTP integration and **11** authorization checks against a **mock identity provider**. Production health confirms live PostgreSQL on Java 21.0.13.1; the user confirmed administrator sign-in opens the live workspace.

| Area | Verified result |
| --- | --- |
| Compilation and domain | Java compiled; creation/editing, validation and duplicate rejection passed |
| Capacity and concurrency | Published `/demo`: five contenders for one seat produced one success and four rejections; no overselling |
| Records and withdrawal | Completion/grade validation, credit counts, retained withdrawal history and re-enrollment passed |
| Local persistence | File-backed state survived a new service instance; stale writes and corrupt data were rejected |
| HTTP behavior | Creation/editing/enrollment/records, duplicate 409, malformed JSON 400 and unknown route 404 passed |
| Static assets/security | MIME types, SPA routing, demo mode, no-store and CSP passed |
| Authorization | Mock provider: missing/forged tokens and outsiders rejected; allowlisted user and isolated live-mode lab accepted |

### Verified browser workflow

The actual web interface was used to create **Demo QA Student**. **Rohan** was registered for **Data Structures**, then the registration was updated to **Completed** with grade **A**. The academic record displayed the following values:

| Course | Credits | Status | Grade |
| --- | --- | --- | --- |
| Data Structures | 3 | Completed | A |

This browser flow used synthetic demo data, not real student records. The `/demo` experiment uses an isolated temporary file; live mode requires an allowlisted administrator.

### Configuration and deployment status

Production health confirms mode live, PostgreSQL persistence and Java 21.0.13.1; the catalogue returns six Supabase courses. Unauthenticated student, enrollment and laboratory requests return 401. The user confirmed administrator sign-in opens the live workspace. The [10-slide Canva presentation](https://www.canva.com/d/UPyJetYWm4X9YAU) has all text at least 36 px and no viva slides; the corrected 93-check results and confirmed live sign-in are saved. Native export was not completed; no PPTX file is claimed.

Test sources: `DomainTest`, `HttpTest` and `AuthTest` in `backend/src/test/java/edu/campus/`.

<!-- PAGE -->

## 7. Conclusion and practical limitations

Java connects student records, courses and enrollment decisions through one shared service. The domain model demonstrates two inheritance links and interface-based behavior. Validation and checked exceptions explain failures, while synchronized operations coordinate the registration check and save.

Local file mode supports the academic demonstration. Live mode is implemented for JDBC PostgreSQL persistence and verified, allowlisted Supabase administrators. The web interface supplements the required console program; both call the same service.

The global revision approach favors clarity over high write throughput. Student self-service, prerequisites, timetable conflicts and institutional grade approval are extensions. The 93 local backend checks and documented browser flow passed. Supabase TLS/schema/RLS and JDBC write/read are verified; production health and the six-course catalogue confirm live PostgreSQL. The user confirmed administrator sign-in opens the live workspace.

## 8. Submission package and presentation

The repository includes the Java source, web source, database schema, run/deployment guidance, concept map, editable system flowchart and a 30-question viva guide. The Canva presentation has 10 slides with text at least 36 px and no viva slides; its corrected results wording is saved and verified. Native export was not completed, so a PPTX file is not claimed; slide-content notes remain in the repository. Team details are recorded above; verify the final printed spelling before submission.

Every team member should be able to trace one registration from console/browser input to the Java service and repository, explain why duplicate/capacity checks exist, and point to each required Java concept in the source.

## References

- [Java 21 HttpServer API](https://docs.oracle.com/en/java/javase/21/docs/api/jdk.httpserver/com/sun/net/httpserver/HttpServer.html)
- [Oracle synchronized methods tutorial](https://docs.oracle.com/javase/tutorial/essential/concurrency/syncmeth.html)
- [Oracle try-with-resources tutorial](https://docs.oracle.com/javase/tutorial/essential/exceptions/tryResourceClose.html)
- [Vercel Container Runtime](https://vercel.com/docs/functions/runtimes/container)
- [Supabase PostgreSQL connections](https://supabase.com/docs/guides/database/connecting-to-postgres)
- [Supabase data security](https://supabase.com/docs/guides/database/secure-data)
- [PostgreSQL explicit locking](https://www.postgresql.org/docs/current/explicit-locking.html)

The supplied college assignment images are the source of the academic requirements. The implementation and verified test evidence, rather than website styling, determine whether those requirements are satisfied.
