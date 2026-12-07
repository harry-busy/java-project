"""Render the approved plain-English four-person presentation speech to a readable PDF.
The Markdown is authored separately; this renderer does not invent speech content.
"""
from pathlib import Path
import re,html
from reportlab.pdfgen import canvas
from reportlab.platypus import BaseDocTemplate,PageTemplate,Frame,Paragraph,Spacer,Table,TableStyle,PageBreak,Preformatted
from reportlab.lib import colors
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.pagesizes import A4
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont

DOCS=Path(__file__).resolve().parent
SOURCE=DOCS/'PRESENTATION-SPEECH.md'
OUTPUT=DOCS.parents[2]/'outputs'/'Course26-Presentation-Speech.pdf'
INK=colors.HexColor('#182724');MUTED=colors.HexColor('#4C6863');ACCENT=colors.HexColor('#85CED1');PALE=colors.HexColor('#EDF6F4')
PAGE_W,PAGE_H=A4
BODY,BOLD,MONO='Helvetica','Helvetica-Bold','Courier'
fonts=Path('C:/Windows/Fonts')
if (fonts/'arial.ttf').exists():
 for family,file in [('SpeechBody','arial.ttf'),('SpeechBold','arialbd.ttf'),('SpeechMono','consola.ttf')]:pdfmetrics.registerFont(TTFont(family,str(fonts/file)))
 pdfmetrics.registerFontFamily('SpeechBody',normal='SpeechBody',bold='SpeechBold',italic='SpeechBody',boldItalic='SpeechBold')
 BODY,BOLD,MONO='SpeechBody','SpeechBold','SpeechMono'

class SpeechDocument(BaseDocTemplate):
 def __init__(self,path,body_size=12.5):
  super().__init__(str(path),pagesize=A4,leftMargin=43,rightMargin=43,topMargin=55,bottomMargin=44,title='Course26 - Four-person presentation speech',author='Harshal Gandhi; Anuhya G; Anjali; Bhavya Singh')
  self.heading_count=0;self.recorded_headings=[]
  self.addPageTemplates(PageTemplate(id='speech',frames=[Frame(self.leftMargin,self.bottomMargin,self.width,self.height,id='body',leftPadding=0,rightPadding=0,topPadding=0,bottomPadding=0)],onPage=self.decorate))
 def decorate(self,c,doc):
  c.saveState();c.setFont(BOLD,8.2);c.setFillColor(INK);c.drawString(self.leftMargin,PAGE_H-29,'COURSE26 / PRESENTATION SPEECH')
  c.setStrokeColor(ACCENT);c.setLineWidth(1.4);c.line(self.leftMargin,PAGE_H-38,PAGE_W-self.rightMargin,PAGE_H-38)
  c.setFillColor(MUTED);c.setFont(BODY,8.2);c.drawString(self.leftMargin,25,'Four speakers | Ten slides | Plain English');c.drawRightString(PAGE_W-self.rightMargin,25,f'Page {doc.page}');c.restoreState()
 def afterFlowable(self,flow):
  if isinstance(flow,Paragraph) and getattr(flow,'speech_heading',False):
   key='speech-heading-'+str(self.heading_count);self.heading_count+=1
   level=getattr(flow,'outline_level',0)
   self.canv.bookmarkPage(key);self.canv.addOutlineEntry(flow.getPlainText(),key,level=level,closed=False)
   self.recorded_headings.append((self.page,flow.getPlainText()))

# Links are rendered directly from authored Markdown, with bare URLs made clickable too.
def inline(text):
 saved=[]
 def hold(match):
  label,url=match.group(1),match.group(2);saved.append('<link href="'+html.escape(url,quote=True)+'" color="#264F4D"><u>'+html.escape(label)+'</u></link>');return f'LINKTOKEN{len(saved)-1}END'
 text=re.sub(r'\[([^\]]+)\]\(([^\s)]+)\)',hold,text)
 text=html.escape(text)
 text=re.sub(r'\*\*([^*]+)\*\*',r'<b>\1</b>',text)
 text=re.sub(r'`([^`]+)`',lambda m:'<font face="'+MONO+'" size="11.5">'+m.group(1)+'</font>',text)
 def url(match):
  value=match.group(0);clean=value.rstrip('.,;');return '<link href="'+clean+'" color="#264F4D"><u>'+clean+'</u></link>'+value[len(clean):]
 text=re.sub(r'https?://[^\s<]+',url,text)
 for i,value in enumerate(saved):text=text.replace(f'LINKTOKEN{i}END',value)
 return text

def styles(size):
 return {
  'body':ParagraphStyle('body',fontName=BODY,fontSize=size,leading=size*1.39,textColor=INK,spaceAfter=9,allowWidows=0,allowOrphans=0),
  'title':ParagraphStyle('title',fontName=BOLD,fontSize=26,leading=31,textColor=INK,spaceBefore=8,spaceAfter=15,keepWithNext=True),
  'h2':ParagraphStyle('h2',fontName=BOLD,fontSize=18,leading=22.5,textColor=INK,spaceBefore=13,spaceAfter=9,keepWithNext=True),
  'h3':ParagraphStyle('h3',fontName=BOLD,fontSize=14,leading=18,textColor=INK,spaceBefore=10,spaceAfter=7,keepWithNext=True),
  'h4':ParagraphStyle('h4',fontName=BOLD,fontSize=12.5,leading=17,textColor=INK,spaceBefore=8,spaceAfter=6,keepWithNext=True),
  'note':ParagraphStyle('note',fontName=BODY,fontSize=size,leading=size*1.39,textColor=INK,backColor=PALE,borderPadding=8,spaceBefore=4,spaceAfter=12,allowWidows=0,allowOrphans=0),
  'table':ParagraphStyle('table',fontName=BODY,fontSize=12,leading=16,textColor=INK),
  'tablehead':ParagraphStyle('tablehead',fontName=BOLD,fontSize=12,leading=16,textColor=INK),
  'code':ParagraphStyle('code',fontName=MONO,fontSize=11.5,leading=15.5,textColor=INK,spaceAfter=10),
 }

def parse(markdown,size,width):
 st=styles(size);lines=markdown.splitlines();out=[];i=0;last_outline=0
 while i<len(lines):
  line=lines[i].strip()
  if not line:i+=1;continue
  if line in ['<!-- PAGE -->','<!-- PAGEBREAK -->']:
   if out and not isinstance(out[-1],PageBreak):out.append(PageBreak())
   i+=1;continue
  if line.startswith('<!--'):i+=1;continue
  if line in ['---','***']:
   out.append(Spacer(1,10));i+=1;continue
  heading=re.match(r'^(#{1,4})\s+(.+)',line)
  if heading:
   level=len(heading.group(1));style='title' if level==1 else 'h'+str(level)
   p=Paragraph(inline(heading.group(2)),st[style]);p.speech_heading=True
   # All source sections are top-level bookmarks; avoids malformed skipped levels.
   p.outline_level=0;out.append(p);i+=1;continue
  if line.startswith('|'):
   rows=[]
   while i<len(lines) and lines[i].strip().startswith('|'):
    cells=[cell.strip() for cell in lines[i].strip().strip('|').split('|')]
    if not all(re.fullmatch(r':?-+:?',cell.replace(' ','')) for cell in cells):rows.append(cells)
    i+=1
   cols=max(map(len,rows));rows=[row+['']*(cols-len(row)) for row in rows]
   widths=[width/cols]*cols
   if cols==3:widths=[width*.32,width*.20,width*.48]
   elif cols==4:widths=[width*.25,width*.23,width*.15,width*.37]
   values=[[Paragraph(inline(cell),st['tablehead' if n==0 else 'table']) for cell in row] for n,row in enumerate(rows)]
   table=Table(values,colWidths=widths,repeatRows=1,hAlign='LEFT')
   table.setStyle(TableStyle([('BACKGROUND',(0,0),(-1,0),PALE),('GRID',(0,0),(-1,-1),.4,colors.HexColor('#B9D2CD')),('VALIGN',(0,0),(-1,-1),'TOP'),('LEFTPADDING',(0,0),(-1,-1),7),('RIGHTPADDING',(0,0),(-1,-1),7),('TOPPADDING',(0,0),(-1,-1),7),('BOTTOMPADDING',(0,0),(-1,-1),7)]));out.extend([table,Spacer(1,11)]);continue
  if line.startswith('```'):
   code=[];i+=1
   while i<len(lines) and not lines[i].strip().startswith('```'):code.append(lines[i]);i+=1
   out.append(Preformatted('\n'.join(code),st['code'],maxLineLength=66));i+=1;continue
  bullet=re.match(r'^(?:[-*]\s+|(\d+)\.\s+)(.+)',line)
  if bullet:
   label=(bullet.group(1)+'.') if bullet.group(1) else '-'
   bullet_style=ParagraphStyle('bullet',parent=st['body'],leftIndent=15,bulletIndent=0)
   p=Paragraph(inline(bullet.group(2)),bullet_style,bulletText=label);out.append(p);i+=1;continue
  if line.startswith('>'):
   quote=[]
   while i<len(lines) and lines[i].strip().startswith('>'):quote.append(lines[i].strip().lstrip('>').strip());i+=1
   out.append(Paragraph(inline(' '.join(quote)),st['note']));continue
  para=[line];i+=1
  while i<len(lines) and lines[i].strip() and not re.match(r'^(#{1,4}\s|\||```|<!--|[-*]\s|\d+\.\s|>)',lines[i].strip()):para.append(lines[i].strip());i+=1
  text=' '.join(para)
  use_note=bool(re.match(r'\*\*(?:Handoff|Hand over|Demo operator|Who speaks|Speaker)',text,re.I))
  out.append(Paragraph(inline(text),st['note' if use_note else 'body']))
 return out

def main():
 if not SOURCE.exists():raise SystemExit('Speech Markdown is not ready: '+str(SOURCE))
 text=SOURCE.read_text(encoding='utf-8-sig')
 for name,usn in [('Harshal Gandhi','1BM24CB026'),('Anuhya G','1BM24CB011'),('Anjali','1BM24CB008'),('Bhavya Singh','1BM24CB018')]:
  if name not in text or usn not in text:raise ValueError('Missing confirmed speaker identity: '+name)
 slides=set(map(int,re.findall(r'(?im)^#{1,4}\s+[^\n]*?slide\s+(\d+)\b',text)))
 if slides!=set(range(1,11)):raise ValueError('Expected authored headings for all ten slides, found '+str(sorted(slides)))
 OUTPUT.parent.mkdir(parents=True,exist_ok=True)
 doc=SpeechDocument(OUTPUT);story=parse(text,12.5,doc.width);doc.build(story)
 from pypdf import PdfReader
 reader=PdfReader(OUTPUT);pages=len(reader.pages)
 if pages>10:
  doc=SpeechDocument(OUTPUT);doc.build(parse(text,12,doc.width));reader=PdfReader(OUTPUT);pages=len(reader.pages)
 if not 6<=pages<=10:raise ValueError(f'Speech PDF has {pages} pages; source needs pagination review (target 6-10).')
 actual='\n'.join(page.extract_text() or '' for page in reader.pages)
 for name in ['Harshal Gandhi','Anuhya G','Anjali','Bhavya Singh']:
  assert name in actual,name
 for slide in range(1,11):assert re.search(r'\bSlide\s+'+str(slide)+r'\b',actual,re.I),slide
 assert all(len((page.extract_text() or '').strip())>80 for page in reader.pages)
 print(f'Generated {OUTPUT}: {pages} pages; body 12-12.5pt; all four speakers and ten slides present.')
 print('Bookmarks:',len(doc.recorded_headings),'Links:',sum(len(page.get('/Annots',[])) for page in reader.pages))
 print('Section pages:',doc.recorded_headings)

if __name__=='__main__':main()
