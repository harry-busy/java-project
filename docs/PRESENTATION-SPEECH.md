# Course26 presentation speech
## A simple guide for all four speakers

Use this guide with the **10-slide Canva presentation**. The spoken sections are ready to read aloud. The examples and operator checklist are for practice; do not read every note during the presentation.

Allow about **9–10 minutes**, including a two-minute live demonstration. Speak slowly, point to the diagrams, and pause when the next person takes over. The roles below divide the presentation and questions; they do not claim that one person alone developed a feature.

| Speaker | USN | Slides | Main responsibility |
| --- | --- | --- | --- |
| Harshal Gandhi | 1BM24CB026 | 1–3 | Introduce the problem and explain how the system works |
| Anuhya G | 1BM24CB011 | 4–5 | Explain Java objects, constructors, overloading and inheritance |
| Anjali | 1BM24CB008 | 6–7 | Explain errors, cleanup and competing Java threads |
| Bhavya Singh | 1BM24CB018 | 8–10 | Explain records, operate the demo and present the results |

## Understand these examples first

**Class, object and constructor.** Think of a blank student form as the design of the information we need. A class describes that design. A filled form for one student is like an object: one particular set of details. A constructor prepares that new object with its starting values.

**Overloading, this and static.** Creating a student needs the details. Editing a student also needs the existing student's ID. Our two saveStudent methods have the same name but different parameters. The word this refers to the current object; this(...) calls another constructor in the same class. A static value is shared by the class, like one maximum-semester rule for everyone.

**Inheritance and interface.** A scholarship student is still a student, and a student is still a person. They share basic information but can add special details. An interface is a promise about what an object can do. Reportable promises a summary() method.

**Polymorphism.** Imagine asking both an ordinary student and a scholarship student, “Introduce yourself.” The question is the same, but their answers can differ. Calling summary() through Reportable works in the same way: Java uses the actual object's version.

**Exception and finally.** At a college registration counter, a full course should produce a clear explanation rather than a broken process. An exception carries that problem to the code that handles it. finally is like closing the counter's file after handling a request, whether it succeeded or failed.

**Threads and synchronization.** Think of five people asking for the last seat together. If everybody checks the empty seat before anyone records the booking, it could be promised more than once. synchronized lets one thread complete the protected check-and-save section at a time.

**Tables and foreign keys.** Keep one student list and one course list. A third list records who joined which course. Its foreign keys are references to the student and course IDs, like writing the correct student number and course number on a registration slip.

**API and JDBC.** The API is the agreed way the browser asks the Java server for work. JDBC is Java's way of connecting to the database. The browser displays the form; Java applies the rules; the database keeps the records.

## Harshal — Slide 1: Course26
### Ready-to-read speech

Good morning. We are Harshal Gandhi, Anuhya G, Anjali and Bhavya Singh from CSBS at B.M.S. College of Engineering. Our Java Programming project is Course26, a Student and Course Management System.

We chose the first assignment topic: student registration and records. We will show the working application and explain the Java concepts behind it. The project includes the required console application, along with a browser interface for easier use.

## Harshal — Slide 2: Project overview
### Ready-to-read speech

Imagine keeping student details, course choices and grades in separate notebooks. A repeated registration or a missed update can make those records confusing.

Course26 brings these tasks together. An administrator can add students and courses, register a student, withdraw a registration, enter a grade and view academic records. The system checks important rules, such as whether a student already joined a course and whether a seat is available. This gives us a practical use for the Java concepts in our syllabus.

## Harshal — Slide 3: One service, two ways to use it
### Ready-to-read speech

There are two ways to use our project: the Java console and the website. Both send their work to the same StudentService. Think of this service as the college office that checks every request.

The Java HTTP server receives requests from the browser through an API, which means an agreed set of requests and responses. StudentService applies the rules. A repository handles storage. Locally, it can use a JSON file. In live mode, JDBC connects Java to PostgreSQL in Supabase. We keep these responsibilities separate so both interfaces follow the same rules.

### Handoff to Anuhya

Anuhya will now explain how we used classes, constructors and inheritance to build these features.

## Anuhya — Slide 4: Unit 1 — constructors and overloading
### Ready-to-read speech

A class is like a blank form describing the information we need. An object is one filled form for a particular student. A constructor gives that new object its starting values.

Our Student constructor receives details such as name, email and USN. The this(...) call reuses another constructor instead of repeating the setup. More generally, this refers to the current object.

We also use method overloading. One saveStudent method receives details to create a student. Another receives an ID as well, so it can edit an existing student. Java chooses between them from the parameters.

The static MAX_SEMESTER constant is one shared limit. Our project also has more than five classes, with separate jobs for students, courses, enrollments and services.

## Anuhya — Slide 5: Unit 2 — inheritance and polymorphism
### Ready-to-read speech

A scholarship student is a student, and a student is a person. Our classes follow that idea: Person, then Student, then ScholarshipStudent. This gives two inheritance steps and avoids repeating common identity information.

Person is abstract, so it provides a shared base rather than representing a complete student by itself. Reportable is an interface: a promise that an object can provide summary().

ScholarshipStudent overrides methods to give its own version. When we call summary() through a Reportable reference, Java chooses the actual object's method at runtime. This is polymorphism: the same request can produce the correct answer for different object types.

Overloading changes the parameters of methods with the same name. Overriding gives an inherited method a new implementation.

### Handoff to Anjali

Anjali will show how the program handles invalid requests and protects the last available course seat.

## Anjali — Slide 6: Unit 3 — packages and exception handling
### Ready-to-read speech

Our Java files belong to the edu.campus package. A package groups related classes, like keeping one subject's notes in the same folder.

Suppose a student tries to join the same course twice, or the course is full. StudentService throws our RegistrationException with a useful message. Because it is a checked exception, the calling code must handle it or declare it.

The console catches the problem and explains it. The API turns it into an error response for the browser. A finally block closes the HTTP exchange after handling the request. This means a failed registration is explained clearly, while cleanup still happens.

## Anjali — Slide 7: Unit 4 — threads
### Ready-to-read speech

Now imagine five people asking for the last seat at the same time. A thread is a separate path of work inside the running Java program.

Our registration method uses synchronized. It protects the seat check and registration together, so another thread cannot enter that protected section halfway through.

In the demonstration, five Java tasks compete for one seat. One succeeds and four are rejected. We do not predict which task wins, because thread timing can change. The page shows the actual results, thread IDs and timing. The laboratory uses temporary synthetic data, so it does not change our workspace records.

### Handoff to Bhavya

Bhavya will now connect this logic to the database diagram and demonstrate the application.

## Bhavya — Slide 8: Registration workflow and data model
### Ready-to-read speech

Please follow the flowchart from left to right. We choose a student and a course, check that both exist, reject a duplicate registration, and check the available seats. A valid request is saved before success is reported.

The tables below keep different kinds of information separate. Student stores student details. Course stores the course code, credits and capacity. Enrollment connects them and stores the status and grade.

A primary key identifies one row. A foreign key refers to a row in another table. Here, the enrollment's student ID and course ID connect the registration to the correct student and course.

## Bhavya — Slide 9: Open the working project
### Ready-to-read speech and live demonstration

These buttons open the live website, workspace and Java thread demonstration. We have confirmed administrator login on the live Java 21 system with Supabase. The catalogue has six courses, and fictional students were not automatically inserted into the live database.

I will now use a clearly named demonstration student. First, I create the student and register them for Java Programming. Next, I update the registration to Completed with grade A. The academic record shows that course, its four credits and the result.

Finally, I open the thread laboratory, set one seat and five competing requests, and run it. The result should show one success and four rejections. This laboratory requires our administrator session but uses isolated temporary data.

## Bhavya — Slide 10: Verified results and conclusion
### Ready-to-read speech

Our backend passed 93 checks: 56 domain and storage checks, 26 HTTP checks and 11 authorization checks. The later work includes JDBC configuration and secure-connection checks. Automated authorization checks use a mock identity provider; live administrator login was also confirmed separately.

Course26 connects the required console application, Java concepts, a working website and persistent records. Thank you. We are ready to explain the code or demonstrate another flow.

## Live demo operator checklist
### Prepare before presenting

1. Open the presentation and the three live pages below. Sign in as the administrator before starting; do not show or read the password.
2. Confirm Java Programming is available and shows four credits. Keep its course unchanged during the demonstration.
3. Prepare a clearly synthetic student name such as **Demo Learner**. Choose a new USN each time, for example **DEMO26-1530**, changing the suffix to avoid a duplicate. Use an example email such as **demo1530@example.com**.
4. Keep the console backup ready. The live database begins without automatically seeded fictional students; any demonstration student you create is a deliberate test record.

### Perform during Slide 9 — about two minutes

1. In **Workspace**, add the prepared student and confirm the saved entry.
2. Register that student for **Java Programming**.
3. Update the registration to **Completed**, enter grade **A**, and save.
4. Open that student's academic record. Point to **Java Programming**, **4 credits**, **Completed** and **A**.
5. Open **Demo**, go to the last-seat laboratory, set **Course capacity = 1** and **Concurrent students = 5**, then select **Run Java concurrency test**.
6. Point to **1 accepted and 4 rejected**. Explain that the winner may vary. Keep the administrator session active in the same browser.
7. Return to Slide 10.

If any request fails, read the actual message and explain it. Do not announce a successful save before the application confirms it. If the network is unavailable, use the console backup and explain that the live thread result cannot be newly verified offline.

## Console backup and useful links

From the project repository folder in PowerShell, run:

```powershell
.\scripts\run.ps1 -Console
```

This requires Java 21. With no live-database environment configured, the console uses the local demonstration mode. Its data is separate from the live Supabase records. Use the displayed menu to list students and courses, enroll a student, update a result and inspect records.

On macOS or Linux:

```sh
sh scripts/run.sh --console
```

- Website: https://course26-ruddy.vercel.app
- Workspace: https://course26-ruddy.vercel.app/workspace
- Java laboratory: https://course26-ruddy.vercel.app/demo
- Source code: https://github.com/harry-busy/java-project
- 10-slide Canva deck: https://www.canva.com/d/UPyJetYWm4X9YAU

## Who answers which questions?

**Harshal:** Explain the problem, the console requirement, the browser-to-Java request path, HTTP/API and JDBC storage. Start with the college-office example.

**Anuhya:** Explain class versus object, constructors, this, static, method overloading, the inheritance chain, interfaces, overriding and runtime polymorphism. Start with the student-form example.

**Anjali:** Explain packages, checked exceptions, throw versus throws, catch, finally, threads and synchronized. Start with the full-course or last-seat example.

**Bhavya:** Explain the registration decisions, primary and foreign keys, grades and records, the live demo, test totals and the current 93-check result. Start with the registration-slip example.

These are presentation responsibilities, not claims about exclusive development ownership. Any member can add to an answer. If unsure about a detail, open the relevant source file and explain what the code actually does.
