# System diagrams

These diagrams describe the agreed Java architecture. Reconcile exact method names with the final source before the viva. Use `system-flow.excalidraw` for movable boxes, arrows and notes; use the Mermaid below for text-based editing.

## Class diagram

```mermaid
classDiagram
direction TB
class Reportable {
  <<interface>>
  +summary() String
}
class Person {
  <<abstract>>
  -String id
  -String name
  -String email
}
class Student {
  -String usn
  -String department
  -int semester
}
class ScholarshipStudent {
  +role() String
  +summary() String
}
class Course {
  -String id
  -String code
  -String title
  -int credits
  -int capacity
}
class Enrollment {
  -String id
  -String studentId
  -String courseId
  -String status
}
class StudentService {
  +saveStudent()
  +enroll()
  +withdraw()
  +records()
}
class RegistrationException {
  +String message
}
class ConsoleApp
class ApiServer
class Repository {
  <<interface>>
}
Person <|-- Student
Student <|-- ScholarshipStudent
Reportable <|.. Person
Reportable <|.. Course
Student "1" --> "0..*" Enrollment
Course "1" --> "0..*" Enrollment
ConsoleApp --> StudentService
ApiServer --> StudentService
StudentService --> Repository
StudentService ..> RegistrationException : throws
```

The class diagram is conceptual: final field names, interface implementations and method signatures must match the code. The relationship cardinalities and two-link inheritance chain are the key design facts.

## Registration with expected failures

```mermaid
flowchart TD
  A([Register for a course]) --> B{Cloud or local demo?}
  B -->|Cloud| C[Verify bearer identity and authorization]
  B -->|Local| D[Use explicit synthetic demo actor]
  C --> E{Authorized?}
  E -->|No| X[401 / 403; no mutation]
  E -->|Yes| F[Validate identifiers and input]
  D --> F
  F --> G{Valid input?}
  G -->|No| Y[400; show actionable validation error]
  G -->|Yes| H[Load student and course]
  H --> I{Both exist?}
  I -->|No| Z[404; no enrollment]
  I -->|Yes| J[Enter synchronized local operation / read consistent snapshot]
  J --> K[Cloud save: lock revision row; reject stale snapshot]
  K --> L{Student and course valid?}
  L -->|No| R[RegistrationException; roll back]
  L -->|Yes| M{Already enrolled?}
  M -->|Yes| R
  M -->|No| N{Seat available?}
  N -->|No| R
  N -->|Yes| O[Insert enrollment and persist]
  O --> P{Save successful?}
  P -->|No| R
  P -->|Yes| Q[Commit; return saved record]
  Q --> S[Refresh student records and course count]
  R --> T[409 for business conflict / 503 for unavailable persistence]
  T --> U[Keep user input; offer retry or another course]
  S --> V([Finished])
```

## Planned deployment and trust boundaries

```mermaid
flowchart LR
  U[Browser] -->|HTTPS same origin| V[Vercel OCI container]
  V --> F[Built frontend static files]
  V --> J[Java HttpServer /api]
  J --> A[Verify Supabase user and role]
  J --> S[Shared StudentService]
  C[Java console] --> S
  S --> L[Explicit local file repository]
  S --> P[JDBC PostgreSQL repository]
  P --> D[(Supabase PostgreSQL)]
  ENV[Server environment secrets] -.-> P
  A --> AUTH[Supabase Auth]
```

`synchronized` protects a shared Java object within one JVM. Database transactions, constraints and revision locking protect hosted state across multiple container instances. Vercel's container filesystem is not the system of record.

## Diagram editing

The Excalidraw scene includes five grouped areas: user journeys, enrollment decisions, Java concepts, persistence/deployment, and demonstration notes. Every shape, label and connector is an editable element. Rectangles group the title text with their node so labels move with boxes. The SVG companion is useful in reports, while the `.excalidraw` file preserves editability.

Excalidraw uses scene JSON with `elements`, `appState` and `files`. [Official serialization source](https://github.com/excalidraw/excalidraw/blob/master/packages/excalidraw/data/json.ts)

Vercel deployment is intentionally deferred at the user's request. The Supabase URL/public key have been provided, but JDBC credentials, applied schema and administrator Auth UUID remain pending. The implemented cloud adapter has not been tested against the real Supabase project.
