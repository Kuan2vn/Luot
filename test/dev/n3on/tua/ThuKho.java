package dev.n3on.tua;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Random;

/** Thử kho mục lục với máy chủ thật: từng byte phải giống hệt đọc thẳng. Tham số: thư mục tạm, tệp chứa các địa chỉ. */
public final class ThuKho {
  static class Http implements KhoMucLuc.Mang {
    final String url; HttpURLConnection h; InputStream in; long tai; int lan; long tong = -1; String dau = "";
    Http(String u) { url = u; }
    public void mo(long tu, long dai) throws IOException {
      dong(); lan++;
      h = (HttpURLConnection) new URL(url).openConnection();
      h.setRequestProperty("Range", "bytes=" + tu + "-" + (dai < 0 ? "" : "" + (tu + dai - 1)));
      in = h.getInputStream();
      String r = h.getHeaderField("Content-Range");
      tong = r == null ? -1 : Long.parseLong(r.substring(r.lastIndexOf('/') + 1));
      dau = String.valueOf(h.getHeaderField("Last-Modified"));
    }
    public int doc(byte[] b, int o, int n) throws IOException { int k = in.read(b, o, n); if (k > 0) tai += k; return k; }
    public long tong() { return tong; }
    public String dau() { return dau; }
    public void dong() { if (h != null) h.disconnect(); h = null; }
  }

  static byte[] docN(KhoMucLuc.Luong l, long tu, int n) throws IOException {
    l.mo(tu, -1);
    byte[] b = new byte[n]; int o = 0;
    while (o < n) { int k = l.doc(b, o, Math.min(n - o, 30000)); if (k < 0) break; o += k; }
    l.dong();
    return Arrays.copyOf(b, o);
  }

  public static void main(String[] a) throws Exception {
    File dir = new File(a[0]);
    int sai = 0, i = 0;
    for (String u : Files.readAllLines(new File(a[1]).toPath())) {
      KhoMucLuc k = new KhoMucLuc(dir, 500L << 20);
      Http m = new Http(u), thang = new Http(u);
      long t0 = System.nanoTime();
      k.new Luong(u, m).mo(0, -1);
      double ms1 = (System.nanoTime() - t0) / 1e6; long tai1 = m.tai;
      KhoMucLuc.Ban b = k.lay(u);
      if (b == null) { System.out.println(++i + " khong giu duoc"); sai++; continue; }
      m.tai = 0; m.lan = 0; t0 = System.nanoTime();
      KhoMucLuc.Luong l = k.new Luong(u, m);
      docN(l, 0, 4096);
      if (b.dai > 0) docN(l, b.tu, (int) b.dai);
      double ms2 = (System.nanoTime() - t0) / 1e6; long tai2 = m.tai; int lan2 = m.lan;
      // So từng byte ở đầu, quanh ranh giới đoạn đầu, quanh mục lục, cuối tệp và chỗ ngẫu nhiên.
      Random r = new Random(7);
      long[] cho = {0, KhoMucLuc.DAU - 100, KhoMucLuc.DAU, Math.max(0, b.tu - 5000), b.tu, b.tu + b.dai / 2,
          Math.max(0, b.tu + b.dai - 100), b.tong - 3000, (long) (r.nextDouble() * b.tong), (long) (r.nextDouble() * b.tong)};
      int loi = 0;
      for (long c : cho) {
        if (c >= b.tong) continue;
        byte[] x = docN(l, c, 200_000);
        int n = (int) Math.min(200_000, b.tong - c);
        thang.mo(c, n);
        byte[] y = new byte[n]; int o = 0; while (o < n) { int q = thang.doc(y, o, n - o); if (q < 0) break; o += q; }
        if (!Arrays.equals(x, y)) loi++;
      }
      b.dong();
      sai += loi;
      System.out.printf("%d: muc luc %.1f MB | lan dau tai %.2f MB, %.0f ms | mo lai tai %.3f MB, %d yeu cau, %.0f ms | sai %d%n",
          ++i, b.dai / 1e6, tai1 / 1e6, ms1, tai2 / 1e6, lan2, ms2, loi);
    }
    // Tệp trên máy chủ đổi: phải báo DaDoi và bỏ bản cũ, không được phát lẫn mục lục cũ.
    String u = Files.readAllLines(new File(a[1]).toPath()).get(0);
    KhoMucLuc k = new KhoMucLuc(dir, 500L << 20);
    Http doi = new Http(u) { @Override public String dau() { return "khac"; } };
    boolean bat = false;
    try { k.new Luong(u, doi).mo(KhoMucLuc.DAU * 40L, -1); } catch (KhoMucLuc.DaDoi e) { bat = true; }
    System.out.println("tep doi: " + (bat && k.lay(u) == null ? "bat duoc" : "KHONG BAT DUOC"));
    // Vượt mức thì bỏ bản cũ nhất, giữ bản vừa tải.
    KhoMucLuc nho = new KhoMucLuc(new File(dir, "nho"), 1);
    for (String x : Files.readAllLines(new File(a[1]).toPath()).subList(0, 3)) { nho.nap(x, new Http(x)); Thread.sleep(20); }
    System.out.println("don kho: con " + new File(dir, "nho").list().length + " tep");
    System.out.println(sai == 0 && bat ? "TAT CA DUNG" : "CO LOI " + sai);
  }
}
