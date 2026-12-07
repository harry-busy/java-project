"""Reproduce the authorized source homepage with academic content and local assets.

Run from the repository root. The source audit snapshots live beside this checkout
at ../research/reference.{html,css}; rendered output is self-contained at runtime.
"""
from pathlib import Path
from bs4 import BeautifulSoup
from concurrent.futures import ThreadPoolExecutor, as_completed
from urllib.request import Request, urlopen
from urllib.parse import urlsplit, unquote
import json
import re

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT.parent / 'research'
OUT = ROOT / 'frontend'
ASSETS = OUT / 'reference-assets'
RUNTIME = OUT / 'reference-runtime'
ASSETS.mkdir(exist_ok=True)
RUNTIME.mkdir(exist_ok=True)
soup = BeautifulSoup((SOURCE / 'reference.html').read_text(encoding='utf-8'), 'html.parser')
css = (SOURCE / 'reference.css').read_text(encoding='utf-8')

def put(selector, value, parent=soup):
    element = parent.select_one(selector)
    if element:
        element.clear()
        element.append(value)

def markup(selector, value):
    element = soup.select_one(selector)
    if element:
        element.clear()
        for child in list(BeautifulSoup(value, 'html.parser').contents):
            element.append(child)

for item in soup.select('#awwwards, .contact-page'):
    item.decompose()
soup.title.string = 'Course26 | Student and Course Management'
for meta in soup.select('meta[name="description"],meta[property="og:description"],meta[name="twitter:description"]'):
    meta['content'] = 'A Java student and course management system for registrations and academic records.'
for meta in soup.select('meta[property="og:title"],meta[name="twitter:title"]'):
    meta['content'] = 'Course26 | Student and Course Management'
for meta in soup.select('meta[property="og:image"]'):
    meta.decompose()
for link in soup.select('link[rel="icon"],link[rel="apple-touch-icon"]'):
    link['href'] = '/assets/favicon.svg'
    link['type'] = 'image/svg+xml'
for a in soup.select('a[href]'):
    href = a['href']
    if href == '/work': a['href'] = '/courses'
    if href == '#' and ('cta-btn' in a.get('class', [])): a['href'] = '/workspace'
    if href == '/' and 'navbar-logo' in a.get('class', []): a['aria-label'] = 'Course26 home'
for e in soup.select('.navlink-text'):
    if e.get_text(strip=True) == 'Work': e.string = 'Courses'
for e in soup.select('.cta-text'):
    e.string = 'Open workspace'
for e in soup.select('.navbar-timing'):
    e.clear(); e.append(BeautifulSoup('Students &amp; courses<br/>Registrations &amp; records', 'html.parser'))

# Keep the original animation geometry and the exact looping cartoon video.
put('.section-hero h1', 'LEARNING SUSPICIOUSLY WELL')
for el, text in zip(soup.select('.section-hero .hero-pill-text'), ['Student workspace', 'Courses & records', 'Made for your semester']):
    el.string = text
for span in soup.select('.hero-marquee textPath tspan'):
    span.string = 'STUDENTS, COURSES & RECORDS  ·  ROOM TO GROW  ·  '
put('.section-about .about-text', 'A BIT ABOUT COURSE26')
put('.about-para', 'Learning needs focus. That is why we bring students, courses and academic records together. Register for your next course, keep your details organised and spend more time on what comes next.')
for el, text in zip(soup.select('.about-pill .hero-pill-text'), ['Built around your semester', 'Powered by Java', 'Everything in its place']):
    el.string = text
put('.section-projects .section-about-text', 'FEATURED COURSES')
put('.section-projects h2', 'SELECTED COURSES')
titles = ['Java Programming', 'Data Structures', 'Database Management', 'Web Development', 'Business Analytics', 'Computer Networks']
codes = ['23BS5PCJAP', 'CS302', 'CS303', 'CS304', 'BS305', 'CS306']
for i, card in enumerate(soup.select('.project-card')):
    card['href'] = f'/courses/course-{i+1}'
    card['data-course-id'] = f'course-{i+1}'
    put('.project-name-text', titles[i], card)
    put('.project-detail-text', 'Business Systems' if i == 4 else 'Computer Science', card)
    logo = card.select_one('.project-logo-img')
    if logo:
        logo['src'] = f'/reference-assets/course-badge-{i+1}.svg'
        logo.attrs.pop('srcset', None)
        logo['alt'] = codes[i]
    for image in card.select('img.project-img,img.project-img-hover'):
        image['src'] = f'/reference-assets/course-{i+1}.svg'
        image.attrs.pop('srcset',None)
        image['alt'] = f'Original academic illustration for {titles[i]}'

# Keep the source marquee geometry, using original academic scenes in place of
# every studio portfolio photograph, product mockup and showcase video.
for i,slide in enumerate(soup.select('.showcase-slide')):
    slide.clear()
    image=soup.new_tag('img',src=f'/reference-assets/course-{i%6+1}.svg')
    image['class']='showcase-slide-img'
    image['alt']=f'Original academic illustration for {titles[i%6]}'
    slide.append(image)
for wrapper in soup.select('.hero-video-bg'):
    wrapper.attrs.pop('data-poster-url',None)
    wrapper['data-video-urls']='/assets/hero.mp4'
    for video in wrapper.select('video'):video.attrs.pop('style',None)
    for source in wrapper.select('source'):
        if 'mp4' in source.get('src',''):source['src']='/assets/hero.mp4'
        else:source.decompose()
put('.projects-end-para', 'THERE IS MORE TO EXPLORE. FIND YOUR NEXT COURSE.')
for el in soup.select('.project-btn .project-btn-text,.project-btn .project-button-text'):
    el.string = 'See all courses'
for el in soup.select('.projects-end .hero-pill-text'):
    el.string = 'A little more organised'

put('.section-services .section-about-text', 'WHAT THE WORKSPACE DOES')
services = [
    ('Student','Profiles','Keep student names, USNs, email addresses and departments in one searchable place.'),
    ('Course','Catalogue','Explore course descriptions, credits, instructors and available seats.'),
    ('Course','Registration','Register a student, prevent duplicate registrations and check course capacity.'),
    ('Academic','Records','Bring registered courses, credits, results and registration history together.'),
    ('Result','Management','Record a result or withdraw a registration while preserving its history.'),
    ('Java','Console','Use the same Java business rules through the console and the browser.'),
    ('Reliable','Storage','Save demonstration records locally or connect the Java server to PostgreSQL.')
]
for block, (left,right,description) in zip(soup.select('.service-block'), services):
    texts = block.select('.service-text')
    if texts: texts[0].string = left
    if len(texts)>1: texts[-1].string = right
    elif texts: texts[0].string = f'{left} {right}'
    put('.service-block-para', description, block)

# Preserve the source stacked-card component, but make every card a factual
# walkthrough rather than attributing invented endorsements to real people.
put('.section-testimonials .section-about-text', 'HOW IT WORKS')
put('.section-testimonials h2', 'A LITTLE WALKTHROUGH')
steps = [
    ('Start with a student profile','01 · Student profiles','Registration begins here','Open the workspace and add a student name, USN, contact details, department and semester. The Java service checks the submitted details before saving a profile.'),
    ('Find the course that comes next','02 · Course catalogue','Browse and compare','Browse the public catalogue, search by course name or code and open a course to see its description, credits and remaining seats.'),
    ('Register with the important checks in place','03 · Registration','Capacity and duplicates','Choose a student and an available course. The Java service rejects an active duplicate registration and prevents a full course from accepting another student.'),
    ('Keep academic records together','04 · Academic records','Credits and results','Open a student record to see registrations, credits, status and results together. A withdrawal releases the seat and preserves registration history.'),
    ('Demonstrate the same system in Java','05 · Java core','Browser and console','The console and HTTP API call the same Java service. Constructors, inheritance, interfaces, custom exceptions and synchronized operations have practical roles in the application.')
]
for i,(card,step) in enumerate(zip(soup.select('.testimonial-card'),steps)):
    for selector,text in zip(['.testimonial-heading','.testimonial-pfp-name','.testimonial-pfp-designation','.testimonial-card-para'],step):
        put(selector,text,card)
    image=card.select_one('img')
    if image:
        image['src']=f'/reference-assets/step-{i+1}.svg';image['alt']='';image.attrs.pop('srcset',None)

faq = [
    ('Where do I start?','Open the workspace, create a student profile and choose an available course. You can browse the course catalogue before opening the workspace.'),
    ('Can a student register twice for the same course?','The Java service rejects an active duplicate registration. Withdrawing a registration preserves its history and releases the seat.'),
    ('What happens when a course is full?','Registration checks course capacity before confirming a place. Synchronized Java operations protect local requests; database transactions protect connected updates.'),
    ('Can I search for a student or course?','Yes. The workspace provides student search, and the public catalogue supports searching and filtering courses.'),
    ('Where can I see credits and results?','Choose a student in the academic records view. Their registered courses, credits, statuses and recorded results appear together.'),
    ('Is the backend actually written in Java?','Yes. Java handles models, validation, registration rules, persistence, the console application and the HTTP API.'),
    ('Can I demonstrate the project offline?','Local demo mode uses synthetic sample records and file persistence. Public page assets are included locally; live authentication and PostgreSQL require their configured services.'),
    ('What does Supabase provide?','When configured, Supabase provides authentication and PostgreSQL storage. The Java backend remains responsible for the application rules and protected record access.'),
    ('Who can change student records?','In connected mode, protected records require a signed-in administrator whose user ID is approved by the Java server configuration.'),
    ('Why are there cats on this page?','The walking characters and sleeping-cat illustration preserve the visual language of the authorised reference design. They are decorative; the academic workspace is available from the navigation.')
]
for item,(question,answer) in zip(soup.select('.faq-item'),faq):
    put('.faq-ques',question,item);put('.faq-answer',answer,item)

put('.footer-heading', 'Okay, let us get you registered')
put('.footer-rights-text', 'Course26 · Java Programming mini-project · 2026')
for link in soup.select('footer a'):
    text=link.get_text(' ',strip=True)
    if 'bogdan@' in text: link['href']='/workspace';link.string='Open academic workspace'
    elif text=='Work': link['href']='/courses';link.string='Courses'
    elif text in ['Instagram','Behance','LinkedIn']:
        link['href']={'Instagram':'/workspace?tab=students','Behance':'/workspace?tab=enrollments','LinkedIn':'/workspace?tab=records'}[text]
        content=link.select_one('.footer-link')
        if content: content.string={'Instagram':'Students','Behance':'Registrations','LinkedIn':'Records'}[text]
    elif 'Handmade by humans' in text: link['href']='/about';link.string='Built with Java. Made for learning.'
for heading in soup.select('.footer-link-header'):
    if heading.get_text(strip=True)=='Email us': heading.string='Academic workspace'
for node in soup.find_all(string=True):
    if node.parent.name in ['script','style']: continue
    value=str(node)
    if value.strip()=='Bucharest,': node.replace_with('Bengaluru,')
    elif value.strip()=='Romania': node.replace_with('India')
    elif value.strip()=='See all projects': node.replace_with('See all courses')

logo='<svg viewBox="0 0 190 40" width="190" height="40" xmlns="http://www.w3.org/2000/svg" role="img" aria-label="Course26"><text x="1" y="32" font-family="Neuemontreal,Arial,sans-serif" font-size="36" letter-spacing="-2" fill="#000">Course26</text></svg>'
for container in soup.select('.navbar-logo .logo-svg'):
    container.clear();container.append(BeautifulSoup(logo,'html.parser'))
markup('.footer-svg-logo','<svg viewBox="0 0 1400 309" width="100%" height="100%" xmlns="http://www.w3.org/2000/svg" role="img" aria-label="Course26"><text x="0" y="274" textLength="1395" lengthAdjust="spacingAndGlyphs" font-family="Mdnichrometest,Arial,sans-serif" font-size="335" font-weight="700" fill="#000">COURSE26</text></svg>')
# The loader retains the source sweeping ribbon transition and timing, with the
# project wordmark replacing the studio's letter paths.
loaderlogo=soup.select_one('.two26-logo-svg')
if loaderlogo:
    loaderlogo.clear();loaderlogo['viewBox']='0 0 1451 1004';loaderlogo.attrs.pop('viewbox',None)
    loaderlogo['style']='visibility:visible;width:100%;height:auto'
    loaderlogo.append(BeautifulSoup('<text x="725" y="550" text-anchor="middle" font-family="Mdnichrometest,Arial,sans-serif" font-size="240" font-weight="700" fill="#000">COURSE26</text>','html.parser'))

for i,code in enumerate(codes):
    if not (ASSETS/f'course-{i+1}.svg').exists():
        raise FileNotFoundError('The original academic illustration course-'+str(i+1)+'.svg must be present; do not replace it with a numbered placeholder.')
for i in range(5):
    (ASSETS/f'step-{i+1}.svg').write_text(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 160 160"><rect width="160" height="160" fill="#85CED1"/><circle cx="80" cy="80" r="58" stroke="#000" stroke-width="2" fill="none"/><text x="80" y="98" text-anchor="middle" font-family="Arial" font-size="50" fill="#000">{i+1:02}</text></svg>',encoding='utf8')

manifest={}
jobs={}
def asset(url,folder=ASSETS):
    if not url or not url.startswith('http'): return url
    if 'Hero_mp4.mp4' in url: manifest[url]='/assets/hero.mp4';return '/assets/hero.mp4'
    filename=re.sub(r'[^A-Za-z0-9._-]','_',unquote(urlsplit(url).path.rsplit('/',1)[-1]))
    path=folder/filename
    local='/'+str(path.relative_to(OUT)).replace('\\','/')
    jobs[url]=path;manifest[url]=local
    return local

for script in soup.select('script[src]'):
    script['src']=asset(script['src'],RUNTIME)
    script.attrs.pop('integrity',None);script.attrs.pop('crossorigin',None)
for link in soup.select('link[rel="stylesheet"]'):
    link['href']='/reference.css';link.attrs.pop('integrity',None);link.attrs.pop('crossorigin',None)
for image in soup.select('img[src],source[src]'):
    image['src']=asset(image['src']);image.attrs.pop('srcset',None);image.attrs.pop('sizes',None)
for item in soup.select('[data-src]'):
    item['data-src']=asset(item['data-src'])
for item in soup.select('[data-poster-url]'):
    item['data-poster-url']=asset(item['data-poster-url'])
for item in soup.select('[data-video-urls]'):
    item['data-video-urls']=','.join(asset(x.strip()) for x in item['data-video-urls'].split(','))
for url in re.findall(r'url\("(https[^\"]+)"\)',css):
    css=css.replace(url,asset(url))

# These same source assets are shared by catalogue/about/course templates.
asset('https://cdn.prod.website-files.com/6aaad679fdb9d914f7f52049/js/webflow.751e0867.148dc658e77a3916.js',RUNTIME)
for filename in ['6aaad679fdb9d914f7f52068_cat-work.svg','6aaad679fdb9d914f7f52069_about-hero.svg','6aaad679fdb9d914f7f5206f_illustration_5.svg','6aaad679fdb9d914f7f5206a_chair.svg']:
    asset('https://cdn.prod.website-files.com/6aaad679fdb9d914f7f52049/'+filename)

def download(job):
    url,path=job
    if path.exists() and path.stat().st_size>0:return url,'cached',path.stat().st_size
    try:
        with urlopen(Request(url,headers={'User-Agent':'Mozilla/5.0'}),timeout=45) as response:
            content=response.read()
        path.write_bytes(content)
        return url,'ok',len(content)
    except Exception as error:return url,str(error),0

results=[]
with ThreadPoolExecutor(max_workers=6) as pool:
    for future in as_completed([pool.submit(download,job) for job in jobs.items()]):
        result=future.result();results.append(result)
        print(result[1],result[2],result[0],flush=True)

def recolor(text):
    for before,after in [('#ff5400','#85CED1'),('#f9e2e1','#E1EFED'),('#fae3e2','#E1EFED'),('#f76204','#85CED1')]:
        text=re.sub(re.escape(before),after,text,flags=re.I)
    text=text.replace('®','').replace('&reg;','')
    # The requested site has flat fills, including original inline component CSS.
    text=re.sub(r'background-image\s*:\s*(?:linear|radial)-gradient\([^;]+;', 'background-image: none;',text,flags=re.I)
    return text

# Source decorative SVG files use the same orange/pink tokens as the page.
for svg in ASSETS.glob('*.svg'):
    svg.write_text(recolor(svg.read_text(encoding='utf8')),encoding='utf8')
# Lottie stores fill colors as normalized RGBA arrays, rather than CSS tokens.
def color_json(value):
    if isinstance(value,list):
        if len(value)==4 and all(isinstance(x,(int,float)) for x in value) and abs(value[0]-1)<.005 and abs(value[1]-.329)<.015 and abs(value[2])<.005:
            return [133/255,206/255,209/255,value[3]]
        return [color_json(x) for x in value]
    if isinstance(value,dict):return {key:color_json(item) for key,item in value.items()}
    return value
for lottie in ASSETS.glob('*.json'):
    try:lottie.write_text(json.dumps(color_json(json.loads(lottie.read_text(encoding='utf8'))),separators=(',',':')),encoding='utf8')
    except (ValueError,UnicodeError):pass

css=recolor(css)
css+='''
/* Course26 adaptation. Original geometry and animation classes stay intact. */
.section-hero-wrapper{background-color:#E1EFED;background-image:none!important}
.footer-overlay{background-image:none!important;background-color:transparent}
.navbar-logo{width:11em}.navbar-logo svg{width:100%;height:auto}
.hero-video-loop video{filter:hue-rotate(153deg) saturate(.55) brightness(1.08)}
.hero-marquee-text-group text,.hero-marquee text{fill:#000!important}
.hero-pill .hero-pill-text{color:#fdf8f5}.about-pill .hero-pill-text{color:#000}
.service-text,.service-block-para,.testimonial-heading,.testimonial-card-para,.testimonial-pfp-name,.testimonial-pfp-designation,.project-detail-text{color:#000}
.footer,.footer-heading,.footer-link,.footer-link-header,.footer-rights-text,.footer-location{color:#000}
.footer-svg-logo svg{overflow:visible}.footer-svg-logo text{font-family:Mdnichrometest,Arial,sans-serif}
.faq-logo svg path{fill:#000}.projects-arrow,.cta-btn-arrow{color:#000}
.service-block-para-wrapper,.testimonial-card{border-color:#5a999b}
.section-about .about-para{max-width:13em}
.project-detail-header{min-width:0}.project-name-text{overflow-wrap:anywhere}
.source-course-unavailable{font-family:Neuemontreal,Arial,sans-serif;font-size:1em;padding:1em}
@media(max-width:767px){.navbar-logo{width:9em;height:auto}}
@media(prefers-reduced-motion:reduce){
 html,body{scroll-behavior:auto!important}.loader{display:none!important}
 .hero-text h1,.hero-pill,.project-btn,.section-heading,.about-pill{opacity:1!important;transform:none!important}
 .hero-line,.hero-pill-text,.section-heading .line{opacity:1!important;transform:none!important}
 .hero-video-loop video{display:none}.about-pinned{transform:none!important}
 .section-about .about-para span{color:#000!important;opacity:1!important;transform:none!important}
}
'''
(OUT/'reference.css').write_text(css,encoding='utf8')
html=recolor(str(soup))
for original,local in manifest.items():
    html=html.replace(original,local)
# SVG parsing adjusts foreign-content attributes in HTML; preserve case for XML
# consumers and for SVG plugins which inspect the source attribute name.
html=html.replace('viewbox=','viewBox=').replace('textlength=','textLength=').replace('lengthadjust=','lengthAdjust=')
adapter='<script src="/reference-adapter.js" defer></script>'
html=html.replace('</head>',adapter+'</head>')
(OUT/'reference-home.html').write_text(html,encoding='utf8')
(RUNTIME/'asset-manifest.json').write_text(json.dumps({'assets':manifest,'downloads':results},indent=2),encoding='utf8')
print('Wrote reference-home.html, reference.css, manifest;',len(jobs),'asset URLs;',sum(x[2] for x in results),'bytes')
