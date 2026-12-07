# Course26 presentation content

The supplied template has been adapted in Canva across all 14 pages. This file backs up the authored wording; it is not the presentation itself.

Template: https://www.canva.com/templates/EAGqwpf_JeA/

Canva edit URL: https://www.canva.com/d/o60QlT8i1MNGZSJ

Status: all 14 slides drafted and visually reviewed. The Canva connector requires preview approval before committing the transaction. The copied design exists, but these content changes are not saved permanently until commit succeeds.

## Slide 1

Course26

Student and Course Management System

Java Programming / 23BS5PCJAP / CSBS

## Slide 2

Project menu

01

02

Project overview

Java requirements

Course26

03

System architecture

04

Java object model

05

Verified results

06

Constructors and polymorphism

07

Registration safeguards

08

Registration workflow

09

Demonstration steps

10

Console and API

## Slide 3

Project overview

Course26 manages student details, course information and registration records. The Java console program and web interface call the same StudentService, so they apply the same validation and capacity rules.

This Topic 1 mini-project covers registration, withdrawal, grades and student records. Java owns the business logic. The live website and thread demo run on Vercel. Supabase database configuration remains a separate setup step.

## Slide 4

Java requirements

Unit 1

Unit 2

Units 3 and 4

Course26

More than five classes use constructors, this and static members. Student has overloaded constructors. StudentService overloads saveStudent and saveCourse. MAX_SEMESTER is static.

Person is abstract and implements Reportable. Student extends Person. ScholarshipStudent extends Student and overrides role and summary. Calls through Reportable demonstrate runtime polymorphism.

The edu.campus package includes checked RegistrationException. Services throw it and the CLI/API catch it. HTTP exchanges close in finally. Synchronized registration demonstrates Unit 4. Unit 5 is optional.

## Slide 5

System
architecture

Course26

Web and console

Shared Java service

ApiServer serves the browser and JSON routes. ConsoleApp runs independently for the required console demonstration. Both call the same Java business service.

StudentService validates input, checks duplicate enrollment and capacity, preserves withdrawal history and assembles student records.

Storage boundary

Repository separates logic from storage. FileRepository persists synthetic demo data. JdbcRepository implements PostgreSQL transactions and revision checks for the planned Supabase connection.

## Slide 6

Java object model

02

03

Course

Enrollment

04

Service and storage

StudentService coordinates changes. Repository defines load/save. FileRepository and JdbcRepository provide interchangeable storage implementations.

01

Student hierarchy

Person is abstract. Student adds USN, department and semester. ScholarshipStudent overrides role() and summary(). Both inheritance links appear in the source.

A Java record holds code, title, credits, capacity, instructor and schedule. Course implements Reportable.summary().

A Java record joins student and course IDs. It stores registration time, status and grade. Withdrawal preserves its history.

## Slide 7

Verified
results

72 backend checks passed: 38 domain, persistence, JSON and concurrency checks, 26 HTTP checks, and 8 authorization checks with a mock provider. The production thread demo also ran successfully.

Passed backend checks

5

72

Requests competing for one seat

Course26

## Slide 8

Constructors

Polymorphism

Student(String name, String email, String usn) {
  this(UUID.randomUUID().toString(), name,
       email, usn, "Computer Science", 1);
}

Person is abstract.
Student extends Person.
ScholarshipStudent extends Student.

saveStudent(Map<String,Object> input)
saveStudent(String id, Map<String,Object> input)
The parameter list selects the overload.

Reportable person = new ScholarshipStudent(...);
System.out.println(person.summary());
Java calls the subclass implementation.

this(...) delegates to another constructor.
MAX_SEMESTER is a static class constant.
main(...) starts the application without an object.

ScholarshipStudent overrides role() and summary().
The reference exposes the Reportable contract.
Runtime dispatch uses the actual object's method.

## Slide 9

Registration
safeguards

Validation

Synchronization

Reject invalid input, unknown records, duplicate enrollment and full courses. RegistrationException supplies an actionable message and response status.

A synchronized service method protects the full check-and-save operation in one JVM. The production demo accepted one of five contenders for the final seat.

Persistence

File writes preserve committed data. PostgreSQL saves lock campus_meta, compare its revision and roll back stale changes. Separate JVMs need database coordination.

## Slide 10

Registration
workflow

Authenticate the administrator in live mode. Load the student and course. Reject missing records, duplicate registration and a full course. Persist the enrollment, then show the saved academic record.

1. Choose a student and course

2. Validate and save the enrollment

3. Open records or withdraw

## Slide 11

Create

Register

Complete

Inspect

Demonstration

Create Demo QA Student through the actual web interface. Validate the email, USN and semester. The service returns the saved record.

Register Rohan for Data Structures. The service checks both IDs, rejects duplicates and respects the course capacity.

Update the enrollment to Completed with grade A. Completion requires a valid grade, so incomplete academic results cannot pass validation.

Open academic records. The verified browser result showed Data Structures, 3 credits, Completed and A. Run /demo to inspect concurrent Java requests.

## Slide 12

Console and API

ConsoleApp supports student and course maintenance, registration, withdrawal, grades and records. It calls StudentService directly. The HTTP API calls that same service from the browser. Demo mode uses synthetic file-backed records.

GET /api/courses

POST /api/students

POST /api/enrollments

GET /api/records?studentId=...

## Slide 13

Meet Our Team

Course26

Harshal Gandhi
1BM24CB026

Anjali
1BM24CB008

Anuhya G
1BM24CB011

Bhavya Singh
1BM24CB018

B.M.S. College of Engineering
Computer Science and Business Systems
23BS5PCJAP: Java Programming

## Slide 14

Viva

Course26

Open the project

course26-ruddy.vercel.app

Explain your
Java design

Why synchronize registration?

How does polymorphism work?

Why use a repository interface?

Run the live Java thread demo

## Interactions and verification

The agenda and closing viva prompts contain clickable links to relevant Canva slides. The closing slide links to https://course26-ruddy.vercel.app and https://course26-ruddy.vercel.app/demo. Hyperlinks are present in the native text formatting. The connector does not expose a true in-slide dropdown control, so this version uses a clickable menu and lists. No true dropdown is claimed. Test slide navigation in Canva Present mode after saving, because links may behave differently in exported formats.

The deck records 72 passed backend checks: 38 domain/persistence/JSON/concurrency, 26 HTTP and 8 authorization checks against a mock provider. The production Java thread demo accepted one of five requests for a single seat and rejected four. Actual Supabase database connectivity remains unverified pending setup.
