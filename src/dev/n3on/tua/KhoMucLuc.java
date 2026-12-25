package dev.n3on.tua;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Giữ mục lục (hộp moov) của các video mp4 trên điện thoại. Nhiều phim trên Jellyfin có mục lục 5 tới 20 MB,
 * phải tải xong mới chiếu được khung hình đầu. Giữ lại thì mở lần sau không phải tải, và tải sẵn được cho video kế.
 *
 * Mỗi tệp: tổng dung lượng video, chỗ đầu và độ dài mục lục, dấu nhận biết phiên bản, rồi đoạn đầu video và mục lục.
 */
final class KhoMucLuc {
  /** Một kết nối tới máy chủ. */
  interface Mang {
    /** Mở từ vị trí tu, dai < 0 là tới hết. */
    void mo(long tu, long dai) throws IOException;
    int doc(byte[] b, int o, int n) throws IOException;
    /** Dung lượng cả tệp theo máy chủ, -1 nếu máy chủ không cho đọc từng đoạn. */
    long tong();
    /** Dấu nhận biết phiên bản của tệp (ngày sửa, ETag). */
    String dau();
    void dong();
  }

  /** Tệp trên máy chủ đã đổi so với mục lục đang giữ. Media3 không tự thử lại với loại lỗi này. */
  static final class DaDoi extends FileNotFoundException {
    DaDoi() { super("tep tren may chu da doi"); }
  }

  static final int DAU = 64 << 10;
  static final long TRAN_MUC_LUC = 64L << 20;

  private final File thuMuc;
  private final long tran;
  private final Set<String> dangTai = ConcurrentHashMap.newKeySet();

  KhoMucLuc(File thuMuc, long tran) { this.thuMuc = thuMuc; this.tran = tran; thuMuc.mkdirs(); }

  /** Phần đã giữ của một video. Nhớ gọi dong(). */
  static final class Ban {
    final RandomAccessFile f;
    final long tong, tu, dai, goc;
    final int dau;
    final String phienBan;

    Ban(RandomAccessFile f) throws IOException {
      this.f = f;
      if (f.readInt() != 0x54554133) throw new IOException("sai dinh dang");
      tong = f.readLong();
      dau = f.readInt();
      tu = f.readLong();
      dai = f.readLong();
      phienBan = f.readUTF();
      goc = f.getFilePointer();
      if (f.length() != goc + dau + dai) throw new IOException("thieu du lieu");
    }

    /** Còn bao nhiêu byte liền mạch có sẵn từ vị trí này. */
    long co(long v) { return v >= tu && v < tu + dai ? tu + dai - v : v < dau ? dau - v : 0; }

    int doc(long v, byte[] b, int o, int n) throws IOException {
      f.seek(v >= tu && v < tu + dai ? goc + dau + v - tu : goc + v);
      return f.read(b, o, (int) Math.min(n, co(v)));
    }

    void dong() { try { f.close(); } catch (IOException e) { /* chỉ là đóng tệp */ } }
  }

  private File tep(String khoa) {
    try {
      byte[] h = MessageDigest.getInstance("SHA-256").digest(khoa.getBytes(StandardCharsets.UTF_8));
      StringBuilder b = new StringBuilder();
      for (int i = 0; i < 16; i++) b.append(String.format(Locale.ROOT, "%02x", h[i]));
      return new File(thuMuc, b.toString());
    } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
  }

  Ban lay(String khoa) {
    File t = tep(khoa);
    if (!t.exists()) return null;
    RandomAccessFile f = null;
    try {
      f = new RandomAccessFile(t, "r");
      Ban b = new Ban(f);
      t.setLastModified(System.currentTimeMillis());
      return b;
    } catch (IOException e) {
      if (f != null) try { f.close(); } catch (IOException x) { /* tệp hỏng, xoá bên dưới */ }
      t.delete();
      return null;
    }
  }

  void xoa(String khoa) { tep(khoa).delete(); }

  private static void docDu(Mang m, byte[] b, int n) throws IOException {
    for (int o = 0; o < n; ) {
      int k = m.doc(b, o, n - o);
      if (k < 0) throw new IOException("thieu du lieu");
      o += k;
    }
  }

  private static long so(byte[] b, int o, int n) {
    long v = 0;
    for (int i = 0; i < n; i++) v = v << 8 | b[o + i] & 0xFF;
    return v;
  }

  /** Tải đoạn đầu và mục lục về. Trả về false nếu máy chủ không hợp hoặc đang có luồng khác tải. */
  boolean nap(String khoa, Mang m) throws IOException {
    if (!dangTai.add(khoa)) return false;
    File tam = null;
    try {
      m.mo(0, DAU);
      long tong = m.tong();
      String pb = m.dau();
      if (tong <= 0) return false;
      byte[] dau = new byte[(int) Math.min(DAU, tong)];
      docDu(m, dau, dau.length);
      m.dong();
      long tu = 0, dai = 0;
      boolean mp4 = dau.length > 16 && new String(dau, 4, 4, StandardCharsets.ISO_8859_1).equals("ftyp");
      byte[] h = new byte[16];
      for (long v = 0; mp4 && v + 16 <= tong; ) {
        if (v + 16 <= dau.length) System.arraycopy(dau, (int) v, h, 0, 16);
        else { m.mo(v, 16); docDu(m, h, 16); m.dong(); }
        long co = so(h, 0, 4);
        if (co == 1) co = so(h, 8, 8); else if (co == 0) co = tong - v;
        if (co < 8 || v + co > tong) break;
        if (new String(h, 4, 4, StandardCharsets.ISO_8859_1).equals("moov")) { tu = v; dai = co; break; }
        v += co;
      }
      if (dai > TRAN_MUC_LUC) return false;
      tam = File.createTempFile("tai", null, thuMuc);
      try (RandomAccessFile f = new RandomAccessFile(tam, "rw")) {
        f.writeInt(0x54554133);
        f.writeLong(tong);
        f.writeInt(dau.length);
        f.writeLong(tu);
        f.writeLong(dai);
        f.writeUTF(pb);
        f.write(dau);
        if (dai > 0) {
          m.mo(tu, dai);
          byte[] b = new byte[256 << 10];
          for (long con = dai; con > 0; ) {
            int k = m.doc(b, 0, (int) Math.min(b.length, con));
            if (k < 0) throw new IOException("thieu du lieu");
            f.write(b, 0, k);
            con -= k;
          }
        }
      }
      File t = tep(khoa);
      t.delete();
      if (!tam.renameTo(t)) return false;
      tam = null;
      don(t);
      return true;
    } finally {
      m.dong();
      if (tam != null) tam.delete();
      dangTai.remove(khoa);
    }
  }

  /** Bỏ các mục lục lâu không dùng khi vượt mức. */
  private synchronized void don(File giu) {
    File[] a = thuMuc.listFiles();
    if (a == null) return;
    long[] luc = new long[a.length];
    long tong = 0;
    for (int i = 0; i < a.length; i++) { luc[i] = a[i].lastModified(); tong += a[i].length(); }
    Integer[] tt = new Integer[a.length];
    for (int i = 0; i < tt.length; i++) tt[i] = i;
    Arrays.sort(tt, (x, y) -> Long.compare(luc[x], luc[y]));
    for (int i : tt) {
      if (tong <= tran) break;
      if (a[i].equals(giu) || a[i].getName().startsWith("tai") && System.currentTimeMillis() - luc[i] < 600_000) continue;
      tong -= a[i].length();
      a[i].delete();
    }
  }

  // ---------- Đọc video, chỗ nào có sẵn thì lấy tại máy ----------

  final class Luong {
    private final String khoa;
    private final Mang m;
    private Ban b;
    private long v, het;
    private boolean noi;

    Luong(String khoa, Mang m) { this.khoa = khoa; this.m = m; }

    /** Mở từ vị trí tu, dai < 0 là tới hết. Trả về số byte sẽ đọc được, -1 nếu chưa rõ. */
    long mo(long tu, long dai) throws IOException {
      dong();
      v = tu;
      b = lay(khoa);
      if (b == null && tu == 0) {
        try { if (nap(khoa, m)) b = lay(khoa); }
        catch (IOException e) {
          for (Throwable t = e; t != null; t = t.getCause())
            if (t instanceof java.io.InterruptedIOException && !(t instanceof java.net.SocketTimeoutException)) throw e; // đang bị huỷ
          b = null;
        } // máy chủ lạ thì mở như bình thường
      }
      if (b != null && b.co(tu) > 0) {
        het = dai >= 0 ? Math.min(b.tong, tu + dai) : b.tong;
        return het - tu;
      }
      noiMang(dai);
      het = dai >= 0 ? tu + dai : m.tong() > 0 ? m.tong() : -1;
      return het < 0 ? -1 : het - tu;
    }

    private void noiMang(long dai) throws IOException {
      m.mo(v, dai);
      noi = true;
      if (b != null && m.tong() > 0 && (m.tong() != b.tong || !m.dau().equals(b.phienBan))) {
        dong();
        xoa(khoa);
        throw new DaDoi();
      }
    }

    int doc(byte[] d, int o, int n) throws IOException {
      if (n == 0) return 0;
      if (het >= 0 && v >= het) return -1;
      if (het >= 0) n = (int) Math.min(n, het - v);
      int k;
      if (!noi && b != null && b.co(v) > 0) k = b.doc(v, d, o, n);
      else {
        if (!noi) noiMang(het < 0 ? -1 : het - v);
        k = m.doc(d, o, n);
      }
      if (k > 0) v += k;
      return k;
    }

    void dong() {
      if (b != null) b.dong();
      b = null;
      if (noi) m.dong();
      noi = false;
    }
  }
}
