package dev.n3on.giaes;
import android.app.Activity;import android.content.Intent;import android.net.Uri;import android.os.*;import java.io.*;import java.net.*;
public class A extends Activity{
 static boolean chay;
 protected void onCreate(Bundle b){super.onCreate(b);StrictMode.setVmPolicy(new StrictMode.VmPolicy.Builder().build());
  String k=getIntent().getStringExtra("kieu"),d=getIntent().getStringExtra("duong");Uri u;
  if(k.equals("es"))u=Uri.parse("content://dev.n3on.giaes.files"+Uri.encode(d,"/"));
  else if(k.equals("fd"))u=Uri.parse("content://dev.n3on.giaes.files/id/"+android.util.Base64.encodeToString(d.getBytes(),android.util.Base64.URL_SAFE|android.util.Base64.NO_WRAP));
  else if(k.equals("jf"))u=Uri.parse(d);
  else if(k.equals("http")){may();u=Uri.parse("http://127.0.0.1:59777"+Uri.encode(d,"/"));}
  else u=Uri.parse("file://"+Uri.encode(d,"/"));
  String pd=getIntent().getStringExtra("phude");Intent x=new Intent(Intent.ACTION_VIEW);if(k.equals("jf")){x.putExtra("title","Phim thu").putExtra("position",0).putExtra("return_result",true).putExtra("subs",pd==null?new Uri[0]:new Uri[]{Uri.parse(pd)}).putExtra("subs.name",pd==null?new String[0]:new String[]{"Vietnamese"}).putExtra("subs.enable",pd==null?new Uri[0]:new Uri[]{Uri.parse(pd)});}
  startActivity(x.setDataAndType(u,"video/*").setClassName("dev.n3on.tua","dev.n3on.tua.PhatActivity").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}
 static void may(){if(chay)return;chay=true;new Thread(()->{try{ServerSocket s=new ServerSocket(59777);while(true){Socket c=s.accept();new Thread(()->phuc(c)).start();}}catch(IOException e){android.util.Log.e("GiaES","may",e);}}).start();}
 static void phuc(Socket c){try{BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream()));String l=r.readLine();long tu=0;for(String x;(x=r.readLine())!=null&&!x.isEmpty();)if(x.toLowerCase().startsWith("range:"))tu=Long.parseLong(x.replaceAll(".*bytes=(\\d+)-.*","$1"));
  File f=new File(Uri.decode(l.split(" ")[1]));long n=f.length();OutputStream o=c.getOutputStream();
  o.write(("HTTP/1.1 206 Partial Content\r\nContent-Type: video/x-matroska\r\nAccept-Ranges: bytes\r\nContent-Range: bytes "+tu+"-"+(n-1)+"/"+n+"\r\nContent-Length: "+(n-tu)+"\r\nConnection: close\r\n\r\n").getBytes());
  RandomAccessFile a=new RandomAccessFile(f,"r");a.seek(tu);byte[] b=new byte[65536];for(int k;(k=a.read(b))>0;)o.write(b,0,k);c.close();}catch(Exception e){try{c.close();}catch(IOException z){}}}
}
