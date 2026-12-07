# Course26 academic materials

- `REPORT.md`, `REPORT.html`, `REPORT.pdf`: the six-page project report, including the confirmed team, Java concept map, 93 passing local backend checks and verified browser sample output.
- `JAVA-CODE-GUIDE.md`: source-based requirement walkthrough and full Java listings from commit `6be2051`; its PDF is a separate code guide.
- `PRESENTATION-SPEECH.md`, `Presentation-Speech.pdf`: seven-page plain-English speech guide with the four speaker roles, all ten slides, handoffs, examples, live-demo checklist and console backup.
- `VIVA.md`: 30 viva questions with implementation-specific answers.
- `REQUIREMENTS.md`: assignment requirements mapped to source concepts.
- `PRESENTATION-OUTLINE.md`: slide content and interaction plan; the saved Canva copy has 10 slides, text at least 36 px and no viva slides; the corrected 93-check results and confirmed live sign-in are saved. No PPTX is claimed.
- `system-flow.excalidraw`: editable system diagram with 40 nodes and 145 elements. Open it in Excalidraw using **Open / Load from file**. Boxes, labels, arrows and notes can move.
- `system-flow.svg`, `system-flow.pdf`, `system-flow.png`: shareable vector/raster companions.
- `DIAGRAMS.md`: editable Mermaid class, registration and deployment diagrams.

## Regeneration

`python docs/generate_report.py` creates the printable HTML from the Markdown report. `python docs/render_report_pdf.py` creates the six-page PDF and requires ReportLab. `python docs/generate_diagrams.py` creates the Excalidraw scene and SVG using only the Python standard library. `python docs/render_diagram_pdf.py` creates its vector PDF companion with ReportLab. The Codex bundled Python runtime already includes ReportLab. The PDF scripts embed Arial/Consolas from Windows when available and fall back to PDF base fonts otherwise.

To regenerate the raster flowchart when Poppler is available, run `pdftoppm -singlefile -scale-to 2490 -png docs/system-flow.pdf docs/system-flow`.

## Verification and remaining work

The 93 local backend checks comprise 56 domain/persistence/JSON/JDBC/concurrency checks, 26 HTTP integration checks and 11 authorization checks against a mock identity provider. The browser flow created Demo QA Student, enrolled Rohan in Data Structures, and displayed 3 credits / Completed / A in academic records.

The public Java demo is deployed at https://course26-ruddy.vercel.app, with Java 21.0.13.1 verified. Its `/demo` laboratory ran five actual concurrent requests for one seat and returned one success and four rejections without changing main records. Production health confirms mode live, PostgreSQL persistence and Java 21.0.13.1; the catalogue returns six Supabase courses. Unauthenticated student, enrollment and laboratory requests return 401. The user confirmed administrator sign-in opens the live workspace. The [10-slide Canva presentation](https://www.canva.com/d/UPyJetYWm4X9YAU) has all text at least 36 px and no viva slides; the corrected 93-check results and confirmed live sign-in are saved. Native export was not completed; no PPTX file is claimed.
