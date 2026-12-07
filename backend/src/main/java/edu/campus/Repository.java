package edu.campus;

import java.io.IOException;

public interface Repository {
  State load() throws IOException;

  void save(State next, long expectedRevision) throws IOException, RegistrationException;
}
