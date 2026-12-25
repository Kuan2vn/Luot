package dev.n3on.tua;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** So với cách tìm vét cạn, gồm câu chồng nhau, câu không ghi giờ kết thúc và thứ tự lộn xộn. */
public final class ThuKhoLoi {
  public static void main(String[] a) {
    int sai = 0, lan = 0;
    for (int hat = 0; hat < 400; hat++) {
      Random r = new Random(hat);
      int n = r.nextInt(60);
      List<long[]> ds = new ArrayList<>();
      List<Integer> nd = new ArrayList<>();
      for (int i = 0; i < n; i++) { long t = r.nextInt(2000); ds.add(new long[] {t, r.nextInt(8) == 0 ? KhoLoi.CHUA_RO : t + 1 + r.nextInt(r.nextInt(5) == 0 ? 900 : 40)}); nd.add(i); }
      KhoLoi<Integer> k = new KhoLoi<>(ds, nd);
      long truoc = -1; java.util.Set<Integer> tapTruoc = null;
      for (long t = -5; t < 2100; t++) {
        java.util.Set<Integer> dung = new java.util.HashSet<>();
        for (int i = 0; i < n; i++) {
          long d = ds.get(i)[1];
          if (d == KhoLoi.CHUA_RO) { d = Long.MAX_VALUE; for (long[] y : ds) if (y[0] > ds.get(i)[0]) d = Math.min(d, y[0]); if (d == Long.MAX_VALUE) d = ds.get(i)[0] + 5_000_000; }
          if (ds.get(i)[0] <= t && t < d) dung.add(i);
        }
        java.util.Set<Integer> co = new java.util.HashSet<>(k.luc(t));
        long dau = k.dau(t);
        lan++;
        if (!co.equals(dung) || (dau == 0) != dung.isEmpty() || tapTruoc != null && (dau == truoc) != dung.equals(tapTruoc)) sai++;
        truoc = dau; tapTruoc = dung;
      }
    }
    System.out.println(sai == 0 ? "KHO LOI DUNG " + lan : "KHO LOI SAI " + sai + "/" + lan);
  }
}
