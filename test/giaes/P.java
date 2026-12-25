package dev.n3on.giaes;
import android.content.*;import android.database.Cursor;import android.net.Uri;import android.os.ParcelFileDescriptor;import java.io.File;
public class P extends ContentProvider{
 public boolean onCreate(){return true;} public Cursor query(Uri u,String[] a,String b,String[] c,String d){return null;}
 public String getType(Uri u){return "video/x-matroska";} public Uri insert(Uri u,ContentValues v){return null;} public int delete(Uri u,String a,String[] b){return 0;} public int update(Uri u,ContentValues v,String a,String[] b){return 0;}
 public ParcelFileDescriptor openFile(Uri u,String m)throws java.io.FileNotFoundException{String p=u.getPath();if(p.startsWith("/id/"))p=new String(android.util.Base64.decode(u.getLastPathSegment(),android.util.Base64.URL_SAFE));return ParcelFileDescriptor.open(new File(p),ParcelFileDescriptor.MODE_READ_ONLY);}
}
