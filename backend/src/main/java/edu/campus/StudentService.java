package edu.campus;

import java.io.*;
import java.time.Instant;
import java.util.*;

/** All console and HTTP entry points share these validated, synchronized operations. */
public final class StudentService {
  public static final int MAX_SEMESTER = 12;
  private final Repository repository;

  public StudentService(Repository repository) {
    this.repository = Objects.requireNonNull(repository);
  }

  private State read() throws IOException {
    return repository.load();
  }

  private void commit(State state) throws IOException, RegistrationException {
    long expected = state.revision;
    state.revision++;
    repository.save(state, expected);
  }

  private static String text(Map<String, Object> m, String key, String fallback, int max)
      throws RegistrationException {
    Object raw = m.getOrDefault(key, fallback);
    if (!(raw instanceof String)) throw new RegistrationException(key + " must be text");
    String v = ((String) raw).strip();
    if (v.isEmpty() || v.length() > max)
      throw new RegistrationException(key + " must contain 1–" + max + " characters");
    return v;
  }

  private static int integer(Map<String, Object> m, String key, int fallback, int min, int max)
      throws RegistrationException {
    Object v = m.getOrDefault(key, fallback);
    try {
      int n = new java.math.BigDecimal(v.toString()).intValueExact();
      if (n < min || n > max) throw new ArithmeticException();
      return n;
    } catch (Exception e) {
      throw new RegistrationException(key + " must be an integer from " + min + " to " + max);
    }
  }

  private static void fields(Map<String, Object> m, Set<String> allowed)
      throws RegistrationException {
    for (String k : m.keySet())
      if (!allowed.contains(k)) throw new RegistrationException("Unknown field: " + k);
  }

  private static Student student(State s, String id) throws RegistrationException {
    Student v = s.students.get(id);
    if (v == null) throw new RegistrationException("Student not found", 404);
    return v;
  }

  private static Course course(State s, String id) throws RegistrationException {
    Course v = s.courses.get(id);
    if (v == null) throw new RegistrationException("Course not found", 404);
    return v;
  }

  private static long enrolled(State s, String id) {
    return s.enrollments.values().stream()
        .filter(e -> e.courseId().equals(id) && !e.status().equals("Withdrawn"))
        .count();
  }

  private static Map<String, Object> courseMap(State s, Course c) {
    Map<String, Object> m = c.toMap();
    m.put("enrolled", enrolled(s, c.id()));
    return m;
  }

  public synchronized List<Map<String, Object>> students() throws IOException {
    return read().students.values().stream().map(Student::toMap).toList();
  }

  public synchronized List<Map<String, Object>> courses() throws IOException {
    State s = read();
    return s.courses.values().stream().map(c -> courseMap(s, c)).toList();
  }

  public synchronized List<Map<String, Object>> enrollments() throws IOException {
    return read().enrollments.values().stream().map(Enrollment::toMap).toList();
  }

  public synchronized Map<String, Object> saveStudent(Map<String, Object> input)
      throws IOException, RegistrationException {
    return saveStudent(null, input);
  }

  public synchronized Map<String, Object> saveStudent(String id, Map<String, Object> input)
      throws IOException, RegistrationException {
    fields(input, Set.of("name", "email", "usn", "department", "semester", "type"));
    State s = read();
    Student old = id == null ? null : student(s, id);
    Map<String, Object> m = old == null ? new HashMap<>() : old.toMap();
    m.putAll(input);
    String name = text(m, "name", "", 100),
        email = text(m, "email", "", 254).toLowerCase(Locale.ROOT),
        usn = text(m, "usn", "", 30).toUpperCase(Locale.ROOT),
        dept = text(m, "department", "Computer Science", 100),
        type = text(m, "type", "Student", 30);
    int semester = integer(m, "semester", 1, 1, MAX_SEMESTER);
    if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
      throw new RegistrationException("Enter a valid email address");
    if (!usn.matches("[A-Z0-9-]{3,30}"))
      throw new RegistrationException("USN must contain 3–30 letters, digits or hyphens");
    if (!Set.of("Student", "ScholarshipStudent").contains(type))
      throw new RegistrationException("Unknown student type");
    for (Student v : s.students.values())
      if (!v.getId().equals(id)
          && (v.getUsn().equalsIgnoreCase(usn) || v.getEmail().equalsIgnoreCase(email)))
        throw new RegistrationException("A student with this USN or email already exists", 409);
    String key = id == null ? UUID.randomUUID().toString() : id;
    Student v =
        type.equals("ScholarshipStudent")
            ? new ScholarshipStudent(key, name, email, usn, dept, semester)
            : new Student(key, name, email, usn, dept, semester);
    s.students.put(key, v);
    commit(s);
    return v.toMap();
  }

  public synchronized Map<String, Object> saveCourse(Map<String, Object> m)
      throws IOException, RegistrationException {
    return saveCourse(null, m);
  }

  public synchronized Map<String, Object> saveCourse(String id, Map<String, Object> input)
      throws IOException, RegistrationException {
    fields(
        input,
        Set.of(
            "code",
            "title",
            "description",
            "category",
            "credits",
            "capacity",
            "instructor",
            "schedule",
            "color"));
    State s = read();
    Course old = id == null ? null : course(s, id);
    Map<String, Object> m = old == null ? new HashMap<>() : old.toMap();
    m.putAll(input);
    String code = text(m, "code", "", 30).toUpperCase(Locale.ROOT),
        title = text(m, "title", "", 150),
        description =
            text(m, "description", "Course information will be updated by the department.", 3000),
        category = text(m, "category", "Computer Science", 100),
        instructor = text(m, "instructor", "To be assigned", 100),
        schedule = text(m, "schedule", "To be announced", 150),
        color = text(m, "color", "#85CED1", 20);
    int credits = integer(m, "credits", 3, 1, 12), capacity = integer(m, "capacity", 40, 1, 1000);
    if (!code.matches("[A-Z0-9-]{2,30}"))
      throw new RegistrationException("Course code must contain letters, digits or hyphens");
    if (!color.matches("#[0-9a-fA-F]{6}"))
      throw new RegistrationException("Color must be a six-digit hex color");
    for (Course c : s.courses.values())
      if (!c.id().equals(id) && c.code().equalsIgnoreCase(code))
        throw new RegistrationException("Course code already exists", 409);
    if (id != null && enrolled(s, id) > capacity)
      throw new RegistrationException("Capacity cannot be lower than existing registrations", 409);
    String key = id == null ? UUID.randomUUID().toString() : id;
    Course c =
        new Course(
            key,
            code,
            title,
            description,
            category,
            credits,
            capacity,
            instructor,
            schedule,
            color);
    s.courses.put(key, c);
    commit(s);
    return courseMap(s, c);
  }

  public synchronized Map<String, Object> enroll(String studentId, String courseId)
      throws IOException, RegistrationException {
    State s = read();
    student(s, studentId);
    Course c = course(s, courseId);
    for (Enrollment e : s.enrollments.values())
      if (e.studentId().equals(studentId)
          && e.courseId().equals(courseId)
          && !e.status().equals("Withdrawn"))
        throw new RegistrationException("Student is already registered for this course", 409);
    if (enrolled(s, courseId) >= c.capacity())
      throw new RegistrationException("This course is full", 409);
    Enrollment e =
        new Enrollment(
            UUID.randomUUID().toString(),
            studentId,
            courseId,
            Instant.now().toString(),
            "Enrolled",
            "");
    s.enrollments.put(e.id(), e);
    commit(s);
    return e.toMap();
  }

  public synchronized Map<String, Object> updateEnrollment(String id, Map<String, Object> input)
      throws IOException, RegistrationException {
    fields(input, Set.of("grade", "status"));
    State s = read();
    Enrollment old = s.enrollments.get(id);
    if (old == null) throw new RegistrationException("Enrollment not found", 404);
    if (input.containsKey("grade") && !(input.get("grade") instanceof String)
        || input.containsKey("status") && !(input.get("status") instanceof String))
      throw new RegistrationException("Grade and status must be text");
    String
        grade =
            input.getOrDefault("grade", old.grade()).toString().strip().toUpperCase(Locale.ROOT),
        status = input.getOrDefault("status", old.status()).toString();
    if (!Set.of("", "O", "A+", "A", "B+", "B", "C", "P", "F").contains(grade))
      throw new RegistrationException("Choose a valid grade: O, A+, A, B+, B, C, P or F");
    if (!Set.of("Enrolled", "Completed", "Withdrawn").contains(status))
      throw new RegistrationException("Choose Enrolled, Completed or Withdrawn");
    if (old.status().equals("Withdrawn") && !status.equals("Withdrawn")) {
      for (Enrollment e : s.enrollments.values())
        if (!e.id().equals(id)
            && e.studentId().equals(old.studentId())
            && e.courseId().equals(old.courseId())
            && !e.status().equals("Withdrawn"))
          throw new RegistrationException("Student already has an active registration", 409);
      if (enrolled(s, old.courseId()) >= course(s, old.courseId()).capacity())
        throw new RegistrationException("This course is full", 409);
    }
    if (status.equals("Completed") && grade.isEmpty())
      throw new RegistrationException("A completed course needs a grade");
    Enrollment e =
        new Enrollment(id, old.studentId(), old.courseId(), old.registeredAt(), status, grade);
    s.enrollments.put(id, e);
    commit(s);
    return e.toMap();
  }

  public synchronized void withdraw(String id) throws IOException, RegistrationException {
    updateEnrollment(id, Map.of("status", "Withdrawn"));
  }

  public synchronized void deleteStudent(String id) throws IOException, RegistrationException {
    State s = read();
    student(s, id);
    if (s.enrollments.values().stream().anyMatch(e -> e.studentId().equals(id)))
      throw new RegistrationException(
          "This profile is retained because it has academic history. Withdrawals preserve that"
              + " history.",
          409);
    s.students.remove(id);
    commit(s);
  }

  public synchronized void deleteCourse(String id) throws IOException, RegistrationException {
    State s = read();
    course(s, id);
    if (s.enrollments.values().stream().anyMatch(e -> e.courseId().equals(id)))
      throw new RegistrationException(
          "This course has academic records and cannot be deleted", 409);
    s.courses.remove(id);
    commit(s);
  }

  public synchronized Map<String, Object> records(String studentId)
      throws IOException, RegistrationException {
    State s = read();
    Student student = student(s, studentId);
    List<Map<String, Object>> records = new ArrayList<>();
    int credits = 0;
    for (Enrollment e : s.enrollments.values())
      if (e.studentId().equals(studentId)) {
        Map<String, Object> m = new LinkedHashMap<>(e.toMap());
        Course c = course(s, e.courseId());
        m.put("course", courseMap(s, c));
        records.add(m);
        if (!e.status().equals("Withdrawn")) credits += c.credits();
      }
    return Map.of("student", student.toMap(), "records", records, "totalCredits", credits);
  }

  public synchronized void seedDemo() throws IOException, RegistrationException {
    State s = read();
    if (!s.students.isEmpty() || !s.courses.isEmpty()) return;
    String[] titles = {
      "Java Programming",
      "Data Structures",
      "Database Management",
      "Web Development",
      "Business Analytics",
      "Computer Networks"
    };
    String[] codes = {"23BS5PCJAP", "CS302", "CS303", "CS304", "BS305", "CS306"};
    String[] descriptions = {
      "Build object-oriented applications with classes, inheritance, exceptions and concurrent"
          + " programming.",
      "Organize information with lists, stacks, queues, trees and practical algorithm analysis.",
      "Design relational schemas, write SQL and preserve consistent records through transactions.",
      "Create accessible interfaces and understand the request and response cycle of web"
          + " applications.",
      "Explore data, compare business decisions and communicate results with clear visual"
          + " evidence.",
      "Understand protocols, routing and the network foundations behind connected applications."
    };
    for (int i = 0; i < titles.length; i++) {
      String id = "course-" + (i + 1);
      s.courses.put(
          id,
          new Course(
              id,
              codes[i],
              titles[i],
              descriptions[i],
              i == 4 ? "Business Systems" : "Computer Science",
              i == 0 ? 4 : 3,
              40,
              "Faculty coordinator",
              "Mon & Wed · " + (9 + i) + ":00",
              "#85CED1"));
    }
    s.students.put(
        "student-1",
        new ScholarshipStudent(
            "student-1",
            "Aditi Rao",
            "aditi.rao@example.com",
            "DEMO001",
            "Computer Science and Business Systems",
            5));
    s.students.put(
        "student-2",
        new Student(
            "student-2",
            "Rohan Mehta",
            "rohan.mehta@example.com",
            "DEMO002",
            "Computer Science and Business Systems",
            5));
    s.students.put(
        "student-3",
        new Student(
            "student-3",
            "Sara Khan",
            "sara.khan@example.com",
            "DEMO003",
            "Computer Science and Business Systems",
            5));
    s.enrollments.put(
        "enrollment-1",
        new Enrollment(
            "enrollment-1", "student-1", "course-1", Instant.now().toString(), "Enrolled", ""));
    commit(s);
  }
}
