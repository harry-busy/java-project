# Assignment requirements and source map

Topic 1: **Student and Course Management System (registration, records)**.

The supplied assignment requires a console-based Java application. The website is an additional interface. Unit 4 is not mandatory for Topic 1 in the assignment, but synchronized multithreading is included at the user's request. Unit 5 remains optional.

This map uses the agreed class names. The core mappings were checked against `backend/src/main/java/edu/campus/`; 93 local backend checks have passed (56 domain/persistence/JSON/JDBC/concurrency, 26 HTTP, 11 mock-provider authorization). The Java demo is deployed at https://course26-ruddy.vercel.app with Java 21.0.13.1 verified. Its `/demo` laboratory produced one success and four rejections for five contenders and one seat. Production health confirms mode live, PostgreSQL persistence and Java 21.0.13.1; the catalogue returns six Supabase courses. Unauthenticated student, enrollment and laboratory requests return 401. The user confirmed administrator sign-in opens the live workspace.

| Requirement | Where to demonstrate it | What to explain |
| --- | --- | --- |
| Five or more classes | `Person`, `Student`, `ScholarshipStudent`, `Course`, `Enrollment`, `StudentService`, CLI/API entry points | Each class has a distinct responsibility |
| Constructors | Model constructors | Required fields and valid initial state |
| `this` | Model constructors | Current object versus parameter; constructor delegation if used |
| `static` | `main` entry points and constants | Class-level behavior; static state is not durable across processes |
| Method overloading | `StudentService.saveStudent(Map)` / `saveStudent(String, Map)` and the `saveCourse` pair | Same name, different parameter list, compile-time signature selection |
| Two inheritance levels | `Person -> Student -> ScholarshipStudent` | Shared person data, academic data, scholarship specialization |
| Abstract class/interface | `Person`, `Reportable` | Common state versus a behavior contract |
| Method overriding | `role()` and `summary()` in Person/Student/ScholarshipStudent | Subclass-specific behavior |
| Runtime polymorphism | Reports through a base-class/interface reference | Actual object selects the overridden implementation |
| User-defined package | Backend Java package declarations | Namespace and separation of responsibilities |
| Custom exception | `RegistrationException` | Meaningful enrollment failures |
| `try/catch/throw/throws/finally` | Service and CLI/API boundary | Failure propagation, recovery and cleanup without hiding the original error |
| Multithreading | Concurrent final-seat registration demonstration | Two independently executing registration tasks |
| Synchronization | Shared service critical section | Atomic check-and-insert within one JVM |
| Durable cloud concurrency | JDBC transaction, global revision-row lock and expected revision check | JVM locks do not coordinate separate server instances |
| Console application | Backend CLI entry point | The full academic workflow works without a browser |
| Source/report | This repository and `REPORT.md`/`REPORT.html` | Traceable implementation and documentation |

## Report requirements from the supplied images

The 4–6 page report should contain the project title; names and USNs of group members; problem statement and objectives; Java concepts mapped to source; system design/class diagram and main flow; key implementation; sample outputs or screenshots; and a conclusion.

The evaluation shown totals five marks: implementation/functionality (2), application of Java concepts (1), demonstration/presentation (1), individual viva/understanding (1).

## Documentation status

Confirmed team: Harshal Gandhi — 1BM24CB026; Anuhya G — 1BM24CB011; Anjali — 1BM24CB008; Bhavya Singh — 1BM24CB018. The [10-slide Canva presentation](https://www.canva.com/d/UPyJetYWm4X9YAU) has all text at least 36 px and no viva slides; the corrected 93-check results and confirmed live sign-in are saved. Native export was not completed; no PPTX file is claimed. `PRESENTATION-OUTLINE.md` and `PRESENTATION-CONTENT.md` retain the content and interaction notes. `system-flow.excalidraw` is an editable diagram; open it in Excalidraw using **Open / Load from file**. `system-flow.svg` is its shareable static companion. `DIAGRAMS.md` contains editable Mermaid definitions.
