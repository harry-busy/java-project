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
