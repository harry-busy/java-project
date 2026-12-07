"""Regenerate the editable Excalidraw scene and matching SVG without dependencies."""
from pathlib import Path
import json
import html

OUT = Path(__file__).resolve().parent
BLUE = '#85CED1'
INK = '#18212b'
PALE = '#eaf7f8'
WHITE = '#ffffff'
elements = []
svg = []
nodes = {}
serial = 0

def base(kind, x, y, w, h, eid=None):
    global serial
    serial += 1
    return dict(id=eid or f'e{serial}', type=kind, x=x, y=y, width=w, height=h,
        angle=0, strokeColor=INK, backgroundColor='transparent', fillStyle='solid',
        strokeWidth=2, strokeStyle='solid', roughness=0, opacity=100,
        groupIds=[], frameId=None, roundness=None, seed=serial*913,
        version=1, versionNonce=serial*1229, isDeleted=False, boundElements=None,
        updated=1796596200000, link=None, locked=False)

def text(x, y, value, size=20, color=INK, width=450, group=None, container=None, align='left'):
    lines=value.split('\n')
    e=base('text',x,y,width,len(lines)*size*1.25)
    e.update(fontSize=size,fontFamily=2,text=value,originalText=value,
             textAlign=align,verticalAlign='top',containerId=container,
             autoResize=False,lineHeight=1.25,baseline=size)
    e['strokeColor']=color
    if group: e['groupIds']=[group]
    elements.append(e)
    for i,line in enumerate(lines):
        anchor='middle' if align=='center' else 'start'
        sx=x+width/2 if align=='center' else x
        svg.append(f'<text x="{sx}" y="{y+size+i*size*1.25}" text-anchor="{anchor}" font-size="{size}" fill="{color}">{html.escape(line)}</text>')
    return e

def panel(x,y,w,h,title,subtitle):
    e=base('rectangle',x,y,w,h)
    e.update(strokeColor='#c9d3e8',backgroundColor='#f7fbfb',strokeWidth=1)
    elements.append(e)
    svg.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="16" fill="#f7fbfb" stroke="#c9d3e8"/>')
    text(x+28,y+22,title,26,INK,w-50)
    text(x+28,y+60,subtitle,15,'#526176',w-50)

def node(key,x,y,w,h,label,kind='rectangle',fill=WHITE):
    e=base(kind,x,y,w,h,key)
    e.update(backgroundColor=fill,roundness={'type':3} if kind=='rectangle' else None)
    group=f'g-{key}'
    e['groupIds']=[group]
    elements.append(e)
    if kind=='diamond':
        svg.append(f'<polygon points="{x+w/2},{y} {x+w},{y+h/2} {x+w/2},{y+h} {x},{y+h/2}" fill="{fill}" stroke="{INK}" stroke-width="2"/>')
    elif kind=='ellipse':
        svg.append(f'<ellipse cx="{x+w/2}" cy="{y+h/2}" rx="{w/2}" ry="{h/2}" fill="{fill}" stroke="{INK}" stroke-width="2"/>')
    else:
        svg.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="9" fill="{fill}" stroke="{INK}" stroke-width="2"/>')
    size=17 if kind=='diamond' else 18
    lh=len(label.split('\n'))*size*1.25
    if kind=='diamond':
        t=text(x+w*.2,y+(h-lh)/2,label,size,INK,w*.6,group,e['id'],'center')
    else:
        t=text(x+18,y+(h-lh)/2,label,size,INK,w-36,group,e['id'])
    e['boundElements']=[{'id':t['id'],'type':'text'}]
    nodes[key]=(x,y,w,h,e)
    return e

def arrow(a,b,side='down',label=None,via=None):
    ax,ay,aw,ah,ae=nodes[a]
    bx,by,bw,bh,be=nodes[b]
    if side=='right': start=(ax+aw,ay+ah/2); end=(bx,by+bh/2)
    elif side=='left': start=(ax,ay+ah/2); end=(bx+bw,by+bh/2)
    elif side=='up': start=(ax+aw/2,ay); end=(bx+bw/2,by+bh)
    else: start=(ax+aw/2,ay+ah); end=(bx+bw/2,by)
    points=[start]+(via or [])+[end]
    minx,miny=start
    e=base('arrow',minx,miny,abs(end[0]-minx),abs(end[1]-miny))
    e.update(points=[[x-minx,y-miny] for x,y in points],lastCommittedPoint=None,
             startBinding={'elementId':a,'focus':0,'gap':1},
             endBinding={'elementId':b,'focus':0,'gap':1},
             startArrowhead=None,endArrowhead='arrow',elbowed=False)
    elements.append(e)
    for target in (ae,be):
        target['boundElements']=(target['boundElements'] or [])+[{'id':e['id'],'type':'arrow'}]
    coords=' '.join(f'{x},{y}' for x,y in points)
    svg.append(f'<polyline points="{coords}" fill="none" stroke="{INK}" stroke-width="2" marker-end="url(#arrow)"/>')
    if label:
        mx=(start[0]+end[0])/2+8
        my=(start[1]+end[1])/2-24
        if side=='right':
            mx=start[0]+12
            my=start[1]-32
        elif side=='down' and abs(end[0]-start[0])>10:
            my=(start[1]+end[1])/2-40
        text(mx,my,label,14,INK,120)

text(50,24,'COURSE26 / STUDENT & COURSE MANAGEMENT',38,INK,2000)
text(50,82,'Editable system map • Java console + web API + PostgreSQL • Topic 1',21,INK,2000)

panel(40,140,600,1110,'01 / USER JOURNEYS','The browser and console share the same Java rules.')
node('entry',170,248,340,65,'Open application','ellipse',PALE)
node('interface',170,360,340,100,'Choose web interface\nor Java console')
node('browse',170,510,340,85,'Browse / search courses\nInspect credits and capacity')
node('student',170,645,340,85,'Register / find student\nValidate USN and semester')
node('register',170,780,340,85,'Select a course\nSubmit enrollment request',fill=PALE)
node('records',170,915,340,85,'View student records\nCourse, status and result')
node('drop',170,1050,340,85,'Drop enrollment\nPreserve academic history')
arrow('entry','interface');arrow('interface','browse');arrow('browse','student')
arrow('student','register');arrow('register','records');arrow('records','drop')

panel(680,140,890,1850,'02 / REGISTRATION DECISIONS','Every rejection leaves the database unchanged.')
node('request',765,248,400,70,'Receive enrollment request',fill=PALE)
node('auth',765,365,400,95,'Cloud: verify bearer + role\nLocal: explicit synthetic demo')
node('valid',800,510,330,135,'Valid and\nauthorized?','diamond')
node('invalid',1240,525,245,105,'401 / 403 / 400\nExplain the problem',fill='#fff0e9')
node('lookup',765,705,400,85,'Enter synchronized service\nRead repository snapshot')
node('tx',765,850,400,105,'Resolve student and course\nusing the supplied identifiers',fill=PALE)
node('eligible',800,1020,330,135,'Both records\nfound?','diamond')
node('missing',1240,1035,245,105,'404 Not found\nNo enrollment saved',fill='#fff0e9')
node('duplicate',800,1210,330,135,'Already\nenrolled?','diamond')
node('seats',800,1400,330,135,'Seat\navailable?','diamond')
node('reject',1240,1180,245,125,'RegistrationException\nRoll back / no save\nReturn 409 conflict',fill='#fff0e9')
node('save',765,1595,400,95,'Cloud: lock revision row\nReject stale state; persist; commit',fill=PALE)
node('success',765,1750,400,95,'Return the saved record\nRefresh records and counts')
node('retry',1240,1600,245,125,'Persistence failure\nRoll back; show retry\nNever fake success',fill='#fff0e9')
arrow('request','auth');arrow('auth','valid');arrow('valid','invalid','right','No')
arrow('valid','lookup',label='Yes');arrow('lookup','tx');arrow('tx','eligible')
arrow('eligible','missing','right','No')
arrow('eligible','duplicate',label='Yes');arrow('duplicate','reject','right','Yes')
arrow('duplicate','seats',label='No');arrow('seats','reject','right','No',[(1190,1467),(1190,1242)])
arrow('seats','save',label='Yes');arrow('save','success',label='Saved')
arrow('save','retry','right','Failed')

panel(1610,140,730,1110,'03 / JAVA OBJECT MODEL','Locate these concepts in the actual source during viva.')
node('person',1790,248,370,85,'Person (abstract)\nname, email, role(), summary()',fill=PALE)
node('studentclass',1790,395,370,85,'Student extends Person\nUSN, department, semester')
node('scholar',1790,542,370,85,'ScholarshipStudent\nextends Student')
node('reportable',1675,720,270,100,'Reportable interface\nsummary() contract',fill=PALE)
node('entities',2010,720,270,100,'Course + Enrollment\nCapacity + relation')
node('service',1790,920,370,100,'StudentService\nValidation and registration\nShared by console / HTTP',fill=PALE)
node('exception',1790,1080,370,85,'RegistrationException\nExpected business failures')
arrow('person','studentclass',label='extends');arrow('studentclass','scholar',label='extends')
arrow('reportable','service',label='reports');arrow('entities','service');arrow('service','exception')

panel(40,1300,600,1150,'04 / PERSISTENCE & DEPLOYMENT','Durable cloud records live outside the container.')
node('browser',170,1400,340,75,'Web browser')
node('container',170,1535,340,100,'Planned Vercel OCI container\nJava HTTP server + static UI',fill=PALE)
node('mode',170,1695,340,120,'Repository mode?','diamond')
node('file',85,1880,235,105,'Local file demo\nSynthetic records\nExplicit mode label')
node('jdbc',365,1880,235,105,'JDBC PostgreSQL\nServer-only secrets\nPrepared statements')
node('db',300,2070,300,100,'Supabase PostgreSQL\nForeign keys + unique rule\nTransaction + revision lock',fill=PALE)
node('secrets',85,2240,470,100,'Never commit secrets or expose DB credentials.\nCloud errors never silently switch to local mode.')
arrow('browser','container');arrow('container','mode')
arrow('mode','file',label='Local');arrow('mode','jdbc',label='Cloud');arrow('jdbc','db')

panel(1610,1300,730,1150,'05 / DEMONSTRATION & NOTES','The flowchart is editable; every box and note can move.')
node('concepts',1670,1410,610,150,'Required Java evidence\nConstructors; this/static; method overloading\nTwo inheritance links; overriding; polymorphism\nPackage; interface; custom exception',fill=PALE)
node('race',1670,1630,610,140,'Concurrency demonstration\nOne seat remains; two registration threads start.\nExactly one succeeds; the other gets a conflict.\nShow final stored enrollment count.')
node('locknote',1670,1840,610,140,'Two different coordination boundaries\nsynchronized protects one shared JVM object.\nDatabase revision checks and locks coordinate\nseparate server instances.',fill=PALE)
node('evidence',1670,2050,610,140,'Presentation evidence\nConsole run; successful registration; duplicate/full\nerror; restart persistence; responsive web flow.\nUse real test results and screenshots.')
node('pending',1670,2250,610,130,'Final academic inputs\nTeam details confirmed; PPT reference is pending.\nClass examples match the edu.campus source.\nDo not present planned features as completed.')

text(720,2070,'READ THIS MAP',26,INK,800)
text(720,2120,'Start at panel 01 for the user flow.\nPanel 02 expands enrollment decisions.\nPanel 03 connects the Java classes.\nPanel 04 shows storage and deployment.\nPanel 05 prepares the demonstration.',23,INK,800)
text(720,2320,'Flat #85CED1 / off-white / black. No gradients.',19,'#526176',800)

scene={'type':'excalidraw','version':2,'source':'https://excalidraw.com',
       'elements':elements,'appState':{'viewBackgroundColor':'#ffffff','gridSize':None},'files':{}}
(OUT/'system-flow.excalidraw').write_text(json.dumps(scene,ensure_ascii=False,indent=2),encoding='utf-8')
head='''<svg xmlns="http://www.w3.org/2000/svg" width="2380" height="2490" viewBox="0 0 2380 2490" role="img" aria-labelledby="title desc"><title id="title">Student and Course Management System flowchart</title><desc id="desc">User journeys, registration decisions, Java classes, persistence, deployment and viva demonstration notes. Editable source is system-flow.excalidraw.</desc><defs><marker id="arrow" markerWidth="10" markerHeight="10" refX="9" refY="3" orient="auto" markerUnits="strokeWidth"><path d="M0,0 L0,6 L9,3 z" fill="#18212b"/></marker></defs><rect width="2380" height="2490" fill="white"/><g font-family="Arial, Helvetica, sans-serif">'''
(OUT/'system-flow.svg').write_text(head+'\n'.join(svg)+'</g></svg>',encoding='utf-8')
print(f'Created {len(elements)} editable elements, {len(nodes)} nodes, and SVG companion.')
