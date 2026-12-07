package edu.campus;

import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

/** Tests the live HTTP authorization boundary against a controlled identity provider. */
public final class AuthTest {
  private static void check(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
  }

  private static HttpResponse<String> get(HttpClient client, String base, String path, String token)
      throws Exception {
    var b = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(5));
    if (token != null) b.header("Authorization", "Bearer " + token);
    return client.send(b.GET().build(), HttpResponse.BodyHandlers.ofString());
  }

  private static HttpResponse<String> laboratory(HttpClient client, String base, String token)
      throws Exception {
    var request =
        HttpRequest.newBuilder(URI.create(base + "/api/demo/concurrency"))
            .timeout(Duration.ofSeconds(10))
            .header("Content-Type", "application/json");
    if (token != null) request.header("Authorization", "Bearer " + token);
    return client.send(
        request
            .POST(HttpRequest.BodyPublishers.ofString("{\"capacity\":1,\"contenders\":2}"))
            .build(),
        HttpResponse.BodyHandlers.ofString());
  }

  public static void main(String[] args) throws Exception {
    if (args.length > 0 && args[0].equals("fixture")) {
      StudentService service =
          new StudentService(new FileRepository(Path.of(System.getenv("DATA_FILE"))));
      service.seedDemo();
      ApiServer app = new ApiServer(service, true, Path.of(System.getenv("FRONTEND_DIR")));
      HttpServer server =
          HttpServer.create(
              new InetSocketAddress("127.0.0.1", Integer.parseInt(System.getenv("PORT"))), 0);
      server.createContext("/", app::handle);
      server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
      server.start();
      new CountDownLatch(1).await();
      return;
    }
    Path dir = Files.createTempDirectory("campus-auth-");
    Process process = null;
    HttpServer identity = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    identity.createContext(
        "/auth/v1/user",
        x -> {
          String bearer = x.getRequestHeaders().getFirst("Authorization");
          boolean known =
              "Bearer verified-admin".equals(bearer) || "Bearer verified-outsider".equals(bearer);
          String payload =
              known
                  ? "{\"id\":\""
                      + (bearer.endsWith("admin") ? "allowed-uuid" : "other-uuid")
                      + "\"}"
                  : "{\"error\":\"invalid token\"}";
          byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
          x.getResponseHeaders().set("Content-Type", "application/json");
          x.sendResponseHeaders(known ? 200 : 401, bytes.length);
          try (var out = x.getResponseBody()) {
            out.write(bytes);
          } finally {
            x.close();
          }
        });
    identity.start();
    try {
      int port;
      try (ServerSocket socket = new ServerSocket(0)) {
        port = socket.getLocalPort();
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
              AuthTest.class.getName(),
              "fixture");
      pb.environment().put("PORT", Integer.toString(port));
      pb.environment().put("SUPABASE_URL", "http://127.0.0.1:" + identity.getAddress().getPort());
      pb.environment().put("SUPABASE_ANON_KEY", "sb_publishable_test_only");
      pb.environment().put("ADMIN_USER_IDS", " allowed-uuid ");
      pb.environment().put("DATA_FILE", dir.resolve("auth.json").toString());
      pb.environment().put("FRONTEND_DIR", dir.toString());
      pb.redirectErrorStream(true);
      pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
      process = pb.start();
      HttpClient client = HttpClient.newHttpClient();
      String base = "http://127.0.0.1:" + port;
      boolean ready = false;
      for (int i = 0; i < 100; i++) {
        try {
          if (get(client, base, "/api/health", null).statusCode() == 200) {
            ready = true;
            break;
          }
        } catch (Exception ignored) {
        }
        Thread.sleep(50);
      }
      check(ready, "Live-mode auth fixture starts");
      check(
          get(client, base, "/api/courses", null).statusCode() == 200,
          "Public catalogue remains public");
      check(get(client, base, "/api/students", null).statusCode() == 401, "Missing token rejected");
      check(
          get(client, base, "/api/students", "forged-token").statusCode() == 401,
          "Unverified token rejected");
      check(
          get(client, base, "/api/students", "verified-outsider").statusCode() == 403,
          "Verified outsider rejected");
      var allowed = get(client, base, "/api/students", "verified-admin");
      check(
          allowed.statusCode() == 200 && allowed.body().contains("DEMO001"),
          "Verified allowlisted user succeeds");
      var config = get(client, base, "/api/config", null);
      check(
          config.body().contains("sb_publishable_test_only")
              && !config.body().contains("allowed-uuid"),
          "Public config excludes admin allowlist");
      check(
          laboratory(client, base, null).statusCode() == 401,
          "Live laboratory rejects a missing administrator session");
      check(
          laboratory(client, base, "verified-outsider").statusCode() == 403,
          "Live laboratory rejects a verified nonadministrator");
      var allowedLab = laboratory(client, base, "verified-admin");
      check(
          allowedLab.statusCode() == 200, "Verified administrator may run the isolated laboratory");
      Object experiment = Json.object(allowedLab.body()).get("data");
      check(
          experiment instanceof Map<?, ?> data
              && ((Number) data.get("successes")).intValue() == 1
              && ((Number) data.get("rejected")).intValue() == 1,
          "Authorized live-mode laboratory runs the actual one-seat two-contender experiment");
      System.out.println(
          "PASS: 11 live-mode authorization checks against a mock identity provider.");
    } finally {
      identity.stop(0);
      if (process != null) {
        process.destroy();
        if (!process.waitFor(3, TimeUnit.SECONDS)) process.destroyForcibly().waitFor();
      }
      try (var paths = Files.walk(dir)) {
        for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
      }
    }
  }
}
