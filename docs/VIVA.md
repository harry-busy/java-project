# Course26 viva guide

Prepared 7 December 2026. The core class examples were reconciled with the Java source in `backend/src/main/java/edu/campus/`. These answers do not claim successful live deployment. The backend passed 66 local checks (38 domain/persistence/JSON/concurrency, 21 HTTP, 7 mock-provider authorization). Real Supabase setup is pending and Vercel deployment is intentionally deferred.

## A short opening explanation

Our project manages student records, course information and course registrations. The core application is written in Java and can be used from a console. The web interface gives the same operations a browser interface. Both entry points call a shared registration service, so a student cannot bypass the same capacity and duplicate-registration rules by choosing a different interface. Supabase provides the hosted PostgreSQL database when cloud mode is configured. The project demonstrates object-oriented design, exception handling and synchronized concurrent registration.

## Thirty questions with model answers

1. **What problem does this project solve?**

   It keeps student information, course details and enrollment records together. A registrar can find a student, check available courses and save a registration without maintaining disconnected lists. The system also rejects invalid operations, such as registering twice for the same course while a non-withdrawn registration already exists.

2. **Why did you include a console application when there is a website?**

   The assignment specifically requires a console-based Java application. The website is an additional interface. Keeping a separate `ConsoleApp` also makes it easy to demonstrate Java features without relying on browser animations or internet access.

3. **Where is Java used in this project?**

   Java contains the models, validation, registration rules, repository abstraction, console interface and HTTP API. HTML/CSS/JavaScript handle browser rendering and interactions, while SQL defines database tables and integrity constraints. The browser is not where enrollment authority belongs.

4. **What are the main classes?**

   `Person` represents common person data. `Student` adds academic information, and `ScholarshipStudent` identifies scholarship-supported students through its overridden role and summary; it is not a scholarship payment ledger. `Course` stores a course's details, `Enrollment` links a student and course, and `StudentService` coordinates registration. `ConsoleApp` and `ApiServer` are separate entry points.

5. **What is encapsulation here?**

   An object's internal fields are kept private, and validated constructors or methods control changes. For example, course capacity should not be changed directly to a negative value by another class. Encapsulation lets the model protect its own valid state.

6. **Why do constructors matter?**

   A constructor creates an object with required information and establishes its initial valid state. A `Student` constructor can require a USN and name, rather than allowing an incomplete object to circulate through the application. Overloaded constructors may supply sensible defaults for optional fields.

7. **What does `this` mean?**

   `this` refers to the current object. In `this.name = name`, the left side is the field and the right side is the constructor parameter. A constructor can also call another constructor in the same class with `this(...)`, which must be its first statement.

8. **What is a useful `static` member in this project?**

   `main` is static because the JVM invokes it without first creating the application object. Constants such as allowed semester limits can also be static. A static counter would not be a safe permanent database ID because it resets when the process restarts and is not shared across servers.

9. **What is method overloading?**

   Overloading gives methods the same name but different parameter lists. For example, `saveStudent(Map<String,Object> input)` creates a student, while `saveStudent(String id, Map<String,Object> input)` updates the identified student. The compiler chooses the applicable signature; changing only the return type is not enough.

10. **How is overriding different from overloading?**

    Overriding replaces an inherited instance method's behavior in a subclass, using a compatible signature. `ScholarshipStudent.summary()` overrides the inherited summary implementation. Overloading changes the parameter list and is resolved by the applicable method signature, while overriding participates in runtime dispatch.

11. **Where are the two levels of inheritance?**

    The chain is `Person -> Student -> ScholarshipStudent`. There are two inheritance links. Common name/email behavior belongs to `Person`, academic identity belongs to `Student`, and the scholarship type overrides role/reporting in `ScholarshipStudent`.

12. **Why use an abstract class?**

    `Person` can contain shared state and behavior while requiring subclasses to provide a description. It is abstract because the application works with specific kinds of people rather than creating a generic person for registration. An abstract class may have constructors and concrete methods even though it cannot be instantiated directly.

13. **Why use an interface for the repository?**

    `Repository` defines the persistence operations required by the service. A local repository and a Supabase repository can implement that contract. The service depends on what storage can do, which makes its rules easier to test and avoids tying console logic to a particular database client.

14. **Can you demonstrate runtime polymorphism?**

    Put a `Student` and an `ScholarshipStudent` into a `List<Person>` and call `summary()` on each. The variable type is `Person`, but Java chooses the overridden implementation belonging to the actual object. The demonstration should appear in a real person/student report rather than an unused sample method.

15. **What is the purpose of a package?**

    A package groups related Java classes and gives them a namespace. `edu.campus` groups the project classes; their model, service, repository and interface responsibilities remain separate classes. Packages also affect access rules such as package-private visibility.

16. **Why create a custom exception?**

    `RegistrationException` represents an expected registration failure, such as a full course or duplicate enrollment. It gives the caller a meaningful reason to show to the user. It is more useful than returning `false`, which does not explain what prevented registration.

17. **What is the difference between `throw` and `throws`?**

    `throw` actually raises an exception, for example when no seat remains. `throws` appears in a method declaration and tells callers that the method may propagate that checked exception. A caller must catch a checked exception or declare that it also throws it.

18. **Why is the custom exception checked or unchecked?**

    The implemented `RegistrationException` extends `Exception`, so it is checked. `StudentService` declares it and the CLI/API handles the expected failure. It also carries a response status so a duplicate/full-course conflict can be distinguished from invalid input.

19. **What do `try`, `catch` and `finally` do?**

    `try` encloses an operation that may fail, and `catch` handles a selected failure. `finally` performs cleanup or completion work when control leaves the block. For example, `ApiServer.handle` closes its HTTP exchange in `finally`, whether the request succeeds or an exception is mapped to an error response. A `finally` block must not return a value or throw a new avoidable exception that hides the original problem.

20. **Why use try-with-resources if the assignment mentions `finally`?**

    Try-with-resources reliably closes resources implementing `AutoCloseable`, such as readers or JDBC statements. It is appropriate for routine resource cleanup. Here the HTTP request exchange closes in `ApiServer.handle`'s `finally`, while JDBC resources use try-with-resources. Resource leaks should not be introduced just to display a keyword. [Oracle try-with-resources tutorial](https://docs.oracle.com/javase/tutorial/essential/exceptions/tryResourceClose.html)

21. **What is a race condition in this project?**

    Suppose one seat remains. Two threads both read the same available-seat count before either saves an enrollment, and both accept. The result exceeds capacity. The check and the state change must be coordinated as one operation, not protected separately.

22. **What does `synchronized` protect?**

    A synchronized instance method locks its receiver object. Two threads calling synchronized methods on that same object cannot execute those protected sections simultaneously. It also helps make protected writes visible to subsequent synchronized access. Locking different service objects does not create a shared critical section. [Oracle synchronized methods tutorial](https://docs.oracle.com/javase/tutorial/essential/concurrency/syncmeth.html)

23. **Does Java synchronization solve cloud concurrency too?**

    It protects threads sharing one JVM object. Separate Vercel instances have different memory and locks. The hosted database must therefore enforce duplicate constraints and coordinate seat allocation transactionally, using the implementation's locked `campus_meta` revision row and expected-revision comparison. A stale snapshot is rejected before any replacement state commits. [PostgreSQL locking documentation](https://www.postgresql.org/docs/current/explicit-locking.html)

24. **How will you demonstrate multithreading?**

    Create a course with one remaining seat and start two registration tasks together using a shared service. Wait for both tasks to finish, then inspect their outcomes and the final stored count. The expected result is one success and one meaningful failure. Repeating the test helps expose a race, but a passing run alone does not prove every concurrency case.

25. **Why is enrollment a separate entity/table?**

    A student may take many courses, and a course may contain many students. `Enrollment` represents that many-to-many relationship and stores information about the relationship, such as registration time, status and grade. The current model has no term entity. The service and database active-registration rule prevent duplicate non-withdrawn student/course pairs while retaining withdrawn history.

26. **What is a database transaction?**

    A transaction groups related operations so they succeed or fail together. Registration should not consume a seat without saving the enrollment, or save the enrollment without a consistent capacity decision. On an error the operation rolls back, leaving the database in a valid state.

27. **What is the difference between authentication and authorization?**

    Authentication establishes who the caller is; authorization decides what that caller may do. This build verifies the Supabase user through `/auth/v1/user`, then checks that user ID against the server-side `ADMIN_USER_IDS` allowlist. Protected records and mutations are administrator operations; student self-service is not implemented. The backend enforces this even if the browser hides buttons. [Supabase Auth overview](https://supabase.com/docs/guides/auth)

28. **Why not put the database password in the frontend?**

    Browser code is available to users, so any password in its bundle is exposed. Secret/service-role credentials belong on a trusted backend. Supabase publishable keys identify the project and can support Auth, while the JDBC backend keeps database credentials server-side and enforces its administrator access checks. Database grants/RLS provide an additional database boundary; they do not replace backend checks for privileged JDBC connections. [Supabase security guidance](https://supabase.com/docs/guides/database/secure-data)

29. **How can a Java backend be deployed on Vercel?**

    Current Vercel documentation supports an OCI Container Runtime. A Docker image can run a JVM and expose the Java HTTP server on the configured port. This is different from claiming a Java-specific function runtime. Since the container runtime is beta and instances scale down, deployment must be verified and durable records must live in the external database. [Vercel Container Runtime](https://vercel.com/docs/functions/runtimes/container)

30. **What are the limitations and next improvements?**

    Answer using the final tested build. Reasonable next steps may include timetable-conflict checks, prerequisites, advisor approval, stronger audit history or expanded automated tests if these are absent. Do not describe a planned feature as complete. State any local-only or unconfigured cloud behavior clearly and demonstrate what actually runs.

## Demonstration sequence to rehearse

Start the Java console application and show the available menu. Add or find a fictional student, inspect a course, register successfully, then repeat the request to demonstrate a duplicate failure. Show the student's saved record and demonstrate dropping the course. Run the final-seat concurrency case. Open the corresponding web flow and explain which Java service methods it calls. Finally, point to the exact source files demonstrating constructors, overloading, inheritance, polymorphism, packages and exception handling.

## Before the viva

Every group member should be able to explain the registration algorithm, identify the database relationship, and locate each required Java concept in the code. The class examples have been reconciled with the implemented source. Add screenshots only after running the final build. Confirmed team: Harshal Gandhi — 1BM24CB026; Anuhya G — 1BM24CB011; Anjali — 1BM24CB008; Bhavya Singh — 1BM24CB018. Keep the report and slides consistent with the tested deployment; a local demo, a configured hosted database and a verified production deployment are different states.


## Source pointers for rehearsal

Use `Student.java` for constructor overloading/delegation, `StudentService.saveStudent` and `saveCourse` for method overloading, `Person`/`Student`/`ScholarshipStudent` for inheritance and runtime dispatch, `Reportable.summary` for interface behavior, `RegistrationException` for checked failures, `ApiServer.handle` for finally cleanup, and `JdbcRepository.save` for the revision-row transaction. All are under `backend/src/main/java/edu/campus/`.

## Verified demonstration status

The browser workflow created Demo QA Student, registered Rohan for Data Structures, set Completed with grade A, and displayed 3 credits / Completed / A in academic records. The seven authorization checks use a controlled mock provider; no real Supabase connection has been tested. The supplied URL/public key do not replace the pending JDBC credentials, schema and administrator Auth UUID. Vercel deployment is intentionally deferred at the user's request. Final PPT styling awaits its reference.
