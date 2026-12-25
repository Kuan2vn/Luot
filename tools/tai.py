"""Tai thu vien (jar/aar, .so, sources media3) tu Google Maven / Maven Central, kiem tra sha1.
Chay: python tools/tai.py 1.10.2 lib"""
import sys,os,re,io,hashlib,urllib.request,xml.etree.ElementTree as ET,zipfile
V=sys.argv[1];LIB=sys.argv[2];os.makedirs(LIB,exist_ok=True)
G='https://dl.google.com/dl/android/maven2/';C='https://repo1.maven.org/maven2/'
def get(u):
    with urllib.request.urlopen(u,timeout=12) as r: return r.read()
def art(g,a,v,ext):
    p=f"{g.replace('.','/')}/{a}/{v}/{a}-{v}{ext}"
    for b in ((G,C) if g.startswith('androidx') else (C,G)):
        try: d=get(b+p)
        except Exception: continue
        h=get(b+p+'.sha1').decode().split()[0]
        assert hashlib.sha1(d).hexdigest()==h,'SAI MA BAM '+p
        return d
n='{http://maven.apache.org/POM/4.0.0}'
def key(v): return [int(x) if x.isdigit() else -1 for x in re.split(r'[.\-]',v)]
sel={};q=[('androidx.media3',a,V) for a in('media3-exoplayer','media3-datasource','media3-extractor')]
from concurrent.futures import ThreadPoolExecutor
def doc(x):
    g,a,v=x;return g,a,v,ET.fromstring(art(g,a,v,'.pom'))
while q:
    lop=set()
    for g,a,v in q:
        v=v.strip('[]').split(',')[0]
        if (g,a) in sel and key(sel[g,a][0])>=key(v): continue
        lop.add((g,a,v))
    q=[]
    with ThreadPoolExecutor(12) as ex: R=list(ex.map(doc,lop))
    for g,a,v,pom in R:
        if (g,a) in sel and key(sel[g,a][0])>=key(v): continue
        sel[g,a]=(v,pom.findtext(n+'packaging') or 'jar')
        pr={e.tag[len(n):]:e.text for e in (pom.find(n+'properties') if pom.find(n+'properties') is not None else [])}
        for d in pom.findall(f'{n}dependencies/{n}dependency'):
            if (d.findtext(n+'scope') or 'compile') not in('compile','runtime') or d.findtext(n+'optional')=='true': continue
            dv=d.findtext(n+'version')
            if not dv: print('bo qua (khong co phien ban)',d.findtext(n+'artifactId'));continue
            dv=re.sub(r'\$\{(.+?)\}',lambda m:pr.get(m[1]) or v,dv);q.append((d.findtext(n+'groupId'),d.findtext(n+'artifactId'),dv))
def tai(kv):
    (g,a),(v,pk)=kv
    if a.endswith('-bom') or pk=='pom': return
    d=art(g,a,v,'.aar') if pk=='aar' else art(g,a,v,'.jar')
    if d is None: d=art(g,a,v,'.aar');pk='aar'
    if d is None: print('KHONG CO',g,a,v);return
    f=os.path.join(LIB,f'{a}-{v}')
    if pk=='aar':
        open(f+'.aar','wb').write(d)
        with zipfile.ZipFile(f+'.aar') as z:
            open(f+'.jar','wb').write(z.read('classes.jar'))
            if 'proguard.txt' in z.namelist(): open(f+'.pro','wb').write(z.read('proguard.txt'))
    else: open(f+'.jar','wb').write(d)
    print(g,a,v,pk,len(d)//1024,'KB')

from concurrent.futures import ThreadPoolExecutor
with ThreadPoolExecutor(8) as ex: list(ex.map(tai,sorted(sel.items())))
S=os.path.join(LIB,'sources');os.makedirs(S,exist_ok=True)
for a in('media3-exoplayer','media3-common','media3-extractor'):
    d=art('androidx.media3',a,V,'-sources.jar')
    if d: open(os.path.join(S,a+'.jar'),'wb').write(d);zipfile.ZipFile(os.path.join(S,a+'.jar')).extractall(S)

# Thu vien co san .so: FFmpeg (Jellyfin) va libass. Hai goi cung co libc++_shared.so, lay cua ass-kt.
for g,a,v,ten in(('org.jellyfin.media3','media3-ffmpeg-decoder','1.9.0+1','media3-ffmpeg-decoder.jar'),('io.github.peerless2012','ass-kt','0.5.1','ass-kt-0.5.1.jar')):
    d=art(g,a,v,'.aar')
    if d is None: sys.exit('KHONG CO '+a)
    with zipfile.ZipFile(io.BytesIO(d)) as z:
        open(os.path.join(LIB,ten),'wb').write(z.read('classes.jar'))
        if a=='media3-ffmpeg-decoder' and 'proguard.txt' in z.namelist(): open(os.path.join(LIB,'media3-ffmpeg.pro'),'wb').write(z.read('proguard.txt'))
        for x in z.namelist():
            m=re.match(r'jni/(arm64-v8a|x86_64)/([^/]+\.so)$',x)
            if m: os.makedirs(os.path.join(LIB,'so',m[1]),exist_ok=True);open(os.path.join(LIB,'so',m[1],m[2]),'wb').write(z.read(x))
    print(g,a,v,len(d)//1024,'KB')
