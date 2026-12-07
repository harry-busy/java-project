# Deployment and demonstration

Production: https://course26-ruddy.vercel.app/

The project is deployed to `harrys-projects-b97b1c91/course26` using Vercel Container Runtime. The Docker build compiles the Java sources with `javac --release 21`, then runs `edu.campus.ApiServer` on Eclipse Temurin Java 21. The production health endpoint verified Java `21.0.13.1`.

- `/` — original reference animation and adapted Course26 site.
- `/courses` — catalogue populated by the Java API.
- `/workspace` — working student/course/registration/result management.
- `/demo` — Java request explorer, class/decision diagrams, downloadable editable flowchart and configurable real synchronized seat-allocation experiment.
- `/api/health` — runtime and storage details.

**Database verification:** Production health confirms mode live, PostgreSQL persistence and Java 21.0.13.1; the catalogue returns six Supabase courses. Unauthenticated student, enrollment and laboratory requests return 401. The user confirmed administrator sign-in opens the live workspace. The verified session-pooler connection uses `DATABASE_SSL_ROOT_CERT=database/supabase-ca.crt` with `sslmode=verify-full`; no global Java/OS trust store is modified. Credentials remain separate protected server variables. The isolated concurrency experiment uses separate temporary records and cannot change workspace data; live mode requires a verified allowlisted administrator. Container-local file records are not durable cloud storage.

Suggested viva walkthrough: open the workspace, create a synthetic student, register for a course, update its result, then inspect that student's academic record. Open `/demo`, send a real API request, inspect the JSON, and run four simultaneous requests against a one-seat course. Show the actual successful/rejected outcomes and explain the synchronized Java method. Finally show the independent console application and `REQUIREMENTS.md` source map.

The homepage was visually checked after deployment: the original cartoon MP4, source SVG scribbles, three floating pills, condensed heading, flat cyan palette and logo without a registered mark rendered correctly. HTTP checks returned 200 for the home, catalogue, about, course detail and workspace; the public Java catalogue returned six seeded courses. This does not certify pixel equality across every viewport or all eleven original studio pages. The current production catalogue is backed by the verified Supabase PostgreSQL database; no student records were seeded.

## Verification and presentation

The final backend passes **93 checks**: **56** domain/persistence/JSON/JDBC/concurrency, **26** HTTP integration and **11** mock-provider authorization. The local Supabase preflight and six-course write/read, followed by production live-mode health and catalogue checks, are separate real-service verification. Mock authorization checks are not presented as real-provider browser sign-in.

The [10-slide Canva presentation](https://www.canva.com/d/UPyJetYWm4X9YAU) has all text at least 36 px and no viva slides; the corrected 93-check results and confirmed live sign-in are saved. Native export was not completed; no PPTX file is claimed.
