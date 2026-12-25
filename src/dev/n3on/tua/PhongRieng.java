package dev.n3on.tua;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Phông người dùng tự thêm cho phụ đề .ass, như các bộ Việt hoá không có trên Google Fonts.
 * Mục lục muc.txt: mỗi dòng là tên tệp rồi mọi tên của phông, cách nhau bằng tab.
 */
final class PhongRieng {
  private static final int LON_NHAT = 24 << 20;
  private static final Object KHOA = new Object();
  private final File cho, muc;

  PhongRieng(File cho) { this.cho = cho; muc = new File(cho, "muc.txt"); }

  private List<String> dong() {
    synchronized (KHOA) {
      try { return muc.exists() ? Files.readAllLines(muc.toPath(), StandardCharsets.UTF_8) : List.of(); } catch (IOException e) { return List.of(); }
    }
  }

  int so() { return dong().size(); }

  /** Các tệp phông mang tên này (thường, đậm, nghiêng). ten: chữ thường. */
  List<byte[]> tim(String ten) {
    List<byte[]> r = new ArrayList<>();
    for (String s : dong()) {
      String[] x = s.split("\t");
      for (int i = 1; i < x.length; i++) if (x[i].equals(ten)) {
        try { r.add(Files.readAllBytes(new File(cho, x[0]).toPath())); } catch (IOException e) { /* tệp đã mất thì coi như không có */ }
        break;
      }
    }
    return r;
  }

  /** Nhận một tệp phông hoặc một ZIP chứa phông. Trả về số phông đọc được, kể cả phông đã có từ trước. */
  int them(InputStream vao) throws IOException {
    BufferedInputStream in = new BufferedInputStream(vao);
    in.mark(4);
    boolean zip = in.read() == 'P' && in.read() == 'K';
    in.reset();
    int n = 0;
    if (!zip) return mot(doc(in)) ? 1 : 0;
    ZipInputStream z = new ZipInputStream(in, StandardCharsets.ISO_8859_1); // tên trong ZIP không dùng tới, đọc kiểu này thì không bao giờ lỗi
    for (ZipEntry e; (e = z.getNextEntry()) != null; ) if (!e.isDirectory() && e.getName().toLowerCase(java.util.Locale.ROOT).matches(".*\\.(ttf|otf|ttc)") && mot(doc(z))) n++;
    return n;
  }

  private static byte[] doc(InputStream in) throws IOException {
    ByteArrayOutputStream o = new ByteArrayOutputStream();
    byte[] b = new byte[65536];
    for (int n; (n = in.read(b)) > 0; ) { if (o.size() + n > LON_NHAT) return new byte[0]; o.write(b, 0, n); }
    return o.toByteArray();
  }

  private boolean mot(byte[] b) throws IOException {
    PhongTep p = PhongTep.doc(b);
    if (p == null) return false;
    String tep;
    try { tep = new BigInteger(1, MessageDigest.getInstance("SHA-1").digest(b)).toString(36); } catch (NoSuchAlgorithmException e) { throw new IOException(e); }
    StringBuilder s = new StringBuilder(tep);
    for (String t : p.ten) s.append('\t').append(t.replaceAll("\\p{Cntrl}", " "));
    synchronized (KHOA) {
      cho.mkdirs();
      for (String x : dong()) if (x.startsWith(tep + "\t")) return true;
      Files.write(new File(cho, tep).toPath(), b);
      Files.write(muc.toPath(), s.append('\n').toString().getBytes(StandardCharsets.UTF_8), java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
    }
    return true;
  }

  void xoa() {
    synchronized (KHOA) {
      muc.delete();
      File[] f = cho.listFiles();
      if (f != null) for (File x : f) x.delete();
    }
  }
}
