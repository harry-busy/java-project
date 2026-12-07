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
