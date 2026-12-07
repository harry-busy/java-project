# Java backend

Java 21 is the only requirement for the local demo. No Maven or application framework is required. From the repository root, run `powershell -File scripts/run.ps1` on Windows or `sh scripts/run.sh` on macOS/Linux; open `http://localhost:8080`. For the independent console application, add `-Console` or `--console`. Run the matching `scripts/test` file for domain, persistence, concurrency and actual HTTP checks.

`APP_MODE=demo` is the default. It seeds synthetic students using `example.com` email addresses and six courses, then persists mutations to `data/demo.json`. Set `DATA_FILE` to use a different path. Keep demo mode for synthetic information. File persistence survives local restarts; a hosted container filesystem may be ephemeral. A deployment requiring durable records must use live PostgreSQL.

## Live PostgreSQL and authentication

1. Run `database/schema.sql` in the Supabase SQL editor.
2. Download the pinned PostgreSQL JDBC driver with `scripts/build.ps1 -WithPostgres` or `sh scripts/build.sh --postgres`. The Docker image includes it.
3. Set `APP_MODE=live`, `DATABASE_URL=jdbc:postgresql://HOST:PORT/postgres`, `DATABASE_USER`, `DATABASE_PASSWORD`, `SUPABASE_URL`, `SUPABASE_ANON_KEY` (or `SUPABASE_PUBLISHABLE_KEY`) and comma-separated `ADMIN_USER_IDS` containing trusted Supabase Auth user UUIDs. Supabase's session pooler can be used when the host has IPv4-only connectivity. TLS is required.
4. Supply the user's Supabase access token as `Authorization: Bearer ...`. The Java server verifies it against `/auth/v1/user` and checks the server-side administrator UUID allowlist. Never put database passwords or service-role keys in frontend configuration.

There is no fallback from failed PostgreSQL to demo files. Live mode starts with empty tables and never automatically inserts demo students. The local console is a trusted administrative process: it uses configured database credentials directly, and should only be run by the operator. Web user authentication is enforced by the HTTP layer.

The JDBC login must be a private server database role that owns the four tables or has `BYPASSRLS` (or superuser privileges), with the required table access. Supabase's server `postgres` login is one option; browser roles `anon`, `authenticated` and `service_role` are rejected as JDBC login identities. On the first real connection, the application queries PostgreSQL to verify the connected role, all required tables, RLS flags and the absence of effective direct grants to browser roles. Misconfiguration stops startup. `database/verify.sql` provides the corresponding read-only checks for the operator. These checks only report the actual remote state after credentials are configured; the local/mock test suite does not certify a Supabase project.

The HTTP server sends a Content Security Policy allowing local scripts, local media/fonts, inline SVG and the current frontend's inline style attributes. Live login requests may connect only to the configured Supabase origin. Inline JavaScript and external embeds are blocked.

## Contract

All lists and successful mutations are wrapped as `{ "data": ... }`; failures use `{ "error": "message" }`. Validation uses HTTP 400, authentication 401, permission 403, missing records/routes 404, conflicting registrations/capacity/revisions 409, bad media type 415 and storage failure 503.

Public GET endpoints: `/api/config`, `/api/health`, `/api/courses`. Config exposes only the Supabase URL and publishable key in live mode. All remaining endpoints require a verified administrator session in live mode.

- GET/POST `/api/students`; PATCH/DELETE `/api/students/{id}`.
- POST `/api/courses`; PATCH/DELETE `/api/courses/{id}`.
- GET/POST `/api/enrollments`; PATCH/DELETE `/api/enrollments/{id}`. POST accepts exactly `studentId` and `courseId`. DELETE withdraws while preserving academic history.
- GET `/api/records?studentId=...` returns `student`, `records` (each enrollment plus nested `course`) and `totalCredits` excluding withdrawn registrations.

Students accept `name,email,usn,department,semester,type` (`Student` or `ScholarshipStudent`). Courses accept `code,title,description,category,credits,capacity,instructor,schedule,color`. IDs are server generated. `enrolled` is derived, never client supplied. Enrollment edits accept `status` (`Enrolled`, `Completed`, `Withdrawn`) and `grade` (`O,A+,A,B+,B,C,P,F` or blank); completion requires a grade. Student/course deletion is rejected if any academic history references it.

## Consistency and assignment concepts

`StudentService` synchronizes each operation within a JVM and commits before returning success. File writes use an OS lock and atomic replacement where supported. PostgreSQL writes lock one revision row, compare the loaded revision, replace the normalized snapshot within a transaction, and roll back on conflict or failure. Thus two JVMs cannot silently overwrite changes or both claim the last seat: one stale writer receives HTTP 409 and must refresh. This is deliberately simple classroom-scale persistence; rewriting the complete snapshot is unsuitable for a large production institution.

The hierarchy is `Person -> Student -> ScholarshipStudent`. `Reportable` is implemented by people and courses, and the console invokes it polymorphically. Overloaded constructors and `saveStudent`/`saveCourse` methods demonstrate Unit 1. `RegistrationException` is checked and caught in console/HTTP entry points. Console cleanup and HTTP exchange closing use meaningful `finally` blocks; repository resources use try-with-resources. A real two-thread last-seat test demonstrates synchronization.

`PORT` defaults to 8080; `FRONTEND_DIR` defaults to `frontend`. The Java server serves the complete frontend and SPA fallbacks on the same origin as the API. Tests for live Supabase/JDBC require the user's actual project and credentials; local tests do not claim to validate that external service.

