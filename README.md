# Course26

A working student and course management system for **23BS5PCJAP — Java Programming**, B.M.S. College of Engineering. The Java console and HTTP application share the same models, registration rules and repository. The browser follows the typography, animated illustration, pill navigation and curved marquee of the supplied Two26 reference, adapted to the confirmed flat `#85CED1` palette and academic content.

**Live Java application:** [course26-ruddy.vercel.app](https://course26-ruddy.vercel.app). The deployed health endpoint verifies Java **21.0.13.1**. Try the [Java concurrency laboratory](https://course26-ruddy.vercel.app/demo): five contenders for one seat produced one success and four rejections. Production health confirms mode live, PostgreSQL persistence and Java 21.0.13.1; the catalogue returns six Supabase courses. Unauthenticated student, enrollment and laboratory requests return 401. The user confirmed administrator sign-in opens the live workspace.

## Run locally

Install Java 21 or newer and set `JAVA_HOME` if Java is not on your PATH. No Node.js, Maven or frontend build step is needed.

```powershell
# Windows — run from the repository root
.\scripts\run.ps1
# Independent console application
.\scripts\run.ps1 -Console
# Domain, persistence, concurrency, HTTP and authorization checks
.\scripts\test.ps1
```

```sh
# macOS / Linux
sh scripts/run.sh
sh scripts/run.sh --console
sh scripts/test.sh
```

Open http://localhost:8080. If that port is occupied, set `$env:PORT='8096'` in PowerShell or `PORT=8096 sh scripts/run.sh` on macOS/Linux. The server must serve the frontend; opening `index.html` directly does not provide the Java API.

Demo mode seeds fictional students and six courses. Changes are saved in `data/demo.json`, which is ignored by Git. Use only synthetic records in this mode. Container filesystems can be ephemeral; durable live records require PostgreSQL.

## What works

- Student creation, editing, search and protected deletion with unique USNs/emails.
- Course creation, editing, filtering, search, detail pages and capacity controls.
- Registration with duplicate/capacity checks and synchronized seat allocation.
- Withdrawal preserving history; result updates with completion/grade validation.
- Per-student academic records, credit totals and CSV exports.
- Keyboard-accessible dialogs, mobile navigation and reduced-motion handling.
- Shared console workflow and file persistence; JDBC PostgreSQL repository for Supabase.
- Supabase-verified live administrator access with a server-side UUID allowlist.

The backend passes **93 checks**: 56 domain/persistence/JSON/JDBC/concurrency, 26 HTTP integration and 11 authorization checks against a mock identity provider. Real Supabase TLS/schema/RLS and six-course JDBC write/read were verified separately. Production health now confirms live PostgreSQL; the user confirmed administrator sign-in opens the live workspace.

## Routes and API

| Route | Purpose |
| --- | --- |
| `/` | Animated project landing page |
| `/courses` | Searchable/filterable course catalogue |
| `/courses/{id}` | Course details and registration entry |
| `/about` | Project explanation and confirmed team |
| `/workspace` | Student/course administration |
| `/demo` | Actual Java concurrency experiment with isolated synthetic records |
| `/workspace?tab=enrollments` | Registration history and results |
| `/workspace?tab=records` | Individual academic records |

API details and storage consistency are documented in [backend/README.md](backend/README.md). Responses use `{data: ...}` or `{error: "..."}`. The public catalogue is readable without signing in. Live student records require an authenticated, allowlisted administrator. This version has no student self-service role.

## Connect Supabase and deploy to Vercel

The current [Vercel Container Runtime](https://vercel.com/docs/functions/runtimes/container) supports the root Dockerfile. It builds Java 21, includes the pinned JDBC driver and serves the frontend/API on one origin. This runtime is currently Beta; confirm availability in the target account.

1. Run `database/schema.sql` in the intended Supabase SQL editor, then `database/verify.sql`. The schema is for a new project: inspect existing tables before applying it. The database tables have RLS enabled and no browser-access grants. Only the trusted Java backend connects through JDBC.
2. Create an administrator using Supabase Auth and copy its user UUID into `ADMIN_USER_IDS`. Do not use editable user metadata as authorization.
3. Set the **live** environment values shown in `.env.example` through Vercel's environment editor. Use the Supabase session-pooler connection when IPv4 is needed. Keep TLS certificate verification enabled. Database credentials belong only on the server. The publishable key is intentionally public; never use a service-role key in its place.
4. Import this GitHub repository into the intended Vercel project. Choose the **Container** framework preset; the root `Dockerfile` is its entry. Set `PORT=8080` to match the Java server. Deploy and verify `/api/health`, public courses, administrator sign-in, persistence after redeployment and denied unauthenticated access.

The Vercel Java container deployment is complete and verified at the published URL above. Production health confirms mode live, PostgreSQL persistence and Java 21.0.13.1; the catalogue returns six Supabase courses. Unauthenticated student, enrollment and laboratory requests return 401. The user confirmed administrator sign-in opens the live workspace. There is no silent fallback to demo data if a live database fails. The earlier public file-backed demo contains only fictional data. Real local Supabase currently contains six courses and no student records.

## Academic materials

`docs/` contains the six-page report (PDF, HTML and Markdown), 30-question viva guide, syllabus-to-code map, Mermaid diagrams, a presentation outline and an editable Excalidraw flowchart. Open `docs/system-flow.excalidraw` in Excalidraw to move nodes, edit notes and reconnect arrows. The [10-slide Canva presentation](https://www.canva.com/d/UPyJetYWm4X9YAU) has all text at least 36 px and no viva slides; the corrected 93-check results and confirmed live sign-in are saved. Native export was not completed; no PPTX file is claimed. The repository also contains its slide-content notes.

## Source guide

| Path | Contents |
| --- | --- |
| `backend/src/main/java/edu/campus/` | Domain, service, console, HTTP and repositories |
| `backend/src/test/java/edu/campus/` | Executable dependency-free checks |
| `frontend/` | HTML, CSS, browser JavaScript, SVG course art and motion |
| `database/` | PostgreSQL schema and deployment verification queries |
| `scripts/` | Cross-platform build, run and test commands |
| `.github/workflows/ci.yml` | Java compilation and automated checks |

## Team

| Name | USN |
| --- | --- |
| Harshal Gandhi | 1BM24CB026 |
| Anuhya G | 1BM24CB011 |
| Anjali | 1BM24CB008 |
| Bhavya Singh | 1BM24CB018 |

## Design assets and limits

The user supplied the reference and stated authorization to reproduce it. The original reference hero animation and supplied-site font files are retained in `frontend/assets/`; course illustrations and academic content are original. See `docs/ASSETS.md` for provenance. The hero retains the reference's illustrated boards; it is not a newly commissioned Course26 animation. This is an adapted management application, and exact pixel parity across the reference's eleven studio pages has not been established.

The PostgreSQL repository serializes revision-based snapshot updates for classroom-scale use. It is deliberately understandable for viva; it is not an optimized institution-wide SIS. The Vercel Java demo is deployed. Production health confirms mode live, PostgreSQL persistence and Java 21.0.13.1; the catalogue returns six Supabase courses. Unauthenticated student, enrollment and laboratory requests return 401. The user confirmed administrator sign-in opens the live workspace. The [10-slide Canva presentation](https://www.canva.com/d/UPyJetYWm4X9YAU) has all text at least 36 px and no viva slides; the corrected 93-check results and confirmed live sign-in are saved. Native export was not completed; no PPTX file is claimed.
