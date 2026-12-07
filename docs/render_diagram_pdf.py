"""Create a vector PDF companion directly from the editable Excalidraw elements."""
from pathlib import Path
import json
import math
from reportlab.pdfgen import canvas
from reportlab.lib import colors
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont

root=Path(__file__).resolve().parent
scene=json.loads((root/'system-flow.excalidraw').read_text(encoding='utf-8'))
W,H=2380,2490
font='Helvetica'
if Path('C:/Windows/Fonts/arial.ttf').exists():
 pdfmetrics.registerFont(TTFont('DiagramArial','C:/Windows/Fonts/arial.ttf'))
 font='DiagramArial'
c=canvas.Canvas(str(root/'system-flow.pdf'),pagesize=(W,H))
c.setTitle('Course26 - editable system flowchart companion')
c.setAuthor('Course26 project team')
for e in scene['elements']:
 if e.get('isDeleted'):continue
 c.saveState()
 x,y,w,h=e['x'],e['y'],e['width'],e['height']
 c.setStrokeColor(colors.HexColor(e['strokeColor']))
 c.setLineWidth(e.get('strokeWidth',2))
 fill=e.get('backgroundColor','transparent')!='transparent'
 if fill:c.setFillColor(colors.HexColor(e['backgroundColor']))
 typ=e['type']
 if typ=='rectangle':
  c.roundRect(x,H-y-h,w,h,9 if e.get('roundness') else 0,stroke=1,fill=int(fill))
 elif typ=='ellipse':c.ellipse(x,H-y-h,x+w,H-y,stroke=1,fill=int(fill))
 elif typ=='diamond':
  p=c.beginPath();p.moveTo(x+w/2,H-y);p.lineTo(x+w,H-y-h/2);p.lineTo(x+w/2,H-y-h);p.lineTo(x,H-y-h/2);p.close()
  c.drawPath(p,stroke=1,fill=int(fill))
 elif typ=='text':
  size=e['fontSize'];c.setFont(font,size);c.setFillColor(colors.HexColor(e['strokeColor']))
  for row,line in enumerate(e['text'].split('\n')):
   by=H-y-size-row*size*e.get('lineHeight',1.25)
   if e.get('textAlign')=='center':c.drawCentredString(x+w/2,by,line)
   else:c.drawString(x,by,line)
 elif typ=='arrow':
  pts=[(x+px,H-y-py) for px,py in e['points']]
  p=c.beginPath();p.moveTo(*pts[0])
  for pt in pts[1:]:p.lineTo(*pt)
  c.drawPath(p,stroke=1,fill=0)
  if e.get('endArrowhead') and len(pts)>1:
   a,b=pts[-2],pts[-1];dx,dy=b[0]-a[0],b[1]-a[1];n=math.hypot(dx,dy)
   if n:
    ux,uy=dx/n,dy/n;back=(b[0]-ux*13,b[1]-uy*13)
    p=c.beginPath();p.moveTo(*b);p.lineTo(back[0]-uy*5,back[1]+ux*5);p.lineTo(back[0]+uy*5,back[1]-ux*5);p.close()
    c.setFillColor(colors.HexColor(e['strokeColor']));c.drawPath(p,stroke=0,fill=1)
 c.restoreState()
c.showPage();c.save()
print('Rendered vector flowchart PDF from the editable scene.')
