"""Build a source-traceable Java requirement guide from an immutable Git snapshot.
Run with the bundled Python (ReportLab); no credentials or .env files are read.
"""
from pathlib import Path
import subprocess, re, html, math, hashlib
from reportlab.pdfgen import canvas
from reportlab.lib import colors
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle
from reportlab.platypus import Paragraph, Table, TableStyle
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont

REPO=Path(__file__).resolve().parents[1]
SNAPSHOT='6be20512ba44785cc94bd1fb4bdcb8c9093bd8e2'
OUTPUT=REPO.parents[1]/'outputs'/'Course26-Java-Code-Guide.pdf'
MD=REPO/'docs'/'JAVA-CODE-GUIDE.md'
MAIN='backend/src/main/java/edu/campus/'
TEST='backend/src/test/java/edu/campus/'
BASE='https://github.com/harry-busy/java-project/blob/'+SNAPSHOT+'/'
TEAM=[('Harshal Gandhi','1BM24CB026'),('Anuhya G','1BM24CB011'),('Anjali','1BM24CB008'),('Bhavya Singh','1BM24CB018')]

def git(*args):
 return subprocess.check_output(['git',*args],cwd=REPO).decode('utf8')

def source(path):
 return git('show',SNAPSHOT+':'+path).splitlines()

def block(file,start=1,end=None,test=False,label=''):
 path=(TEST if test else MAIN)+file
 lines=source(path);end=len(lines) if end is None else end
 assert 1<=start<=end<=len(lines),(path,start,end,len(lines))
 return {'path':path,'start':start,'end':end,'lines':lines[start-1:end],'label':label}

SECTIONS=[
 {'id':'unit1-classes','title':'Unit 1 - Classes and constructors','intro':[
  'Requirement: at least five classes, constructors, method overloading, and appropriate use of this and static. This snapshot has 15 handwritten main Java source files: 11 ordinary top-level class declarations, two record classes and two interfaces. Even without counting records or interfaces, the five-class threshold is satisfied.',
  'Distinct classes to point out: Person holds identity; Student adds academic fields; ScholarshipStudent specializes behavior; StudentService owns registration rules; ConsoleApp and ApiServer provide two interfaces; FileRepository and JdbcRepository save records.',
  'The full Student constructor first calls super(id, name, email), then assigns academic fields. The shorter constructor delegates to it using this(...), supplies a generated identifier and defaults. These are two constructors with different parameter lists; constructors have no return type.'
 ],'blocks':[block('Student.java',5,24,label='Two constructors, super(...), this.field and this(...)')],
 'viva':'Why use constructor delegation? It keeps common initialization in one constructor. this.usn refers to the current object field; this(...) invokes another constructor in the same class, while super(...) invokes the parent constructor.'},
 {'id':'unit1-overloading','title':'Unit 1 - Method overloading, this and static','intro':[
  'The saveStudent methods have the same name but different parameter lists. The one-argument version delegates with a null ID for creation; the two-argument version handles creation or editing. The same design appears in the saveCourse pair. This is method overloading, resolved from the method signature; it is distinct from subclass overriding.',
  'MAX_SEMESTER is static final because one class-level limit is shared by every service instance. The StudentService constructor uses this.repository to distinguish the field from the parameter. Its static main entry points are shown in the full ConsoleApp and ApiServer listings.'
 ],'blocks':[block('StudentService.java',8,23,label='Class-level constant, constructor and current-object field'),block('StudentService.java',91,102,label='Actual saveStudent overloads'),block('StudentService.java',129,141,label='Actual saveCourse overloads')],
 'viva':'Can return type alone overload a method? No. Java requires different parameter lists. Why not make the repository static? Each service instance should use its configured repository; the isolated concurrency laboratory depends on this separation.'},
 {'id':'unit2-hierarchy','title':'Unit 2 - Two inheritance links and contracts','intro':[
  'Requirement: inheritance at two levels plus an interface or abstract class. The actual chain is Person -> Student -> ScholarshipStudent. This gives two extends links, not two unrelated subclasses. Person is abstract and implements Reportable; Student extends Person; ScholarshipStudent extends Student.',
  'Reportable declares the summary() contract. Person implements a general summary and leaves role() abstract. ScholarshipStudent overrides role() and summary(); its summary calls super.summary() and appends scholarship-specific information. Course also implements Reportable, although it is not in the Person inheritance hierarchy.'
 ],'blocks':[block('Reportable.java',label='Behavior contract'),block('Person.java',label='Abstract base class'),block('Student.java',5,24,label='First extends link and role override'),block('ScholarshipStudent.java',label='Second extends link and overridden behavior')],
 'viva':'Why an abstract class and an interface? Person shares identity state and behavior; Reportable is a contract that unrelated types such as Course can implement. A subclass may extend one class and implement interfaces.'},
 {'id':'unit2-polymorphism','title':'Unit 2 - Actual runtime polymorphism in the console','intro':[
  'The console stores a Student or ScholarshipStudent object behind a Reportable reference and invokes summary(). The actual object determines the overriding implementation at runtime. Student.fromMap returns a ScholarshipStudent when persisted type is ScholarshipStudent; it otherwise returns Student.',
  'The course menu also invokes summary() through Reportable, showing that the interface can cover unrelated model types. The domain test constructs a ScholarshipStudent behind a Reportable variable and checks that its specialized summary is used.'
 ],'blocks':[block('ConsoleApp.java',41,46,label='Console call through an interface reference'),block('Student.java',57,67,label='Factory preserves the concrete student type'),block('ConsoleApp.java',62,73,label='Course summary through the same interface'),block('DomainTest.java',149,153,test=True,label='Executable evidence for overriding at runtime')],
 'viva':'What decides which summary() runs? The object type at runtime, not just the declared variable type. Overloading selects a signature at compile time; overriding supplies subclass behavior for that selected signature.'},
 {'id':'unit3-exceptions','title':'Unit 3 - Package and checked domain exception','intro':[
  'Requirement: a user-defined package, at least one user-defined exception, and meaningful exception handling. Every application source belongs to edu.campus; the directory/package relationship is visible below and in each full listing.',
  'RegistrationException extends Exception rather than RuntimeException, so it is checked. The compiler requires callers to catch it or declare it. Its overloaded constructors carry a message and an HTTP-oriented status, with 400 as the default.',
  'The service validates before committing. These actual lines reject invalid student data and duplicates using throw; the method declaration includes throws. The console catches the checked exception and shows its message so the menu can continue.'
 ],'blocks':[block('Student.java',1,7,label='User-defined package declaration'),block('RegistrationException.java',label='Checked exception and overloaded constructors'),block('StudentService.java',96,119,label='throws declaration and meaningful throw conditions'),block('ConsoleApp.java',151,155,label='Domain failure recovery in the console')],
 'viva':'What is the difference between throw and throws? throw raises one exception object; throws declares that a method may propagate an exception. This project uses checked exceptions for expected registration failures and IOException for storage failures.'},
 {'id':'unit3-cleanup','title':'Unit 3 - try, catch and meaningful finally cleanup','intro':[
  'The console handles registration/storage failures without claiming an unsaved change succeeded. The outer finally closes its Scanner and prints a session-close message even if input ends. The API boundary closes each HttpExchange in finally, including validation and storage failures.',
  'FileRepository uses try-with-resources for FileChannel/FileLock and an inner finally to delete the temporary snapshot file. It compares revisions, writes the candidate file and replaces the original atomically where the filesystem supports it. Cleanup has a concrete purpose; finally is not included as an empty demonstration.'
 ],'blocks':[block('ConsoleApp.java',151,164,label='Catch expected failures; close input in finally'),block('ApiServer.java',109,136,label='HTTP boundary translates failures and always closes the exchange'),block('FileRepository.java',32,56,label='Resource safety and temporary-file cleanup')],
 'viva':'Does finally mean the operation succeeded? No. It executes cleanup whether the try body succeeds or fails. A failed save is propagated, and the API reports storage unavailability instead of success.'},
 {'id':'unit4-synchronization','title':'Unit 4 - The synchronized registration critical section','intro':[
  'The assignment makes Unit 4 mandatory only for topics marked as requiring multithreading; Topic 1 is not one of those marked topics. It is nevertheless implemented here because the user explicitly requested every circled technical feature.',
  'enroll is synchronized on the StudentService instance. The same critical section loads the state, validates the student/course, checks existing registrations, checks capacity, creates the Enrollment and commits it. Keeping the check and commit together prevents two threads sharing this service from both taking the last seat.',
  'An instance monitor coordinates one service object inside one JVM. It does not lock different JVMs. PostgreSQL uses a separate revision-row transaction for cross-instance conflicts; the full JdbcRepository listing shows SELECT ... FOR UPDATE, revision comparison, commit and rollback.'
 ],'blocks':[block('StudentService.java',188,211,label='Actual atomic check-and-commit operation')],
 'viva':'What goes wrong if only the insertion is synchronized? Two threads could both observe a free seat before either inserts. The validation and persistence decision must be coordinated together. What about multiple servers? They also need database-level coordination.'},
 {'id':'unit4-laboratory','title':'Unit 4 - Actual HTTP concurrency laboratory','intro':[
  'POST /api/demo/concurrency accepts bounded capacity and contender counts. Demo mode uses synthetic records; live mode requires a verified allowlisted administrator (missing session 401, nonadministrator 403). The laboratory creates a temporary directory and a separate StudentService/FileRepository, creates synthetic students and one capacity-limited course, then submits genuine Java worker tasks.',
  'CountDownLatch holds the workers until start.countDown(). Every worker calls the same isolated.enroll method. The response records the real thread name, success/rejection, domain message and measured duration; these are not staged frontend results. Futures collect task results, and the invariant checks committed registrations against the count of successes.',
  'The finally block shuts down workers and deletes only the temporary laboratory directory. Main student/course records are not used. The complete setup and result aggregation are included in the ApiServer appendix listing.'
 ],'blocks':[block('ApiServer.java',176,188,label='Administrator authorization and validated request boundary'),block('ApiServer.java',376,383,label='Isolated temporary repository and worker pool'),block('ApiServer.java',416,455,label='Latch, real worker calls, measured events and invariant'),block('ApiServer.java',467,475,label='Worker shutdown and isolated file cleanup')],
 'viva':'Why use CountDownLatch? It makes the contenders start from the same gate instead of submitting an entirely sequential demonstration. Does this guarantee a particular student wins? No. Scheduling may change; the safety invariant, not winner identity, is what must remain stable.'},
 {'id':'unit4-proof','title':'Unit 4 - Test proof and verified demonstration','intro':[
  'DomainTest launches two tasks for one last seat and asserts one success, one conflict and no overselling. HttpTest calls the real laboratory endpoint with capacity 1 and five contenders, checks one success/four rejections and verifies the main student records are unchanged.',
  'Verification evidence for this snapshot: 93 local backend checks passed - 56 domain/persistence/JSON/JDBC/concurrency, 26 HTTP integration and 11 authorization checks against a mock identity provider. These are assertions and integration checks, not a claim of 93 separate test classes.',
  'Published Java demo: https://course26-ruddy.vercel.app. Its health endpoint verified Java 21.0.13.1. The published /demo ran five contenders for one seat and returned one success and four rejections. A real local Supabase preflight verified TLS, the database password, schema and RLS checks; JDBC write/read verified six courses and zero student records. Production health confirms mode live, PostgreSQL persistence and Java 21.0.13.1; the catalogue returns six Supabase courses. Unauthenticated student, enrollment and laboratory requests return 401. The user confirmed administrator sign-in opens the live workspace. Mock authorization checks are identified separately.'
 ],'blocks':[block('DomainTest.java',81,108,test=True,label='Two real threads and a last-seat invariant'),block('HttpTest.java',162,186,test=True,label='HTTP endpoint, actual result counts and isolation checks')],
 'viva':'What is proved? At most capacity registrations commit in the exercised scenarios; duplicate and storage rules also pass their checks. What is not proved? Every possible schedule, production throughput, or institution-specific workflow approvals outside this mini-project.'},
 {'id':'unit5-optional','title':'Unit 5 - Optional status and viva checklist','intro':[
  'The supplied assignment labels Unit 5 optional (not mandatory) and does not specify a compulsory Unit 5 feature for this topic. No additional requirement is invented in this guide. Course and Enrollment happen to use Java records as implementation choices; this is not presented as a made-up Unit 5 grading criterion.',
  'For the viva, open the same source snapshot used here. Point to the two Student constructors and overloaded service methods; trace Person -> Student -> ScholarshipStudent; explain Reportable and the console summary() call; show the checked RegistrationException; explain catch versus finally; and run /demo while describing synchronized, CountDownLatch and the repository boundary.',
  'Keep the limits clear: demo mode uses synthetic file-backed records; the PostgreSQL repository has passed a real local Supabase connection and six-course write/read preflight; production health now confirms live PostgreSQL; the user confirmed administrator sign-in opens the live workspace. The web interface supplements the independently runnable Java console. The six-page project report and the slide deck are separate deliverables; this code guide is the source evidence companion.'
 ],'blocks':[block('Course.java',5,20,label='Optional modern Java implementation detail: a record class')],
 'viva':'How should you prepare? Explain what each selected line does in this project rather than reciting definitions. The appendix contains complete handwritten Java source so the surrounding code can be reviewed without guessing what was omitted.'}
]

FILES=sorted(path for path in git('ls-tree','-r','--name-only',SNAPSHOT,MAIN).splitlines() if path.endswith('.java'))
FILES += [TEST+name for name in ['DomainTest.java','HttpTest.java','AuthTest.java']]
assert len(FILES)==18

# Markdown remains editable and uses unmodified Java inside fenced blocks.
md=['# Course26 - Java requirement code guide','',f'Source snapshot: `{SNAPSHOT}`. All code is read from this immutable Git commit, not reconstructed pseudocode.','',
 'Student and Course Management System - 23BS5PCJAP, B.M.S. College of Engineering, CSBS.','',
 '**Team:** '+'; '.join(name+' - '+usn for name,usn in TEAM), '',
 'Line numbers refer to original repository files. PDF soft wraps repeat the source line number with a > continuation marker; they do not create new source lines. No credentials or .env files are included.','', '## Contents','']
for section in SECTIONS:md.append(f'- [{section["title"]}](#{section["id"]})')
md+=['- [Complete handwritten Java source](#appendix)','']
for section in SECTIONS:
 md += [f'<a id="{section["id"]}"></a>',f'## {section["title"]}','',*sum(([p,''] for p in section['intro']),[])]
 for b in section['blocks']:
  md += ['### '+b['label'],'',f'Source: [{b["path"]}, lines {b["start"]}-{b["end"]}]({BASE+b["path"]}#L{b["start"]}-L{b["end"]})','', '```java','\n'.join(b['lines']),'```','']
 md+=['**Viva note:** '+section['viva'],'']
md+=['<a id="appendix"></a>','## Complete handwritten Java source','',
 'These full listings include all 15 main Java files and the three backend check programs. Vendor libraries, frontend bundles, build artifacts, credentials and environment files are excluded.','']
for path in FILES:
 lines=source(path);digest=hashlib.sha256(('\n'.join(lines)+'\n').encode()).hexdigest()
 md += ['### '+path,'',f'Snapshot `{SNAPSHOT[:7]}` - lines 1-{len(lines)} - normalized-text SHA-256 `{digest}`.','', '```java','\n'.join(lines),'```','']
MD.write_text('\n'.join(md),encoding='utf8')

# Readable embedded fonts, with a portable fallback.
FONT,BOLD,MONO='Helvetica','Helvetica-Bold','Courier'
fontdir=Path('C:/Windows/Fonts')
if (fontdir/'arial.ttf').exists():
 for name,file in [('GuideBody','arial.ttf'),('GuideBold','arialbd.ttf'),('GuideMono','consola.ttf')]:pdfmetrics.registerFont(TTFont(name,str(fontdir/file)))
 pdfmetrics.registerFontFamily('GuideBody',normal='GuideBody',bold='GuideBold',italic='GuideBody',boldItalic='GuideBold')
 FONT,BOLD,MONO='GuideBody','GuideBold','GuideMono'
W,H=A4; LEFT=36; RIGHT=W-36; WIDTH=RIGHT-LEFT; TOP=H-57; BOTTOM=43
INK=colors.HexColor('#182724');MUTED=colors.HexColor('#55716A');ACCENT=colors.HexColor('#85CED1');PALE=colors.HexColor('#EDF6F4')
ST={
 'body':ParagraphStyle('body',fontName=FONT,fontSize=10.3,leading=14.4,textColor=INK,spaceAfter=8),
 'small':ParagraphStyle('small',fontName=FONT,fontSize=9,leading=12,textColor=MUTED),
 'h1':ParagraphStyle('h1',fontName=BOLD,fontSize=23,leading=28,textColor=INK),
 'h2':ParagraphStyle('h2',fontName=BOLD,fontSize=15,leading=19,textColor=INK),
 'h3':ParagraphStyle('h3',fontName=BOLD,fontSize=11,leading=14,textColor=INK),
}

def rich(text):
 text=html.escape(text)
 text=re.sub(r'(https://[^\s]+)',lambda m:'<link href="'+m.group(1).rstrip('.,;')+'"><u>'+m.group(1).rstrip('.,;')+'</u></link>'+m.group(1)[len(m.group(1).rstrip('.,;')):],text)
 return text

class Layout:
 def __init__(self):self.pages=[[],[]];self.headers=['Source evidence / Course26','Contents'];self.page=1;self.y=TOP;self.anchors={};self.toc=[];self.maximum_x=0;self.minimum_y=H
 def newpage(self,header):self.pages.append([]);self.headers.append(header);self.page=len(self.pages)-1;self.y=TOP
 def add(self,op):self.pages[self.page].append(op)
 def ensure(self,height,header=None):
  if self.y-height<BOTTOM:self.newpage(header or self.headers[self.page])
 def para(self,text,style='body',gap=8):
  p=Paragraph(rich(text),ST[style]);_,height=p.wrap(WIDTH,10000);self.ensure(height+gap);self.add(('p',p,LEFT,self.y-height,WIDTH,height));self.y-=height+gap
 def heading(self,key,title,level=0,new=True):
  if new:self.newpage(title)
  self.ensure(48);self.anchors[key]=(self.page,self.y,title,level);self.toc.append((key,title,level));self.add(('anchor',key,self.y,title,level));self.para(title,'h1' if level==0 else 'h2',12)
 def code(self,b):
  label=b['label'] or Path(b['path']).name
  caption=f'{b["path"]}  |  L{b["start"]}-L{b["end"]}'
  rows=[];gutter=36; code_width=WIDTH-gutter-12
  for number,line in enumerate(b['lines'],b['start']):
   pending=line.expandtabs(4);first=True
   if not pending:rows.append((number,False,''));continue
   while pending:
    end=len(pending)
    if pdfmetrics.stringWidth(pending,MONO,9.5)>code_width:
     lo,hi=1,len(pending)
     while lo<hi:
      mid=(lo+hi+1)//2
      if pdfmetrics.stringWidth(pending[:mid],MONO,9.5)<=code_width:lo=mid
      else:hi=mid-1
     end=lo
     boundaries=[m.end() for m in re.finditer(r'\s|[,;)]',pending[:end])]
     if boundaries and boundaries[-1]>=end*.55:end=boundaries[-1]
    part=pending[:end];rows.append((number,not first,part));pending=pending[end:];first=False
  pointer=0;continuation=False
  while pointer<len(rows):
   self.ensure(70)
   self.para(label+(' (continued)' if continuation else ''),'h3',4)
   self.para(caption,'small',5)
   available=max(1,int((self.y-BOTTOM-10)/11.7))
   chunk=rows[pointer:pointer+available]
   height=len(chunk)*11.7+10
   self.add(('box',LEFT,self.y-height,WIDTH,height))
   url=BASE+b['path']+f'#L{chunk[0][0]}-L{chunk[-1][0]}'
   self.add(('link',url,LEFT,self.y+9,WIDTH,13))
   y=self.y-12
   for number,continued,text in chunk:
    prefix=f'{number:>3}'+(' >' if continued else '  ')
    self.add(('code',prefix,text,LEFT+5,LEFT+gutter,y))
    self.maximum_x=max(self.maximum_x,LEFT+gutter+pdfmetrics.stringWidth(text,MONO,9.5))
    self.minimum_y=min(self.minimum_y,y)
    y-=11.7
   self.y-=height+11;pointer+=len(chunk)
   if pointer<len(rows):self.newpage(self.headers[self.page]);continuation=True
  self.y-=2

layout=Layout()
for section in SECTIONS:
 layout.heading(section['id'],section['title'])
 for p in section['intro']:layout.para(p)
 for b in section['blocks']:layout.code(b)
 layout.para('Viva note: '+section['viva'])
layout.heading('appendix','Appendix - Complete Java source')
layout.para('The following listings contain every handwritten main Java source file plus DomainTest, HttpTest and AuthTest from commit '+SNAPSHOT+'. They are full file listings, including imports and package declarations. Use the PDF bookmarks or contents to jump to a file; source captions link to the corresponding GitHub lines.')
layout.para('Code is printed at 9.5 pt with 11.7 pt line spacing. A > in the number gutter marks a visual continuation of the same original source line. Code is never cropped or silently omitted. The source snapshot contains no credentials; .env and vendor code are not included.')
for index,path in enumerate(FILES):
 key='source-'+Path(path).stem
 layout.heading(key,Path(path).name,level=1)
 layout.para(path,'small',8)
 layout.code({'path':path,'start':1,'end':len(source(path)),'lines':source(path),'label':'Full source listing'})

# Cover and contents are rendered after page destinations are known.
content_page=layout.page;content_y=layout.y
layout.page=0;layout.y=TOP
layout.para('COURSE26 / JAVA SOURCE EVIDENCE','small',18)
layout.para('Java Programming','h1',5)
layout.para('Requirement Code Guide','h1',14)
layout.para('Student and Course Management System','h2',10)
layout.para('23BS5PCJAP - Java Programming | Topic 1: registrations and records')
layout.para('B.M.S. College of Engineering, Bengaluru\nDepartment of Computer Science and Business Systems'.replace('\n',' - '))
for name,usn in TEAM:layout.para(name+' - '+usn,gap=4)
layout.y-=16
layout.para('Actual repository code, not pseudocode','h2',9)
layout.para('Each circled assignment requirement is labeled, explained and connected to exact source paths and line numbers. The appendix contains all 15 main Java files and three executable backend check programs. Click the contents, bookmarks or source links to navigate.')
layout.para('Immutable source snapshot: '+SNAPSHOT,'small',10)
layout.para('Repository: https://github.com/harry-busy/java-project','small',10)
layout.para('Verified baseline: 93 local checks (56 domain/JDBC, 26 HTTP, 11 mock-provider authorization). Java 21.0.13.1 is deployed at https://course26-ruddy.vercel.app. Real local Supabase TLS/schema/RLS and JDBC write/read passed with six courses and zero students; production health now confirms live PostgreSQL; the user confirmed administrator sign-in opens the live workspace.')
layout.para('Reading note: original source line numbers appear in the code gutter. A repeated number with > means the same source line has wrapped for the page. Constructors, overloaded methods, inheritance, polymorphism, checked exceptions, finally cleanup and actual concurrent calls are all shown in context.')
layout.page=1;layout.y=TOP
layout.para('Contents','h1',8)
layout.para('Click a heading or use the PDF bookmark panel. Source filenames in the appendix link to the immutable GitHub snapshot.','small',14)
for key,title,level in layout.toc:
 dest=layout.anchors[key];height=18 if level==0 else 15
 layout.ensure(height,'Contents continued')
 layout.add(('toc',key,title,level,dest[0]+1,layout.y));layout.y-=height
layout.page=content_page;layout.y=content_y
assert layout.maximum_x<=RIGHT-5,(layout.maximum_x,RIGHT)
assert layout.minimum_y>=BOTTOM

OUTPUT.parent.mkdir(parents=True,exist_ok=True)
pdf=canvas.Canvas(str(OUTPUT),pagesize=A4,pageCompression=1)
pdf.setTitle('Course26 - Java Requirements and Actual Source Code')
pdf.setAuthor('; '.join(name for name,_ in TEAM))
pdf.setSubject('Units 1-4 requirement evidence, optional Unit 5 status, viva notes and complete Java listings')
for page_index,ops in enumerate(layout.pages):
 pdf.setFillColor(INK);pdf.setFont(BOLD,8)
 header=layout.headers[page_index]
 if len(header)>66:header=header[:63]+'...'
 pdf.drawString(LEFT,H-28,header)
 pdf.setFont(FONT,8);pdf.drawRightString(RIGHT,H-28,SNAPSHOT[:7])
 pdf.setStrokeColor(ACCENT);pdf.setLineWidth(1.4);pdf.line(LEFT,H-37,RIGHT,H-37)
 for op in ops:
  if op[0]=='p':_,p,x,y,w,h=op;p.drawOn(pdf,x,y)
  elif op[0]=='box':_,x,y,w,h=op;pdf.setFillColor(PALE);pdf.roundRect(x,y,w,h,3,stroke=0,fill=1)
  elif op[0]=='code':
   _,prefix,text,nx,tx,y=op;pdf.setFillColor(MUTED);pdf.setFont(MONO,8);pdf.drawString(nx,y,prefix);pdf.setFillColor(INK);pdf.setFont(MONO,9.5);pdf.drawString(tx,y,text)
  elif op[0]=='link':_,url,x,y,w,h=op;pdf.linkURL(url,(x,y,x+w,y+h),relative=0,thickness=0)
  elif op[0]=='anchor':
   _,key,y,title,level=op;pdf.bookmarkHorizontalAbsolute(key,y);pdf.addOutlineEntry(title,key,level=level,closed=False)
  elif op[0]=='toc':
   _,key,title,level,number,y=op;pdf.setFont(BOLD if level==0 else FONT,9.8 if level==0 else 9.4);pdf.setFillColor(INK);x=LEFT+(12 if level else 0);pdf.drawString(x,y,title);pdf.drawRightString(RIGHT,y,str(number));pdf.linkRect('',key,(x,y-3,RIGHT,y+11),relative=0,thickness=0)
 pdf.setFont(FONT,8);pdf.setFillColor(MUTED);pdf.drawString(LEFT,23,'Course26 | Actual Java code | '+SNAPSHOT[:7]);pdf.drawRightString(RIGHT,23,f'{page_index+1} / {len(layout.pages)}')
 pdf.showPage()
pdf.save()
print(f'Generated {OUTPUT} with {len(layout.pages)} pages; {len(FILES)} complete source listings.')
print(f'Code font 9.5pt; max right edge {layout.maximum_x:.1f}/{RIGHT:.1f}; minimum code baseline {layout.minimum_y:.1f}.')
print(f'Editable Markdown: {MD}')
