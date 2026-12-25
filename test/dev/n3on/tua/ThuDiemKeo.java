package dev.n3on.tua;

import java.util.Random;

/** Ngón tay chạy bất kỳ: hình luôn nằm giữa khung đang hiện và ngón tay, và khi tay dừng thì tới đúng khung. */
public final class ThuDiemKeo {
  public static void main(String[] a) {
    int sai = 0; long buocMax = 0;
    for (int hat = 0; hat < 20000; hat++) {
      Random r = new Random(hat);
      long dai = 60_000 + r.nextInt(7_000_000), gop = 200 + r.nextInt(12_000), le = r.nextInt(3) == 0 ? r.nextInt(120) : 0;
      DiemKeo.Khoa k = new DiemKeo.Khoa() {
        @Override public long truoc(long t) { return t < le ? le : le + (t - le) / gop * gop; }
        @Override public long sau(long t) { long x = truoc(t); return x >= t ? x : Math.min(dai, x + gop); }
      };
      DiemKeo d = new DiemKeo();
      float that = (float) Math.pow(10, -2.7 + r.nextFloat() * 2.4);
      long hien = r.nextInt((int) dai), tay = hien;
      for (int i = 0; i < 40; i++) {
        tay = Math.max(0, Math.min(dai, tay + (long) (r.nextGaussian() * (r.nextBoolean() ? 500 : 60_000))));
        long t = d.tiep(hien, tay, k);
        if (t < Math.min(hien, tay) || t > Math.max(hien, tay) || t == hien && tay != hien) { sai++; if (sai < 6) System.out.println("SAI hien " + hien + " tay " + tay + " -> " + t + " gop " + gop); }
        d.daToi(hien, t, (long) (10 + that * Math.max(0, t > hien && k.truoc(t) <= hien ? t - hien : t - k.truoc(t))), k);
        hien = t;
      }
      int n = 0;
      while (hien != tay && n < 5000) { long t = d.tiep(hien, tay, k); d.daToi(hien, t, 20, k); hien = t; n++; }
      buocMax = Math.max(buocMax, n);
      if (hien != tay) sai++;
    }
    System.out.println((sai == 0 ? "DIEM KEO DUNG" : "DIEM KEO SAI " + sai) + ", nhieu nhat " + buocMax + " buoc de toi noi");
  }
}
