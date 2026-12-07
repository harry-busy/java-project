package edu.campus;

public abstract class Person implements Reportable {
  protected final String id, name, email;

  protected Person(String id, String name, String email) {
    this.id = id;
    this.name = name;
    this.email = email;
  }

  public String getId() {
    return this.id;
  }

  public String getName() {
    return this.name;
  }

  public String getEmail() {
    return this.email;
  }

  public abstract String role();

  @Override
  public String summary() {
    return name + " (" + role() + ")";
  }
}
