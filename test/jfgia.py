# Jellyfin gia: python jfgia.py <thu muc vid>. Phim 1 (keo264) co phu de roi so 0, phim 2 (keo265) khong.
import sys,json,re,os,time
from http.server import ThreadingHTTPServer,BaseHTTPRequestHandler
V=sys.argv[1]; ID=['a'*32,'b'*32]; F=['keo264.mkv','keo265.mkv']; HD={'CustomPrefs':{}}; PHU=open(V+'/phude.srt','rb').read()
class H(BaseHTTPRequestHandler):
    protocol_version='HTTP/1.1'
    def log_message(s,*a): pass
    def ra(s,b,k='application/json',ma=200,h={}):
        s.send_response(ma); s.send_header('Content-Type',k); s.send_header('Content-Length',str(len(b)))
        for x,y in h.items(): s.send_header(x,y)
        s.end_headers(); s.wfile.write(b)
    def js(s,o): s.ra(json.dumps(o).encode())
    def do_POST(s):
        n=int(s.headers.get('Content-Length') or 0); s.rfile.read(n); p=s.path
        if 'Initiate' in p: s.js({'Secret':'x','Code':'123456'})
        elif 'AuthenticateWith' in p: s.js({'AccessToken':'thu','ServerId':'may','User':{'Id':'u','Name':'thu'}})
        else: s.ra(b'',ma=204)
    def do_GET(s):
        p=s.path; print(s.headers.get('Range') or '',p[:110],flush=True)
        if 'QuickConnect/Connect' in p: return s.js({'Authenticated':True})
        if 'System/Info' in p: return s.js({'Id':'may'})
        if 'tua-hang-doi' in p: return s.js({'CustomPrefs':{'bai':ID[0],'luc':str(int(time.time()*1000)),'ids':','.join(ID),'i':'0'}})
        if 'DisplayPreferences' in p: return s.js({'CustomPrefs':{}})
        if p.startswith('/Items'): return s.js({'Items':[{'Id':i,'Name':'Phim '+str(k+1),'RunTimeTicks':600000000,'DateCreated':'2026-12-2%dT10:00:00.0000000Z'%k,'MediaSources':[{'Size':os.path.getsize(V+'/'+F[k])}],'MediaStreams':[{'Type':'Subtitle','Index':0,'IsExternal':True,'IsTextSubtitleStream':True,'Language':'vie','DisplayTitle':'Vietnamese - SUBRIP'}] if k==0 else []} for k,i in enumerate(ID) if i in p]})
        if '/Subtitles/' in p: return s.ra(PHU if not p.split('?')[0].endswith('.vtt') else b'WEBVTT\n\n'+re.sub(rb'(\d\d),(\d{3})',rb'\1.\2',PHU),'text/vtt' if 'vtt' in p else 'application/octet-stream')
        m=re.match(r'/Videos/(\w+)/stream',p)
        if not m or m[1] not in ID: return s.ra(b'',ma=404)
        f=V+'/'+F[ID.index(m[1])]; n=os.path.getsize(f); r=re.match(r'bytes=(\d+)-(\d*)',s.headers.get('Range') or ''); a=int(r[1]) if r else 0; b=int(r[2]) if r and r[2] else n-1
        s.send_response(206 if r else 200); s.send_header('Content-Type','video/x-matroska'); s.send_header('Accept-Ranges','bytes'); s.send_header('Last-Modified','x'); s.send_header('Content-Length',str(b-a+1))
        if r: s.send_header('Content-Range',f'bytes {a}-{b}/{n}')
        s.end_headers()
        try:
            with open(f,'rb') as g:
                g.seek(a); c=b-a+1
                while c>0:
                    d=g.read(min(262144,c)); s.wfile.write(d); c-=len(d)
        except OSError: s.close_connection=True
ThreadingHTTPServer(('127.0.0.1',8199),H).serve_forever()
