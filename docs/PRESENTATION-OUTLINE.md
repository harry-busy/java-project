# Presentation content and interaction plan

The user's PPT reference has not been supplied. This is a content-ready outline, not a claim that the final PPT/Canva deck exists. Team: Harshal Gandhi — 1BM24CB026; Anuhya G — 1BM24CB011; Anjali — 1BM24CB008; Bhavya Singh — 1BM24CB018. Guide name remains to be confirmed. The backend passed 66 local checks: 38 domain/persistence/JSON/concurrency, 21 HTTP and 7 mock-provider authorization.

## Suggested slides

| Slide | Content | Suggested interaction |
| --- | --- | --- |
| 1. Project title | Student and Course Management System; Java Programming mini-project; team details | Click **Start** to open an agenda |
| 2. Problem and objectives | Student/course records, registration conflicts, single coherent workflow | Click three workflow links to jump to relevant slides |
| 3. Scope | Student records, courses, registrations, records view, console and web interfaces | Expand optional detail in speaker notes or linked appendix |
| 4. User journey | Browse course, register student, enroll, view record, drop | Click each step to its demonstration screenshot |
| 5. Architecture | Browser/CLI -> Java service -> repository -> local file/Supabase | Link Java/API/database blocks to technical appendix |
| 6. Class diagram | Person -> Student -> ScholarshipStudent, Reportable, Course, Enrollment, service | Show inheritance first, then associations |
| 7. Java concept mapping | Constructors, this/static, overload/override, polymorphism, packages | Click concept names to code excerpts |
| 8. Registration algorithm | Validation, eligibility, duplicate/capacity checks, atomic save | Progressive reveal follows one actual request |
| 9. Exceptions | Expected duplicate/full failures, meaningful messages, recovery | Click **See failure case** to screenshot |
| 10. Concurrency | Two threads compete for one seat; JVM lock versus database lock | Reveal contenders, lock, one success, one conflict |
| 11. Database | Students, courses, enrollments; keys and constraints | Click relationship to explain many-to-many enrollment |
| 12. Live demonstration | Console menu and web workflow using synthetic records | Links to local/live application only when verified |
| 13. Verification and limitations | Actual passed checks, pending cloud settings, limits of scope | **Details** link to evidence appendix |
| 14. Conclusion | What works, Java concepts demonstrated, practical next steps | Return-to-agenda and questions links |
| 15–18. Appendix | Selected code, API examples, concurrency result, viva prompts | Bidirectional back links |

## Visual direction

Use the approved flat #85CED1, off-white and near-black, with black foreground text; avoid gradients. Keep diagrams readable on a projector. The website can use oversized editorial type, while technical slide content should use a calmer scale and enough space for code. Do not force the entire large system flowchart onto one slide: show an overview with linked detail slides.

## Clickable behavior and dropdowns

PowerPoint hyperlinks and action buttons can implement a clickable agenda, return links and detail jumps. A true HTML dropdown is not a portable PowerPoint control. If the reference needs dropdown-like disclosure, implement it as linked detail slides or a deliberate trigger animation and test in the exact presentation application. A browser-based presentation can use real HTML disclosure controls, but that is a separate output format and should be chosen after seeing the reference.

## Suggested speaker transitions

After the problem slide: "The central operation is a registration. We designed the model around a student, a course and the enrollment that connects them."

After the class diagram: "Both interfaces call the same Java service, so the rules do not depend on whether a user works from the console or browser."

Before concurrency: "A capacity check is only reliable if another request cannot take the same final seat before the first request saves."

Before limitations: "These are the results we verified in this build. The remaining items are improvements or configuration steps, so we have kept them separate from completed features."

## Inputs still needed for final deck

- The presentation reference and desired final format.
- Any required college template/logo or guide name.
- Screenshots for the verified local browser flow: Demo QA Student creation; Rohan in Data Structures; 3 credits / Completed / A. Backend test outcomes are recorded in REPORT.md.
- A public deployment URL only after deployment is resumed and verified; Vercel deployment is intentionally deferred.

Use `VIVA.md` to rehearse the questions that may follow these slides. Do not present the draft as a finished reference-matched PPT.

## Current evidence and remaining setup

Use the 66 passing local backend checks and the verified browser flow as the current demonstration evidence. The Supabase project URL/public key are provided, while JDBC credentials, schema application and the administrator Auth UUID remain pending. No real Supabase test or live deployment is claimed. The user has deferred Vercel deployment and has not yet supplied the PPT reference.
