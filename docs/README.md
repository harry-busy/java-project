# Course26 academic materials

- `REPORT.md`, `REPORT.html`, `REPORT.pdf`: the six-page project report, including the confirmed team, Java concept map, 72 passing local backend checks and verified browser sample output.
- `VIVA.md`: 30 viva questions with implementation-specific answers.
- `REQUIREMENTS.md`: assignment requirements mapped to source concepts.
- `PRESENTATION-OUTLINE.md`: slide content and interaction plan; the 14-slide Canva deck based on the supplied reference has been saved and is being revised for larger fonts and expanded content.
- `system-flow.excalidraw`: editable system diagram with 40 nodes and 145 elements. Open it in Excalidraw using **Open / Load from file**. Boxes, labels, arrows and notes can move.
- `system-flow.svg`, `system-flow.pdf`, `system-flow.png`: shareable vector/raster companions.
- `DIAGRAMS.md`: editable Mermaid class, registration and deployment diagrams.

## Regeneration

`python docs/generate_report.py` creates the printable HTML from the Markdown report. `python docs/render_report_pdf.py` creates the six-page PDF and requires ReportLab. `python docs/generate_diagrams.py` creates the Excalidraw scene and SVG using only the Python standard library. `python docs/render_diagram_pdf.py` creates its vector PDF companion with ReportLab. The Codex bundled Python runtime already includes ReportLab. The PDF scripts embed Arial/Consolas from Windows when available and fall back to PDF base fonts otherwise.

To regenerate the raster flowchart when Poppler is available, run `pdftoppm -singlefile -scale-to 2490 -png docs/system-flow.pdf docs/system-flow`.

## Verification and remaining work

The 72 local backend checks comprise 38 domain/persistence/JSON/concurrency checks, 26 HTTP integration checks and 8 authorization checks against a mock identity provider. The browser flow created Demo QA Student, enrolled Rohan in Data Structures, and displayed 3 credits / Completed / A in academic records.

The public Java demo is deployed at https://course26-ruddy.vercel.app, with Java 21.0.13.1 verified. Its `/demo` laboratory ran five actual concurrent requests for one seat and returned one success and four rejections without changing main records. Supabase setup SQL has been supplied; schema, JDBC connection and administrator verification remain pending. No real Supabase connection or real-provider authentication is claimed. The 14-slide Canva deck based on the supplied reference has been saved and is being revised for larger fonts and expanded content.
