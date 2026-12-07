"""Render REPORT.md into six PDF pages with ReportLab (no browser required)."""
from pathlib import Path
import html
import re
from reportlab.pdfgen import canvas
from reportlab.lib import colors
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle
from reportlab.platypus import Paragraph, Table, TableStyle, Preformatted
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont

ROOT=Path(__file__).resolve().parent
INK=colors.HexColor('#18212b')
ACCENT=colors.HexColor('#85CED1')
PALE=colors.HexColor('#eaf7f8')
PAGE_W,PAGE_H=A4
WIDTH=PAGE_W-94
FONT='Helvetica'
BOLD='Helvetica-Bold'
MONO='Courier'
if Path('C:/Windows/Fonts/arial.ttf').exists():
 pdfmetrics.registerFont(TTFont('ReportBody','C:/Windows/Fonts/arial.ttf'))
 pdfmetrics.registerFont(TTFont('ReportBold','C:/Windows/Fonts/arialbd.ttf'))
 pdfmetrics.registerFont(TTFont('ReportMono','C:/Windows/Fonts/consola.ttf'))
 pdfmetrics.registerFontFamily('ReportBody',normal='ReportBody',bold='ReportBold',italic='ReportBody',boldItalic='ReportBold')
 FONT,BOLD,MONO='ReportBody','ReportBold','ReportMono'
STYLES={
 'p':ParagraphStyle('body',fontName=FONT,fontSize=10.4,leading=14.3,textColor=INK),
 'h1':ParagraphStyle('title',fontName=BOLD,fontSize=29,leading=33,textColor=INK),
 'h2':ParagraphStyle('heading',fontName=BOLD,fontSize=17,leading=22,textColor=INK),
 'h3':ParagraphStyle('subheading',fontName=BOLD,fontSize=11,leading=15,textColor=INK),
 'td':ParagraphStyle('table',fontName=FONT,fontSize=8.7,leading=11.8,textColor=INK),
 'th':ParagraphStyle('tablehead',fontName=BOLD,fontSize=8.7,leading=11.8,textColor=INK),
 'code':ParagraphStyle('code',fontName=MONO,fontSize=8.7,leading=11.7,textColor=INK,leftIndent=8),
}

def inline(value):
 value=html.escape(value)
 value=re.sub(r'\[([^\]]+)\]\((https?://[^\s)]+)\)',r'<link href="\2" color="#18212b"><u>\1</u></link>',value)
 value=re.sub(r'`([^`]+)`',lambda m:'<font face="'+MONO+'">'+m.group(1)+'</font>',value)
 value=re.sub(r'\*\*([^*]+)\*\*',r'<b>\1</b>',value)
 return value

def parts(section):
 lines=section.strip().splitlines();i=0;items=[]
 while i<len(lines):
  line=lines[i]
  if not line.strip():i+=1;continue
  if line.startswith('```'):
   code=[];i+=1
   while i<len(lines) and not lines[i].startswith('```'):code.append(lines[i]);i+=1
   items.append((Preformatted('\n'.join(code),STYLES['code']),12));i+=1;continue
  if line.startswith('|'):
   rows=[]
   while i<len(lines) and lines[i].startswith('|'):
    cells=[x.strip() for x in lines[i].strip('|').split('|')]
    if not all(re.fullmatch(r':?-+:?',x.replace(' ','')) for x in cells):rows.append(cells)
    i+=1
   n=len(rows[0])
   widths=([WIDTH*.27,WIDTH*.73] if n==2 else [WIDTH/n]*n)
   data=[[Paragraph(inline(c),STYLES['th' if r==0 else 'td']) for c in row] for r,row in enumerate(rows)]
   table=Table(data,colWidths=widths,repeatRows=1,hAlign='LEFT')
   table.setStyle(TableStyle([('BACKGROUND',(0,0),(-1,0),PALE),('GRID',(0,0),(-1,-1),.45,colors.HexColor('#ccd5e7')),('VALIGN',(0,0),(-1,-1),'TOP'),('TOPPADDING',(0,0),(-1,-1),5),('BOTTOMPADDING',(0,0),(-1,-1),5),('LEFTPADDING',(0,0),(-1,-1),6),('RIGHTPADDING',(0,0),(-1,-1),6)]))
   items.append((table,12));continue
  heading=re.match(r'^(#{1,3}) (.*)',line)
  if heading:
   style='h'+str(len(heading[1]));items.append((Paragraph(inline(heading[2]),STYLES[style]),12 if style=='h1' else 8));i+=1;continue
  bullet=re.match(r'^(- |\d+\. )(.*)',line)
  if bullet:
   items.append((Paragraph(inline(bullet[2]),STYLES['p'],bulletText='-' if bullet[1]=='- ' else bullet[1].strip()),5));i+=1;continue
  para=[line];i+=1
  while i<len(lines) and lines[i].strip() and not re.match(r'^(#|\||```|- |\d+\. )',lines[i]):para.append(lines[i]);i+=1
  items.append((Paragraph(inline(' '.join(para)),STYLES['p']),9))
 return items

sections=(ROOT/'REPORT.md').read_text(encoding='utf-8').split('<!-- PAGE -->')
assert len(sections)==6
pdf=canvas.Canvas(str(ROOT/'REPORT.pdf'),pagesize=A4)
pdf.setTitle('Course26 - Student and Course Management System')
pdf.setAuthor('Harshal Gandhi; Anuhya G; Anjali; Bhavya Singh')
scales=[]
for number,section in enumerate(sections,1):
 pdf.setFillColor(INK);pdf.setFont(BOLD,8)
 pdf.drawString(47,PAGE_H-39,'JAVA PROGRAMMING / STUDENT & COURSE MANAGEMENT')
 pdf.setStrokeColor(ACCENT);pdf.setLineWidth(1.4);pdf.line(47,PAGE_H-49,PAGE_W-47,PAGE_H-49)
 pdf.setFillColor(colors.HexColor('#62728b'));pdf.setFont(FONT,8)
 pdf.drawRightString(PAGE_W-47,30,f'Project report - {number} / 6')
 pdf.bookmarkPage(f'page-{number}')
 pdf.addOutlineEntry(f'{number}. '+re.search(r'^#{1,2} (.+)',section,re.M).group(1),f'page-{number}',0)
 items=parts(section);wrapped=[];height=0
 for item,gap in items:
  w,h=item.wrap(WIDTH,10000);wrapped.append((item,h,gap));height+=h+gap
 available=PAGE_H-119
 scale=min(1,available/height)
 if scale<.83:raise ValueError(f'Page {number} too dense: scale {scale:.3f}')
 scales.append(round(scale,3))
 pdf.saveState();pdf.translate(47,PAGE_H-70);pdf.scale(scale,scale);y=0
 for item,h,gap in wrapped:
  y-=h;item.drawOn(pdf,0,y);y-=gap
 pdf.restoreState();pdf.showPage()
pdf.save()
print(f'Rendered six-page PDF; page scales: {scales}')
