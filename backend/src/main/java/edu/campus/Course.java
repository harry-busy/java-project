package edu.campus;

import java.util.*;

public record Course(
    String id,
    String code,
    String title,
    String description,
    String category,
    int credits,
    int capacity,
    String instructor,
    String schedule,
    String color)
    implements Reportable {
  @Override
  public String summary() {
    return code + " · " + title + " · " + credits + " credits";
  }

  public Map<String, Object> toMap() {
    return new LinkedHashMap<>(
        Map.of(
            "id",
            id,
            "code",
            code,
            "title",
            title,
            "description",
            description,
            "category",
            category,
            "credits",
            credits,
            "capacity",
            capacity,
            "instructor",
            instructor,
            "schedule",
            schedule,
            "color",
            color));
  }

  public static Course fromMap(Map<String, Object> m) {
    return new Course(
        m.get("id").toString(),
        m.get("code").toString(),
        m.get("title").toString(),
        m.get("description").toString(),
        m.get("category").toString(),
        ((Number) m.get("credits")).intValue(),
        ((Number) m.get("capacity")).intValue(),
        m.get("instructor").toString(),
        m.get("schedule").toString(),
        m.get("color").toString());
  }
}
