# Generate assets/word-data.js: word-by-word highlight data.
#  WORD_SEGS: per official reciter (quran.com API segments=true, fetched
#    2026-12-30, 912 chapter files verified), per surah, per ayah a string of
#    4-char base36 records [wordIndex(2) deltaDecisecondsFromPrevSegment(2)].
#    Alaa Aqel has no official segments: app scales Afasy's template inside
#    each ayah (approximate, labelled in-app). Qaloon: ayah-level only.
#  WORD_RECTS: per theme (madani/decor/tajweed), per surah, per ayah a string
#    of 5-char base36 records [segmentIndex(1) xTenthsPercent(2) wTenths(2)]
#    built from ayahinfo glyph bounds: word w owns glyph slice
#    [floor((w-1)*G/W), floor(w*G/W)) of the ayah's glyphs (position order),
#    unioned on its dominant line. y/height come from the ayah segment rect.
import sqlite3, json, math, os, urllib.request, concurrent.futures
from collections import Counter
B='0123456789abcdefghijklmnopqrstuvwxyz'
def b36(n,w):
 s=''
 for _ in range(w): s=B[n%36]+s; n//=36
 return s
REC=[(7,'afasy'),(3,'sudais'),(6,'husary'),(9,'minshawi'),(2,'abdulbaset'),(10,'shuraym'),(4,'shatri'),(5,'hani')]
AYAT=[7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,54,53,89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,14,11,11,18,12,12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,29,19,36,25,22,17,19,26,30,20,15,21,11,8,8,19,5,8,8,11,11,8,3,9,5,4,7,3,6,3,5,4,5,6]
CACHE='/tmp/wordhl'
def fetch(args):
 rid,ch=args; fn=f'{CACHE}/seg_{rid}_{ch}.json'
 if os.path.exists(fn): return rid,ch,json.load(open(fn))
 url=f'https://api.quran.com/api/v4/chapter_recitations/{rid}/{ch}?segments=true'
 for a in range(3):
  try:
   req=urllib.request.Request(url,headers={'User-Agent':'Mozilla/5.0'})
   with urllib.request.urlopen(req,timeout=30) as r: d=json.load(r)['audio_file']
   os.makedirs(CACHE,exist_ok=True); json.dump(d,open(fn,'w')); return rid,ch,d
  except Exception:
   if a==2: raise
segs_out={}; wordcounts={}
for rid,slug in REC:
 with concurrent.futures.ThreadPoolExecutor(12) as ex:
  res={ch:d for _,ch,d in ex.map(fetch,[(rid,c) for c in range(1,115)])}
 surahs={}
 for ch in range(1,115):
  ts=res[ch]['timestamps']; assert len(ts)==AYAT[ch-1],(slug,ch)
  prev=0; ayahs=[]
  for ai,t in enumerate(ts,1):
   s=''
   for x in (t.get('segments') or []):
    if len(x)<2 or not(1<=x[0]<=200): continue
    delta=min(1295,max(0,round((x[1]-prev)/100))); prev=x[1]
    s+=b36(x[0],2)+b36(delta,2)
    wordcounts[(ch,ai)]=max(wordcounts.get((ch,ai),0),x[0])
   ayahs.append(s)
  surahs[str(ch)]=ayahs
 segs_out[slug]=surahs
 print(slug,'ok')
assert sum(wordcounts.values())==77431, sum(wordcounts.values())
def rects(db,W,transform=None):
 c=sqlite3.connect(os.path.join(CACHE,db)); out={}
 for s in range(1,115):
  parts=[]
  for a in range(1,AYAT[s-1]+1):
   rows=c.execute("select page_number,line_number,min_x,max_x from glyphs where sura_number=? and ayah_number=? order by position",(s,a)).fetchall()
   Wd=wordcounts.get((s,a)) or max(1,len(rows)-1); G=len(rows); rec=''
   segs=[]
   for r in rows:
    if (r[0],r[1]) not in segs: segs.append((r[0],r[1]))
   for w in range(1,Wd+1):
    i0=math.floor((w-1)*G/Wd); i1=max(i0+1,math.floor(w*G/Wd)); sl=rows[i0:i1]
    key=Counter((r[0],r[1]) for r in sl).most_common(1)[0][0]
    sl2=[r for r in sl if (r[0],r[1])==key] or sl
    x0=min(min(r[2],r[3]) for r in sl2); x1=max(max(r[2],r[3]) for r in sl2)
    if transform:
     # decor: ink-regression x, medallion x on pages 1-2 (rects_common.py)
     sx,ox=(0.45,38) if key[0] in (1,2) else transform
     x0,x1=ox+x0*sx,ox+x1*sx
    rec+=b36(min(9,segs.index(key)),1)+b36(min(1295,round(x0/W*1000)),2)+b36(min(1295,round((x1-x0)/W*1000)),2)
   parts.append(rec)
  out[str(s)]=parts
 return out
rects_out={'madani':rects('ayahinfo_1260.db',1260),
 'decor':rects('ayahinfo_1260.db',654,transform=(0.434,51.3)),
 'tajweed':rects('ayahinfo_1280.db',1340,transform=(1,30))}
A=os.path.join(os.path.dirname(__file__),'..','assets','word-data.js')
with open(A,'w') as f:
 f.write('const WORD_SEGS='+json.dumps(segs_out,separators=(',',':'))+';\n')
 f.write('const WORD_RECTS='+json.dumps(rects_out,separators=(',',':'))+';\n')
print('word-data.js',os.path.getsize(A))
