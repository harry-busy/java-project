package edu.campus;

import java.util.*;

public record Enrollment(
    String id,
    String studentId,
    String courseId,
    String registeredAt,
    String status,
    String grade) {
  public Map<String, Object> toMap() {
    return Map.of(
        "id",
        id,
        "studentId",
        studentId,
        "courseId",
        courseId,
        "registeredAt",
        registeredAt,
        "status",
        status,
        "grade",
        grade);
  }

  public static Enrollment fromMap(Map<String, Object> m) {
    return new Enrollment(
        m.get("id").toString(),
        m.get("studentId").toString(),
        m.get("courseId").toString(),
        m.get("registeredAt").toString(),
        m.get("status").toString(),
        m.get("grade").toString());
  }
}
