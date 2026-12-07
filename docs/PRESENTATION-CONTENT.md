# Course26 presentation content

Exactly 10 slides have been authored in the user's Canva template. This file records the slide content and prepared results correction; it is not the native presentation. The final results correction is approved, saved and verified.

Template: https://www.canva.com/templates/EAGqwpf_JeA/

Canva design: https://www.canva.com/d/UPyJetYWm4X9YAU

Status: a clean copy is saved as exactly 10 Canva slides. All text is at least 36 px, with editable diagrams and clickable demo links. No viva slide is included. The final 56 + 26 + 11 = 93 results and live PostgreSQL/sign-in wording are approved, saved and read-back verified.

## Slide 1

Course26

Course26

Student and Course
Management System

Java Programming

23BS5PCJAP / CSBS

B.M.S. College of Engineering • CSBS

Harshal Gandhi  |  1BM24CB026
Anuhya G  |  1BM24CB011

Anjali  |  1BM24CB008
Bhavya Singh  |  1BM24CB018

## Slide 2

Project overview

Course26 maintains student identities, courses and enrollment records. Its Java console and browser interface call the same StudentService, so validation, duplicate checks and capacity rules stay consistent.

Staff can register or withdraw a student, record grades and review academic history. The implementation demonstrates constructors, inheritance, interfaces, exceptions and synchronized Java tasks, with persistent repositories behind the shared service.

## Slide 3

Course26

One service, two ways to use it

Interfaces

ConsoleApp and ApiServer
collect input and display results.

StudentService

Validates records, checks conflicts
and coordinates persistence.

Repository

FileRepository stores local JSON.
JdbcRepository uses PostgreSQL.

Both interfaces use the same Java domain objects and business rules. The Repository interface separates those rules from storage, so a local demonstration and a JDBC deployment follow the same registration flow.

## Slide 4

Course26

Unit 1: constructors and overloading

public Student(String name, String email,
               String usn) {
  this(UUID.randomUUID().toString(), name,
       email, usn, "Computer Science", 1);
}

saveStudent(Map<String,Object> input)
saveStudent(String id, Map<String,Object> input)

this(...) delegates to another constructor. The overload without an ID creates a student; the ID overload updates one. Java selects the method from its parameters.

static MAX_SEMESTER belongs to the class.

More than five classes: Person, Student, ScholarshipStudent, Course,
Enrollment and StudentService each have a defined responsibility.

## Slide 5

Course26

Unit 2: inheritance and polymorphism

Person  (abstract)

implements Reportable

Student extends Person

Stores USN, department and semester

ScholarshipStudent

Overrides role() and summary()

The chain contains two inheritance steps. Person provides shared identity, while Student and ScholarshipStudent specialize it.

Reportable declares summary(). An interface reference can point to a ScholarshipStudent.

Reportable item = scholarshipStudent;
item.summary();

Runtime dispatch selects the overridden summary().

## Slide 6

Course26

Unit 3: packages and exception handling

package edu.campus;

public class RegistrationException
    extends Exception {
  public RegistrationException(String message) {
    super(message);
  }
}

Service methods declare throws RegistrationException and throw it when a registration rule fails. The CLI catches the error; the API maps it to a response. A finally block closes the HTTP exchange.

Validation fails
throw RegistrationException

Caller catches the exception
Display a useful error

Cleanup still runs
finally closes the exchange

## Slide 7

Unit 4:
threads

Five Java tasks compete for one available seat. synchronized keeps the check and registration together: one request succeeds and four are rejected.

The live demo returns real thread IDs, timing and results.

Concurrent Java
requests

1

5

Seat available

Course26

## Slide 8

Course26

Registration workflow and data model

Choose student
and course

Valid IDs,
no duplicate,
seat available?

Persist
atomically

View student
record

Yes

No: reject request

Student

id (PK)
usn, name, email

Enrollment

student_id (FK)
course_id (FK)
status, grade

Course

id (PK)
code, credits, capacity

## Slide 9

Course26

Open the working project

Use the workspace to maintain students and courses, register a student, update grades and inspect academic records. Menus and lists expose the working flows.

The thread demo runs competing Java tasks and shows the accepted and rejected results.

Each button opens the live deployment in your browser.

Open Course26 website  →

Open management workspace  →

Run Java thread demo  →

## Slide 10

Course26

Verified results and conclusion

Domain, storage, JSON
and concurrency

56

HTTP behavior

26

Authorization (mock)

11

Total passed checks

93

Course26 combines the required Java console program with a deployed browser interface. The 93 checks cover domain rules, persistence, JSON, JDBC configuration, HTTP behavior and authorization.

Eleven authorization checks use a mock identity provider. Live Supabase PostgreSQL and administrator sign-in were confirmed separately.

View source on GitHub  →

## Clickable links

- Website: https://course26-ruddy.vercel.app
- Management workspace: https://course26-ruddy.vercel.app/workspace
- Java thread demo: https://course26-ruddy.vercel.app/demo
- Source: https://github.com/harry-busy/java-project

Canva slides use hyperlinks; they do not contain application dropdown controls. The user explicitly selected clickable demo links.
