# Deployment and demonstration

Production: https://course26-ruddy.vercel.app/

The project is deployed to `harrys-projects-b97b1c91/course26` using Vercel Container Runtime. The Docker build compiles the Java sources with `javac --release 21`, then runs `edu.campus.ApiServer` on Eclipse Temurin Java 21. The production health endpoint verified Java `21.0.13.1`.

- `/` — original reference animation and adapted Course26 site.
- `/courses` — catalogue populated by the Java API.
- `/workspace` — working student/course/registration/result management.
- `/demo` — Java request explorer, class/decision diagrams, downloadable editable flowchart and configurable real synchronized seat-allocation experiment.
- `/api/health` — runtime and storage details.

This deployment currently uses **synthetic demo mode**. Its local container records are for demonstration; they may reset on redeployment, scale-down or instance replacement, and are not a durable cloud student database. The isolated concurrency experiment uses separate temporary records and cannot change workspace data. Live PostgreSQL requires the setup in `SUPABASE-SETUP.md`.

Suggested viva walkthrough: open the workspace, create a synthetic student, register for a course, update its result, then inspect that student's academic record. Open `/demo`, send a real API request, inspect the JSON, and run four simultaneous requests against a one-seat course. Show the actual successful/rejected outcomes and explain the synchronized Java method. Finally show the independent console application and `REQUIREMENTS.md` source map.

The homepage was visually checked after deployment: the original cartoon MP4, source SVG scribbles, three floating pills, condensed heading, flat cyan palette and logo without a registered mark rendered correctly. HTTP checks returned 200 for the home, catalogue, about, course detail and workspace; the public Java catalogue returned six seeded courses. This does not certify pixel equality across every viewport or all eleven original studio pages.
