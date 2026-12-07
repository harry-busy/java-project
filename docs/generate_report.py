"""Render the six-page report to a self-contained print-friendly HTML file."""
from pathlib import Path
import html
import re

root=Path(__file__).resolve().parent
source=(root/'REPORT.md').read_text(encoding='utf-8-sig')

def inline(value):
    value=html.escape(value)
    value=re.sub(r'\[([^\]]+)\]\((https?://[^\s)]+)\)',r'<a href="\2">\1</a>',value)
    value=re.sub(r'`([^`]+)`',r'<code>\1</code>',value)
    value=re.sub(r'\*\*([^*]+)\*\*',r'<strong>\1</strong>',value)
    return value

def render(part):
    lines=part.strip().splitlines(); result=[]; i=0
    while i<len(lines):
        line=lines[i]
        if not line.strip(): i+=1; continue
        if line.startswith('```'):
            code=[];i+=1
            while i<len(lines) and not lines[i].startswith('```'):code.append(lines[i]);i+=1
            result.append('<pre><code>'+html.escape('\n'.join(code))+'</code></pre>');i+=1;continue
        if line.startswith('|'):
            rows=[]
            while i<len(lines) and lines[i].startswith('|'):
                cells=[x.strip() for x in lines[i].strip('|').split('|')]
                if not all(re.fullmatch(r':?-+:?',c.replace(' ','')) for c in cells): rows.append(cells)
                i+=1
            result.append('<table><thead><tr>'+''.join('<th>'+inline(c)+'</th>' for c in rows[0])+'</tr></thead><tbody>'+''.join('<tr>'+''.join('<td>'+inline(c)+'</td>' for c in row)+'</tr>' for row in rows[1:])+'</tbody></table>');continue
        match=re.match(r'^(#{1,3}) (.*)',line)
        if match:
            n=len(match[1]);result.append(f'<h{n}>'+inline(match[2])+f'</h{n}>');i+=1;continue
        if line.startswith('- '):
            items=[]
            while i<len(lines) and lines[i].startswith('- '):items.append('<li>'+inline(lines[i][2:])+'</li>');i+=1
            result.append('<ul>'+''.join(items)+'</ul>');continue
        if re.match(r'^\d+\. ',line):
            items=[]
            while i<len(lines) and re.match(r'^\d+\. ',lines[i]):items.append('<li>'+inline(re.sub(r'^\d+\. ','',lines[i]))+'</li>');i+=1
            result.append('<ol>'+''.join(items)+'</ol>');continue
        para=[line];i+=1
        while i<len(lines) and lines[i].strip() and not re.match(r'^(#|\||```|- |\d+\. )',lines[i]):para.append(lines[i]);i+=1
        result.append('<p>'+inline(' '.join(para))+'</p>')
    return '\n'.join(result)

pages=source.split('<!-- PAGE -->')
body=''.join(f'<section class="page"><div class="running">JAVA PROGRAMMING / STUDENT &amp; COURSE MANAGEMENT</div>{render(p)}<footer>Project report - {n+1} / {len(pages)}</footer></section>' for n,p in enumerate(pages))
css='''@page{size:A4;margin:15mm}*{box-sizing:border-box}body{margin:0;background:#e9edf5;color:#18212b;font:11.3pt/1.46 Arial,Helvetica,sans-serif}.toolbar{padding:16px 24px;background:#18212b;color:white;position:sticky;top:0;z-index:2}.toolbar button{background:#85CED1;color:#18212b;border:0;border-radius:4px;padding:10px 18px;cursor:pointer}.page{width:210mm;min-height:297mm;padding:16mm 17mm 19mm;margin:16px auto;background:white;position:relative;break-after:page}.running{color:#18212b;font-size:8pt;font-weight:bold;letter-spacing:1.2px;border-bottom:2px solid #85CED1;padding-bottom:8px;margin-bottom:18px}h1{font-size:30pt;line-height:1.07;margin:20px 0;color:#18212b}h2{font-size:18pt;line-height:1.2;color:#18212b;margin:18px 0 12px}h3{font-size:12pt;margin:14px 0 7px}p{margin:0 0 11px}ul,ol{padding-left:20px;margin:8px 0 15px}li{margin-bottom:5px}table{width:100%;border-collapse:collapse;font-size:9pt;line-height:1.35;margin:12px 0}th,td{padding:7px;border:1px solid #ccd5e7;text-align:left;vertical-align:top}th{background:#eaf7f8;color:#18212b}pre{background:#f2f8f8;border-left:3px solid #85CED1;padding:11px;white-space:pre-wrap;overflow-wrap:anywhere;font:8.6pt/1.4 Consolas,monospace}code{font-family:Consolas,monospace;font-size:.9em}a{color:#18212b}footer{position:absolute;bottom:11mm;right:17mm;font-size:8pt;color:#62728b}.page:last-child{break-after:auto}@media print{body{background:white}.toolbar{display:none}.page{width:auto;min-height:267mm;padding:0 0 12mm;margin:0;box-shadow:none}.running{margin-bottom:14px}footer{bottom:0;right:0}a{text-decoration:none}h2,h3{break-after:avoid}table,pre,tr{break-inside:avoid}}'''
(root/'REPORT.html').write_text('<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Student and Course Management — Project Report</title><style>'+css+'</style><div class="toolbar"><button onclick="window.print()">Print / save PDF</button> &nbsp; Six-page report · 93 backend checks passed; production live PostgreSQL verified; administrator workspace sign-in confirmed.</div>'+body+'</html>',encoding='utf-8')
print(f'Generated REPORT.html with {len(pages)} explicit report pages.')
