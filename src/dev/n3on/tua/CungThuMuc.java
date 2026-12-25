package dev.n3on.tua;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.system.Os;
import android.util.Log;
import android.icu.text.Collator;
import android.icu.text.RuleBasedCollator;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Mở một video trong máy thì tìm các video cùng thư mục, như các trình phát khác. */
final class CungThuMuc {
  static final String QUYEN = Build.VERSION.SDK_INT >= 33 ? "android.permission.READ_MEDIA_VIDEO" : "android.permission.READ_EXTERNAL_STORAGE";

  private CungThuMuc() {}

  private static final Pattern DUOI = Pattern.compile(".*\\.(mp4|m4v|mkv|webm|mov|avi|ts|m2ts|mts|flv|wmv|3gp|mpg|mpeg|vob|ogv|asf|rmvb|divx)$", Pattern.CASE_INSENSITIVE);
  private static final Pattern THE_NHO = Pattern.compile("([0-9A-F]{4}-[0-9A-F]{4}|primary):(.+)");

  /** Kể cả khi trình quản lý tệp đưa video qua máy chủ nhỏ của nó ngay trong điện thoại. */
  static boolean trongMay(Uri u) {
    if (u == null) return false;
    return "content".equals(u.getScheme()) || "file".equals(u.getScheme()) || "127.0.0.1".equals(u.getHost()) || "localhost".equals(u.getHost());
  }

  static boolean moiTep() { return Environment.isExternalStorageManager(); }

  /** Kết quả tìm. ds null là không ra; biMuc là có đường dẫn nhưng thư mục không nằm trong thư viện, cần quyền truy cập mọi tệp. */
  static final class KetQua { List<Muc> ds; boolean biMuc; }

  /** Các đường dẫn thật có thể có của video. Mỗi trình quản lý tệp gói địa chỉ một kiểu, nên thử nhiều cách. */
  static Set<String> duongDan(Context c, Uri u) {
    Set<String> r = new LinkedHashSet<>();
    if ("content".equals(u.getScheme())) {
      try (ParcelFileDescriptor p = c.getContentResolver().openFileDescriptor(u, "r")) { // chắc nhất: hỏi hệ thống tệp đang mở nằm ở đâu
        if (p != null) them(r, Os.readlink("/proc/self/fd/" + p.getFd()));
      } catch (Exception e) { Log.i("Tua", "khong mo duoc tep: " + e.getClass().getSimpleName()); }
      try (Cursor k = c.getContentResolver().query(u, new String[] {"_data"}, null, null, null)) {
        if (k != null && k.moveToFirst() && k.getColumnIndex("_data") >= 0) them(r, k.getString(k.getColumnIndex("_data")));
      } catch (RuntimeException e) { Log.i("Tua", "khong co cot duong dan"); }
    }
    String s = u.getPath();
    if (s == null) return r;
    Matcher m = THE_NHO.matcher(s);
    int i = s.indexOf("/storage/"), j = s.indexOf("/sdcard/");
    if (i >= 0) them(r, s.substring(i));
    else if (j >= 0) them(r, s.substring(j));
    else if (m.find()) them(r, "/storage/" + (m.group(1).equals("primary") ? "emulated/0" : m.group(1)) + "/" + m.group(2));
    else if (s.indexOf('/', 1) > 0) { // kiểu /ten-goc/Movies/a.mp4
      them(r, "/storage/emulated/0" + s.substring(s.indexOf('/', 1)));
      them(r, "/storage/emulated/0" + s);
    }
    return r;
  }

  private static void them(Set<String> r, String s) {
    if (s == null || !s.startsWith("/")) return;
    s = s.replaceFirst("^/mnt/(?:user|pass_through|installer|androidwritable)/\\d+/", "/storage/").replaceFirst("^/mnt/runtime/\\w+/", "/storage/")
        .replaceFirst("^/data/media/", "/storage/emulated/").replaceFirst("^(?:/storage/self/primary|/mnt/sdcard|/sdcard)/", "/storage/emulated/0/");
    if (s.startsWith("/storage/") && !s.contains("/../")) r.add(s);
  }

  /** Tệp phụ đề cùng tên với video, ví dụ phim.mkv có phim.srt hoặc phim.vi.ass. */
  static List<File> phuDeCanh(Context c, Uri u) {
    List<File> r = new ArrayList<>();
    for (String s : duongDan(c, u)) {
      File f = new File(s);
      String ten = f.getName().replaceFirst("\\.[^.]+$", "").toLowerCase(Locale.ROOT);
      File[] x = f.getParentFile() == null ? null : f.getParentFile().listFiles(t -> {
        String n = t.getName().toLowerCase(Locale.ROOT);
        return n.matches(".*\\.(srt|ass|ssa|vtt)$") && n.startsWith(ten + ".");
      });
      if (x == null || x.length == 0) continue;
      java.util.Arrays.sort(x);
      r.addAll(java.util.Arrays.asList(x));
      break;
    }
    return r;
  }

  static RuleBasedCollator thuTu() {
    RuleBasedCollator so = (RuleBasedCollator) Collator.getInstance(Locale.forLanguageTag("vi"));
    so.setNumericCollation(true); // "Tập 2" đứng trước "Tập 10"
    return so;
  }

  /** Hỏi ứng dụng gửi video: tên và cỡ tệp. Cỡ là -1 nếu không rõ. */
  static void docTep(Context c, Muc m) {
    if ("file".equals(m.uri.getScheme())) {
      java.io.File f = new java.io.File(String.valueOf(m.uri.getPath()));
      if (m.ten == null) m.ten = f.getName();
      m.datTep(f.getName(), f.length() > 0 ? f.length() : -1);
      return;
    }
    if (!"content".equals(m.uri.getScheme())) return;
    try (Cursor k = c.getContentResolver().query(m.uri, new String[] {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}, null, null, null)) {
      if (k == null || !k.moveToFirst() || k.getString(0) == null) return;
      if (m.ten == null) m.ten = k.getString(0);
      m.datTep(k.getString(0), k.isNull(1) ? -1 : k.getLong(1));
    } catch (RuntimeException e) { Log.w("Tua", "ten tep: " + e.getClass().getSimpleName()); }
  }

  /** Các video cùng thư mục, xếp theo tên. Bản thân m nằm đúng chỗ của nó trong danh sách. */
  static KetQua tim(Context c, Muc m) {
    KetQua q = new KetQua();
    Set<String> duong = duongDan(c, m.uri);
    List<Muc> a = trongKho(c, m, duong);
    if (a == null || a.size() < 2) for (String s : duong) { // thư mục ẩn hoặc máy chưa quét: đọc thẳng thư mục
      List<Muc> b = docThuMuc(m, new File(s));
      if (b != null && (a == null || b.size() > a.size())) a = b;
    }
    if (a != null) {
      RuleBasedCollator tt = thuTu();
      a.sort((x, y) -> tt.compare(String.valueOf(x.tenTep), String.valueOf(y.tenTep)));
      if (a.contains(m) && a.size() > 1) q.ds = a;
    }
    q.biMuc = q.ds == null && !duong.isEmpty() && !moiTep();
    Log.i("Tua", "cung thu muc: " + (q.ds == null ? "khong ra" : q.ds.size() + " video") + ", nguon " + m.uri.getScheme() + "://" + m.uri.getAuthority()
        + ", " + duong.size() + " duong dan, moi tep " + moiTep());
    return q;
  }

  private static List<Muc> docThuMuc(Muc m, File f) {
    File[] x = f.getParentFile() == null ? null : f.getParentFile().listFiles(t -> DUOI.matcher(t.getName()).matches() || t.getName().equals(f.getName()));
    if (x == null) return null;
    List<Muc> ds = new ArrayList<>();
    boolean co = false;
    for (File t : x) {
      boolean nay = t.getName().equals(f.getName());
      co |= nay;
      Muc v = nay ? m : new Muc(Uri.fromFile(t), t.getName());
      v.datTep(t.getName(), t.length() > 0 ? t.length() : -1);
      v.sua = t.lastModified();
      ds.add(v);
    }
    return co ? ds : null;
  }

  /** Tìm trong thư viện video của Android. */
  private static List<Muc> trongKho(Context c, Muc m, Set<String> duong) {
    Uri kho = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
    String[] cot = {"_id", "_display_name", "_size", "bucket_id", "date_modified", "duration", "date_added"};
    long id = -1;
    String thuMuc = null, duoi = m.uri.getLastPathSegment();
    if ("media".equals(m.uri.getAuthority()) && !m.uri.getPath().contains("picker") && duoi != null && duoi.matches("\\d+")) {
      try (Cursor k = c.getContentResolver().query(kho, cot, "_id=?", new String[] {duoi}, null)) {
        if (k != null && k.moveToFirst()) { id = k.getLong(0); thuMuc = k.getString(3); }
      }
    }
    for (String s : duong) {
      if (thuMuc != null) break;
      try (Cursor k = c.getContentResolver().query(kho, cot, "_data=?", new String[] {s}, null)) {
        if (k != null && k.moveToFirst()) { id = k.getLong(0); thuMuc = k.getString(3); }
      }
    }
    if (thuMuc == null && m.tenTep != null && duong.isEmpty()) { // không có đường dẫn: chỉ nhận khi đúng một tệp trùng tên và cỡ
      int so = 0;
      try (Cursor k = c.getContentResolver().query(kho, cot, "_display_name=?", new String[] {m.tenTep}, null)) {
        while (k != null && k.moveToNext()) {
          if (m.co > 0 && k.getLong(2) > 0 && k.getLong(2) != m.co) continue;
          so++;
          id = k.getLong(0);
          thuMuc = k.getString(3);
        }
      }
      if (so != 1) return null;
    }
    if (thuMuc == null) return null;
    List<Muc> ds = new ArrayList<>();
    try (Cursor k = c.getContentResolver().query(kho, cot, "bucket_id=?", new String[] {thuMuc}, null)) {
      while (k != null && k.moveToNext()) {
        Muc x = k.getLong(0) == id ? m : new Muc(ContentUris.withAppendedId(kho, k.getLong(0)), k.getString(1));
        if (x != m || m.tenTep == null) x.datTep(k.getString(1), k.isNull(2) ? -1 : k.getLong(2));
        x.daiMs = k.getLong(5);
        x.sua = k.getLong(4) * 1000;
        x.tao = k.getLong(6) * 1000;
        ds.add(x);
      }
    }
    return ds;
  }
}
