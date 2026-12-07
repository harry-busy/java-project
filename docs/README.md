# Course26 academic materials

- `REPORT.md`, `REPORT.html`, `REPORT.pdf`: the six-page project report, including the confirmed team, Java concept map, 66 passing local backend checks and verified browser sample output.
- `VIVA.md`: 30 viva questions with implementation-specific answers.
- `REQUIREMENTS.md`: assignment requirements mapped to source concepts.
- `PRESENTATION-OUTLINE.md`: slide content and interaction plan; the final PPT awaits the user's reference.
- `system-flow.excalidraw`: editable system diagram with 40 nodes and 145 elements. Open it in Excalidraw using **Open / Load from file**. Boxes, labels, arrows and notes can move.
- `system-flow.svg`, `system-flow.pdf`, `system-flow.png`: shareable vector/raster companions.
- `DIAGRAMS.md`: editable Mermaid class, registration and deployment diagrams.

## Regeneration

`python docs/generate_report.py` creates the printable HTML from the Markdown report. `python docs/render_report_pdf.py` creates the six-page PDF and requires ReportLab. `python docs/generate_diagrams.py` creates the Excalidraw scene and SVG using only the Python standard library. `python docs/render_diagram_pdf.py` creates its vector PDF companion with ReportLab. The Codex bundled Python runtime already includes ReportLab. The PDF scripts embed Arial/Consolas from Windows when available and fall back to PDF base fonts otherwise.

To regenerate the raster flowchart when Poppler is available, run `pdftoppm -singlefile -scale-to 2490 -png docs/system-flow.pdf docs/system-flow`.

## Verification and remaining work

The 66 local backend checks comprise 38 domain/persistence/JSON/concurrency checks, 21 HTTP integration checks and 7 authorization checks against a mock identity provider. The browser flow created Demo QA Student, enrolled Rohan in Data Structures, and displayed 3 credits / Completed / A in academic records.

The Supabase URL/public key are provided, but JDBC credentials, applied schema and the administrator Auth UUID remain pending. No real Supabase connection or real-provider authentication is claimed. The user has intentionally deferred Vercel deployment. The final PPT awaits its reference.
