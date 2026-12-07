package edu.campus;

import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

public final class ApiServer {
  private final StudentService service;
  private final boolean live;
  private final String supabase, key;
  private final Set<String> admins;
  private final Path frontend;
  private final String contentSecurityPolicy;
  private final HttpClient client =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

  public ApiServer(StudentService service, boolean live, Path frontend) {
    this.service = service;
    this.live = live;
    this.frontend = frontend.toAbsolutePath().normalize();
    this.supabase = env("SUPABASE_URL", "").replaceAll("/+$", "");
    this.key = env("SUPABASE_ANON_KEY", env("SUPABASE_PUBLISHABLE_KEY", ""));
    if (live && (key.startsWith("sb_secret_") || serviceRoleKey(key)))
      throw new IllegalStateException(
          "Use a publishable/anon Supabase key, never a service-role key");
    this.admins =
        new HashSet<>(
            Arrays.stream(env("ADMIN_USER_IDS", "").split(","))
                .map(String::strip)
                .filter(s -> !s.isBlank())
                .toList());
    if (live && (supabase.isBlank() || key.isBlank() || admins.isEmpty()))
      throw new IllegalStateException(
          "Live mode requires SUPABASE_URL, SUPABASE_ANON_KEY and ADMIN_USER_IDS");
    String authOrigin = "";
    if (live) {
      URI endpoint = URI.create(supabase);
      if (!Set.of("http", "https").contains(endpoint.getScheme())
          || endpoint.getHost() == null
          || endpoint.getUserInfo() != null) {
        throw new IllegalStateException("SUPABASE_URL must be a valid HTTP(S) origin");
      }
      authOrigin = " " + endpoint.getScheme() + "://" + endpoint.getRawAuthority();
    }
    this.contentSecurityPolicy =
        "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; "
            + "img-src 'self' data: blob:; font-src 'self' data:; media-src 'self' blob:; "
            + "connect-src 'self'"
            + authOrigin
            + "; object-src 'none'; base-uri 'self'; "
            + "frame-ancestors 'none'; form-action 'self'";
  }

  private static boolean serviceRoleKey(String key) {
    try {
      String[] parts = key.split("\\.");
      return parts.length == 3
          && "service_role"
              .equals(
                  Json.object(
                          new String(
                              Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8))
                      .get("role"));
    } catch (RuntimeException e) {
      return false;
    }
  }

  public static String env(String key, String fallback) {
    return System.getenv().getOrDefault(key, fallback);
  }

  public static void main(String[] args) throws Exception {
    boolean live = env("APP_MODE", "demo").equals("live");
    if (!Set.of("demo", "live").contains(env("APP_MODE", "demo")))
      throw new IllegalStateException("APP_MODE must be demo or live");
    if (!live && !env("DATABASE_URL", "").isBlank())
      throw new IllegalStateException("Set APP_MODE=live to use DATABASE_URL");
    Repository repository;
    if (live) {
      String url = env("DATABASE_URL", "");
      if (url.isBlank()) throw new IllegalStateException("Live mode requires DATABASE_URL");
      repository = new JdbcRepository(url, env("DATABASE_USER", ""), env("DATABASE_PASSWORD", ""));
    } else repository = new FileRepository(Path.of(env("DATA_FILE", "data/demo.json")));
    StudentService service = new StudentService(repository);
    if (!live) service.seedDemo();
    else service.courses();
    ApiServer app = new ApiServer(service, live, Path.of(env("FRONTEND_DIR", "frontend")));
    HttpServer server =
        HttpServer.create(new InetSocketAddress(Integer.parseInt(env("PORT", "8080"))), 0);
    server.createContext("/", app::handle);
    server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
    Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(1)));
    server.start();
    System.out.println(
        "Campus API listening on port "
            + server.getAddress().getPort()
            + " ("
            + (live
                ? "live PostgreSQL; authenticated administrators"
                : "synthetic demo; local file persistence")
            + ")");
  }

  void handle(HttpExchange x) {
    try {
      x.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
      x.getResponseHeaders().set("Referrer-Policy", "strict-origin-when-cross-origin");
      x.getResponseHeaders().set("X-Frame-Options", "DENY");
      x.getResponseHeaders().set("Content-Security-Policy", contentSecurityPolicy);
      String path = x.getRequestURI().getPath();
      if (path.startsWith("/api/")) {
        x.getResponseHeaders().set("Cache-Control", "no-store");
        api(x, path);
      } else staticFile(x, path);
    } catch (RegistrationException e) {
      send(x, e.status(), Map.of("error", e.getMessage()));
    } catch (IllegalArgumentException e) {
      send(x, 400, Map.of("error", e.getMessage() == null ? "Invalid request" : e.getMessage()));
    } catch (Exception e) {
      System.err.println("Request failed: " + e.getClass().getSimpleName());
      send(
          x,
          503,
          Map.of(
              "error",
              "The record store is unavailable. No unsaved change was reported as successful."));
    } finally {
      x.close();
    }
  }

  private void authorize(HttpExchange x) throws Exception {
    if (!live) return;
    String auth = x.getRequestHeaders().getFirst("Authorization");
    if (auth == null || !auth.startsWith("Bearer ") || auth.length() > 8192)
      throw new RegistrationException("Sign in to access student records", 401);
    HttpRequest req =
        HttpRequest.newBuilder(URI.create(supabase + "/auth/v1/user"))
            .timeout(Duration.ofSeconds(15))
            .header("apikey", key)
            .header("Authorization", auth)
            .GET()
            .build();
    HttpResponse<String> response = client.send(req, HttpResponse.BodyHandlers.ofString());
    if (response.statusCode() != 200)
      throw new RegistrationException("Your session has expired. Sign in again.", 401);
    Map<String, Object> user = Json.object(response.body());
    if (!admins.contains(Objects.toString(user.get("id"), "")))
      throw new RegistrationException("This account is not an authorized administrator", 403);
  }

  private static Map<String, Object> body(HttpExchange x)
      throws IOException, RegistrationException {
    String ct = x.getRequestHeaders().getFirst("Content-Type");
    if (ct == null || !ct.toLowerCase(Locale.ROOT).startsWith("application/json"))
      throw new RegistrationException("Content-Type must be application/json", 415);
    byte[] bytes = x.getRequestBody().readNBytes(65537);
    if (bytes.length > 65536) throw new RegistrationException("Request body is too large", 413);
    return Json.object(new String(bytes, StandardCharsets.UTF_8));
  }

  private static String required(Map<String, Object> m, String field) throws RegistrationException {
    Object v = m.get(field);
    if (!(v instanceof String s) || s.isBlank())
      throw new RegistrationException(field + " is required");
    return s;
  }

  private void api(HttpExchange x, String path) throws Exception {
    String method = x.getRequestMethod();
    if (method.equals("POST") && path.equals("/api/demo/concurrency")) {
      if (live)
        throw new RegistrationException(
            "The concurrency laboratory is available only in synthetic demo mode", 403);
      Map<String, Object> input = body(x);
      if (!input.keySet().equals(Set.of("capacity", "contenders")))
        throw new RegistrationException("Provide capacity and contenders only");
      int capacity = demoInteger(input, "capacity", 1, 10);
      int contenders = demoInteger(input, "contenders", 2, 12);
      send(x, 200, Map.of("data", concurrencyDemo(capacity, contenders)));
      return;
    }
    if (method.equals("GET") && path.equals("/api/config")) {
      send(
          x,
          200,
          Map.of(
              "data",
              Map.of(
                  "mode",
                  live ? "live" : "demo",
                  "supabaseUrl",
                  live ? supabase : "",
                  "supabasePublishableKey",
                  live ? key : "")));
      return;
    }
    if (method.equals("GET") && path.equals("/api/health")) {
      service.courses();
      send(
          x,
          200,
          Map.of(
              "data",
              Map.of(
                  "status",
                  "ok",
                  "mode",
                  live ? "live" : "demo",
                  "persistence",
                  live ? "PostgreSQL" : "local file",
                  "javaVersion",
                  System.getProperty("java.version"))));
      return;
    }
    if (method.equals("GET") && path.equals("/api/courses")) {
      send(x, 200, Map.of("data", service.courses()));
      return;
    }
    authorize(x);
    Object result = null;
    int status = 200;
    String[] parts = path.split("/");
    String id = parts.length == 4 ? parts[3] : null;
    if (path.equals("/api/students") && method.equals("GET")) result = service.students();
    else if (path.equals("/api/students") && method.equals("POST")) {
      result = service.saveStudent(body(x));
      status = 201;
    } else if (parts.length == 4 && parts[2].equals("students") && method.equals("PATCH"))
      result = service.saveStudent(id, body(x));
    else if (parts.length == 4 && parts[2].equals("students") && method.equals("DELETE")) {
      service.deleteStudent(id);
      result = Map.of("deleted", true);
    } else if (path.equals("/api/courses") && method.equals("POST")) {
      result = service.saveCourse(body(x));
      status = 201;
    } else if (parts.length == 4 && parts[2].equals("courses") && method.equals("PATCH"))
      result = service.saveCourse(id, body(x));
    else if (parts.length == 4 && parts[2].equals("courses") && method.equals("DELETE")) {
      service.deleteCourse(id);
      result = Map.of("deleted", true);
    } else if (path.equals("/api/enrollments") && method.equals("GET"))
      result = service.enrollments();
    else if (path.equals("/api/enrollments") && method.equals("POST")) {
      Map<String, Object> b = body(x);
      if (!b.keySet().equals(Set.of("studentId", "courseId")))
        throw new RegistrationException("Provide studentId and courseId only");
      result = service.enroll(required(b, "studentId"), required(b, "courseId"));
      status = 201;
    } else if (parts.length == 4 && parts[2].equals("enrollments") && method.equals("PATCH"))
      result = service.updateEnrollment(id, body(x));
    else if (parts.length == 4 && parts[2].equals("enrollments") && method.equals("DELETE")) {
      service.withdraw(id);
      result = Map.of("withdrawn", true);
    } else if (path.equals("/api/records") && method.equals("GET")) {
      String query = x.getRequestURI().getRawQuery(), studentId = null;
      if (query != null)
        for (String pair : query.split("&")) {
          String[] kv = pair.split("=", 2);
          if (URLDecoder.decode(kv[0], StandardCharsets.UTF_8).equals("studentId")
              && kv.length == 2) studentId = URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
        }
      if (studentId == null) throw new RegistrationException("Choose a student to view records");
      result = service.records(studentId);
    } else throw new RegistrationException("API route or method not found", 404);
    send(x, status, Map.of("data", result));
  }

  private void staticFile(HttpExchange x, String path) throws IOException, RegistrationException {
    if (!x.getRequestMethod().equals("GET") && !x.getRequestMethod().equals("HEAD"))
      throw new RegistrationException("Method not allowed", 405);
    Path file = frontend.resolve(path.startsWith("/") ? path.substring(1) : path).normalize();
    if (!file.startsWith(frontend)) throw new RegistrationException("Not found", 404);
    String page =
        switch (path.replaceAll("/$", "")) {
          case "" -> "reference-home.html";
          case "/courses" -> "reference-catalog.html";
          case "/about" -> "reference-about.html";
          case "/demo" -> "demo.html";
          default -> path.startsWith("/courses/") ? "reference-course.html" : "";
        };
    if (!page.isEmpty() && Files.isRegularFile(frontend.resolve(page)))
      file = frontend.resolve(page);
    if (Files.isDirectory(file)) file = file.resolve("index.html");
    if (!Files.isRegularFile(file)) {
      if (path.contains(".")) throw new RegistrationException("Not found", 404);
      file = frontend.resolve("index.html");
    }
    if (!Files.isRegularFile(file))
      throw new RegistrationException("Frontend has not been built", 404);
    String name = file.getFileName().toString();
    String extension = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    String type =
        switch (extension) {
          case "html" -> "text/html; charset=utf-8";
          case "css" -> "text/css; charset=utf-8";
          case "js" -> "text/javascript; charset=utf-8";
          case "svg" -> "image/svg+xml";
          case "png" -> "image/png";
          case "webp" -> "image/webp";
          case "jpg", "jpeg" -> "image/jpeg";
          case "avif" -> "image/avif";
          case "ico" -> "image/x-icon";
          case "mp4" -> "video/mp4";
          case "woff" -> "font/woff";
          case "woff2" -> "font/woff2";
          case "otf" -> "font/otf";
          default -> "application/octet-stream";
        };
    x.getResponseHeaders().set("Content-Type", type);
    x.getResponseHeaders().set("Cache-Control", "no-cache");
    if (name.startsWith("reference-") && extension.equals("html")) {
      String nonce = UUID.randomUUID().toString().replace("-", "");
      String policy =
          contentSecurityPolicy
              .replace("script-src 'self'", "script-src 'self' 'nonce-" + nonce + "'")
              .replace(
                  "img-src 'self' data: blob:",
                  "img-src 'self' data: blob: https://cdn.prod.website-files.com")
              .replace(
                  "font-src 'self' data:",
                  "font-src 'self' data: https://cdn.prod.website-files.com")
              .replace(
                  "media-src 'self' blob:",
                  "media-src 'self' blob: https://cdn.prod.website-files.com");
      x.getResponseHeaders().set("Content-Security-Policy", policy);
      byte[] html =
          Files.readString(file, StandardCharsets.UTF_8)
              .replace("<script", "<script nonce=\"" + nonce + "\"")
              .getBytes(StandardCharsets.UTF_8);
      if (x.getRequestMethod().equals("HEAD")) x.sendResponseHeaders(200, -1);
      else {
        x.sendResponseHeaders(200, html.length);
        x.getResponseBody().write(html);
      }
      return;
    }
    if (x.getRequestMethod().equals("HEAD")) {
      x.sendResponseHeaders(200, -1);
      return;
    }
    x.sendResponseHeaders(200, Files.size(file));
    Files.copy(file, x.getResponseBody());
  }

  private static void send(HttpExchange x, int status, Object value) {
    try {
      byte[] bytes = Json.stringify(value).getBytes(StandardCharsets.UTF_8);
      x.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
      x.sendResponseHeaders(status, bytes.length);
      x.getResponseBody().write(bytes);
    } catch (IOException ignored) {
      /* Disconnected clients must not crash other requests. */
    }
  }

  private static int demoInteger(Map<String, Object> input, String key, int min, int max)
      throws RegistrationException {
    Object value = input.get(key);
    try {
      if (!(value instanceof Number)) throw new ArithmeticException();
      int number = new java.math.BigDecimal(value.toString()).intValueExact();
      if (number < min || number > max) throw new ArithmeticException();
      return number;
    } catch (RuntimeException error) {
      throw new RegistrationException(key + " must be an integer from " + min + " to " + max);
    }
  }

  /** An actual last-seat race against an isolated copy of the same production domain service. */
  private static Map<String, Object> concurrencyDemo(int capacity, int contenders)
      throws Exception {
    Path directory = Files.createTempDirectory("course26-concurrency-");
    ExecutorService workers = Executors.newFixedThreadPool(contenders);
    try {
      StudentService isolated =
          new StudentService(new FileRepository(directory.resolve("lab.json")));
      List<String> students = new ArrayList<>();
      for (int i = 1; i <= contenders; i++) {
        students.add(
            isolated
                .saveStudent(
                    Map.of(
                        "name",
                        "Lab Student " + i,
                        "email",
                        "lab" + i + "@example.com",
                        "usn",
                        "LAB" + String.format("%03d", i),
                        "department",
                        "Concurrency Laboratory",
                        "semester",
                        1))
                .get("id")
                .toString());
      }
      String course =
          isolated
              .saveCourse(
                  Map.of(
                      "code",
                      "LABJAVA",
                      "title",
                      "Java Concurrency Laboratory",
                      "capacity",
                      capacity,
                      "credits",
                      1))
              .get("id")
              .toString();
      CountDownLatch start = new CountDownLatch(1);
      List<Future<Map<String, Object>>> futures = new ArrayList<>();
      for (int i = 0; i < contenders; i++) {
        final int index = i;
        futures.add(
            workers.submit(
                () -> {
                  start.await();
                  long began = System.nanoTime();
                  String result, message;
                  try {
                    isolated.enroll(students.get(index), course);
                    result = "success";
                    message = "Registration committed to the isolated laboratory file";
                  } catch (RegistrationException error) {
                    if (error.status() != 409) throw error;
                    result = "rejected";
                    message = error.getMessage();
                  }
                  return Map.<String, Object>of(
                      "student",
                      "Lab Student " + (index + 1),
                      "thread",
                      Thread.currentThread().getName(),
                      "result",
                      result,
                      "message",
                      message,
                      "durationMs",
                      (System.nanoTime() - began) / 1_000_000.0);
                }));
      }
      start.countDown();
      List<Map<String, Object>> events = new ArrayList<>();
      for (Future<Map<String, Object>> future : futures)
        events.add(future.get(15, TimeUnit.SECONDS));
      long successes =
          events.stream().filter(event -> event.get("result").equals("success")).count();
      if (successes != isolated.enrollments().size() || successes > capacity)
        throw new IllegalStateException("Concurrency invariant failed");
      return Map.of(
          "capacity",
          capacity,
          "contenders",
          contenders,
          "successes",
          successes,
          "rejected",
          contenders - successes,
          "events",
          events);
    } finally {
      workers.shutdownNow();
      workers.awaitTermination(5, TimeUnit.SECONDS);
      try (var paths = Files.walk(directory)) {
        for (Path path : paths.sorted(Comparator.reverseOrder()).toList())
          Files.deleteIfExists(path);
      }
    }
  }
}
