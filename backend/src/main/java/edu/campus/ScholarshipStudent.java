package edu.campus;

public final class ScholarshipStudent extends Student {
  public ScholarshipStudent(
      String id, String name, String email, String usn, String department, int semester) {
    super(id, name, email, usn, department, semester);
  }

  @Override
  public String role() {
    return "ScholarshipStudent";
  }

  @Override
  public String summary() {
    return super.summary() + " — scholarship support recorded";
  }
}
