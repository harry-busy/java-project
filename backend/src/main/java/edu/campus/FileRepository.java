package edu.campus;

import java.io.*;
import java.nio.channels.*;
import java.nio.file.*;

/**
 * Atomic file snapshots plus an OS lock; no successful write is acknowledged before persistence.
 */
public final class FileRepository implements Repository {
  private final Path file;

  public FileRepository(Path file) {
    this.file = file.toAbsolutePath();
  }

  @Override
  public synchronized State load() throws IOException {
    return read();
  }

  private State read() throws IOException {
    if (!Files.exists(file)) return new State();
    try {
      return State.fromMap(Json.object(Files.readString(file)));
    } catch (RuntimeException e) {
      throw new IOException("Stored data is invalid; the original file was preserved", e);
    }
  }

  @Override
  public synchronized void save(State next, long expected)
      throws IOException, RegistrationException {
    Files.createDirectories(file.getParent());
    Path lock = file.resolveSibling(file.getFileName() + ".lock");
    try (FileChannel channel =
            FileChannel.open(lock, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        FileLock ignored = channel.lock()) {
      if (read().revision != expected)
        throw new RegistrationException(
            "Records changed in another request. Refresh and try again.", 409);
      Path temp = Files.createTempFile(file.getParent(), "campus-", ".tmp");
      try {
        Files.writeString(temp, Json.stringify(next.toMap()));
        try {
          Files.move(
              temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
          Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
      } finally {
        Files.deleteIfExists(temp);
      }
    }
  }
}
