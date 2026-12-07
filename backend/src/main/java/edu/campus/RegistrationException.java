package edu.campus;

/** Checked domain exception: callers must handle rejected registrations explicitly. */
public final class RegistrationException extends Exception {
  private final int status;

  public RegistrationException(String message) {
    this(message, 400);
  }

  public RegistrationException(String message, int status) {
    super(message);
    this.status = status;
  }

  public int status() {
    return status;
  }
}
