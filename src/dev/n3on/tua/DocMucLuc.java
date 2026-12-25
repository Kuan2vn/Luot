package dev.n3on.tua;

import android.net.Uri;
import androidx.media3.common.C;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DataSpec;
import androidx.media3.datasource.TransferListener;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Nối kho mục lục vào Media3. Chỉ dùng cho video đã đăng ký; phụ đề và tệp trong máy đi thẳng. */
final class DocMucLuc implements DataSource {
  static final Set<String> CHO_PHEP = ConcurrentHashMap.newKeySet();

  private final DataSource goc;
  private final KhoMucLuc kho;
  private KhoMucLuc.Luong luong;
  private Uri uri;

  DocMucLuc(DataSource goc, KhoMucLuc kho) { this.goc = goc; this.kho = kho; }

  /** Cùng một video thì cùng khoá, dù app Jellyfin hay Tua tạo địa chỉ. */
  static String khoa(Uri u) {
    if (u == null || u.getScheme() == null || !u.getScheme().startsWith("http")) return null;
    String id = Muc.maJelly(u);
    if (id == null) return u.toString();
    if (String.valueOf(u.getPath()).toLowerCase(Locale.ROOT).contains("/subtitles/")) return null; // địa chỉ phụ đề cũng chứa mã phim
    String ms = u.getQueryParameter("mediaSourceId");
    return Jelly.gocTu(u) + "/" + id + "/" + (ms == null ? id : ms.replace("-", "").toLowerCase(Locale.ROOT));
  }

  static final class Mang implements KhoMucLuc.Mang {
    private final DataSource s;
    private final Uri u;
    private long tong = -1;
    private String dau = "";

    Mang(DataSource s, Uri u) { this.s = s; this.u = u; }

    private String dong(String ten) {
      for (Map.Entry<String, List<String>> e : s.getResponseHeaders().entrySet())
        if (ten.equalsIgnoreCase(e.getKey()) && !e.getValue().isEmpty()) return e.getValue().get(0);
      return null;
    }

    @Override public void mo(long tu, long dai) throws IOException {
      dong();
      long n = s.open(new DataSpec(u, tu, dai < 0 ? C.LENGTH_UNSET : dai));
      String r = dong("Content-Range"), etag = dong("ETag"), sua = dong("Last-Modified");
      tong = tu == 0 && dai < 0 && n != C.LENGTH_UNSET ? n : -1;
      if (r != null) try { tong = Long.parseLong(r.substring(r.lastIndexOf('/') + 1).trim()); } catch (NumberFormatException e) { tong = -1; }
      dau = etag != null ? etag : String.valueOf(sua);
    }
    @Override public int doc(byte[] b, int o, int n) throws IOException { return s.read(b, o, n); }
    @Override public long tong() { return tong; }
    @Override public String dau() { return dau; }
    @Override public void dong() { try { s.close(); } catch (IOException e) { /* chỉ là đóng kết nối */ } }
  }

  @Override public long open(DataSpec d) throws IOException {
    uri = d.uri;
    String k = khoa(d.uri);
    if (k == null || !CHO_PHEP.contains(k)) return goc.open(d);
    luong = kho.new Luong(k, new Mang(goc, d.uri));
    long n = luong.mo(d.position, d.length == C.LENGTH_UNSET ? -1 : d.length);
    return n < 0 ? C.LENGTH_UNSET : n;
  }

  @Override public int read(byte[] b, int o, int n) throws IOException { return luong != null ? luong.doc(b, o, n) : goc.read(b, o, n); }
  @Override public Uri getUri() { return luong != null ? uri : goc.getUri(); }
  @Override public Map<String, List<String>> getResponseHeaders() { return goc.getResponseHeaders(); }
  @Override public void addTransferListener(TransferListener l) { goc.addTransferListener(l); }

  @Override public void close() throws IOException {
    if (luong != null) { luong.dong(); luong = null; } else goc.close();
  }
}
