package edu.campus;

import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;

public final class HttpTest {
  private static final HttpClient client = HttpClient.newHttpClient();
  private static int checks;

  private static void check(boolean ok, String label) {
    checks++;
    if (!ok) throw new AssertionError(label);
  }

  private static HttpResponse<String> request(String base, String path, String method, String body)
      throws Exception {
    HttpRequest.Builder b =
        HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(5));
    if (body != null) b.header("Content-Type", "application/json");
    return client.send(
        b.method(
                method,
                body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body))
            .build(),
        HttpResponse.BodyHandlers.ofString());
  }

  @SuppressWarnings("unchecked")
  public static void main(String[] args) throws Exception {
    Path dir = Files.createTempDirectory("campus-http-");
    Process process = null;
    try {
      int port;
      try (ServerSocket socket = new ServerSocket(0)) {
        port = socket.getLocalPort();
      }
      Path frontend = dir.resolve("frontend");
      Files.createDirectories(frontend);
      Files.writeString(
          frontend.resolve("index.html"), "<!doctype html><title>Campus integration</title>");
      for (String extension : List.of("mp4", "woff", "otf", "ico")) {
        Files.writeString(frontend.resolve("fixture." + extension), "asset fixture");
      }
      ProcessBuilder pb =
          new ProcessBuilder(
              Path.of(
                      System.getProperty("java.home"),
                      "bin",
                      System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java")
                  .toString(),
              "-cp",
              System.getProperty("java.class.path"),
              "edu.campus.ApiServer");
      pb.environment().put("PORT", Integer.toString(port));
      pb.environment().put("APP_MODE", "demo");
      pb.environment().put("DATA_FILE", dir.resolve("data.json").toString());
      pb.environment().put("FRONTEND_DIR", frontend.toString());
      pb.environment().remove("DATABASE_URL");
      pb.redirectOutput(dir.resolve("server.log").toFile());
      pb.redirectErrorStream(true);
      process = pb.start();
      String base = "http://127.0.0.1:" + port;
      boolean ready = false;
      for (int i = 0; i < 100; i++) {
        try {
          if (request(base, "/api/health", "GET", null).statusCode() == 200) {
            ready = true;
            break;
          }
        } catch (Exception ignored) {
        }
        Thread.sleep(50);
      }
      check(ready, "HTTP server starts");
      var health = request(base, "/api/health", "GET", null);
      check(
          health.body().contains("local file") && health.body().contains("demo"),
          "Demo mode is explicit");
      check(
          health.headers().firstValue("Cache-Control").orElse("").equals("no-store"),
          "Private API is not cached");
      String policy = health.headers().firstValue("Content-Security-Policy").orElse("");
      check(
          policy.contains("script-src 'self'") && policy.contains("object-src 'none'"),
          "CSP permits local modules and blocks plugins");
      Map<String, String> expectedTypes =
          Map.of("mp4", "video/mp4", "woff", "font/woff", "otf", "font/otf", "ico", "image/x-icon");
      for (var asset : expectedTypes.entrySet()) {
        check(
            request(base, "/fixture." + asset.getKey(), "GET", null)
                .headers()
                .firstValue("Content-Type")
                .orElse("")
                .equals(asset.getValue()),
            "Static MIME type: " + asset.getKey());
      }
      check(
          request(base, "/app/students", "GET", null).body().contains("Campus integration"),
          "SPA route fallback");
      check(request(base, "/missing.css", "GET", null).statusCode() == 404, "Missing asset is 404");
      check(
          request(base, "/api/config", "GET", null).body().contains("supabasePublishableKey"),
          "Public login configuration");
      var created =
          request(
              base,
              "/api/students",
              "POST",
              "{\"name\":\"HTTP"
                  + " Student\",\"email\":\"http@example.com\",\"usn\":\"HTTP001\",\"department\":\"CSBS\",\"semester\":5}");
      check(created.statusCode() == 201, "Create student HTTP 201");
      Map<String, Object> data = (Map<String, Object>) Json.object(created.body()).get("data");
      String id = data.get("id").toString();
      check(
          request(base, "/api/students/" + id, "PATCH", "{\"name\":\"Updated HTTP\"}").statusCode()
              == 200,
          "Edit student");
      check(
          request(
                      base,
                      "/api/enrollments",
                      "POST",
                      Json.stringify(Map.of("studentId", id, "courseId", "course-1")))
                  .statusCode()
              == 201,
          "Enroll through API");
      check(
          request(
                      base,
                      "/api/enrollments",
                      "POST",
                      Json.stringify(Map.of("studentId", id, "courseId", "course-1")))
                  .statusCode()
              == 409,
          "Duplicate returns HTTP 409");
      var records = request(base, "/api/records?studentId=" + id, "GET", null);
      check(
          records.statusCode() == 200
              && records.body().contains("Updated HTTP")
              && records.body().contains("Java Programming"),
          "Records join student and course");
      check(
          request(base, "/api/students/" + id, "DELETE", null).statusCode() == 409,
          "Delete protects academic history");
      check(
          request(base, "/api/students", "POST", "{broken}").statusCode() == 400,
          "Malformed JSON returns HTTP 400");
      check(
          request(base, "/api/nope", "GET", null).statusCode() == 404,
          "Unknown API returns HTTP 404");
      check(
          request(base, "/api/courses", "GET", null).body().contains("enrolled"),
          "Course capacity derives from registrations");
      check(
          request(base, "/api/courses", "GET", null).body().contains("#85CED1"),
          "Synthetic courses use the approved flat blue");
      String studentsBefore = request(base, "/api/students", "GET", null).body();
      HttpResponse<String> race =
          request(base, "/api/demo/concurrency", "POST", "{\"capacity\":1,\"contenders\":5}");
      check(race.statusCode() == 200, "Real concurrency laboratory responds");
      Map<String, Object> result = (Map<String, Object>) Json.object(race.body()).get("data");
      check(
          ((Number) result.get("successes")).intValue() == 1
              && ((Number) result.get("rejected")).intValue() == 4,
          "Exactly one of five contenders receives the last seat");
      List<Map<String, Object>> events = (List<Map<String, Object>>) result.get("events");
      check(
          events.size() == 5
              && events.stream()
                  .allMatch(
                      event -> event.containsKey("thread") && event.containsKey("durationMs")),
          "Laboratory returns actual worker events and timings");
      check(
          request(base, "/api/students", "GET", null).body().equals(studentsBefore),
          "Laboratory does not change main student records");
      check(
          request(base, "/api/demo/concurrency", "POST", "{\"capacity\":0,\"contenders\":5}")
                  .statusCode()
              == 400,
          "Laboratory bounds are validated");
      System.out.println("PASS: " + checks + " HTTP integration checks.");
    } finally {
      if (process != null) {
        process.destroy();
        if (!process.waitFor(3, java.util.concurrent.TimeUnit.SECONDS))
          process.destroyForcibly().waitFor();
      }
      try (var paths = Files.walk(dir)) {
        for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
      }
    }
  }
}
