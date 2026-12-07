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
