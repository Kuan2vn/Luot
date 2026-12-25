package dev.n3on.tua;

/** Thanh tiến trình phải trôi đều khi phát, lướt khi nhảy, và dính vào tay khi kéo. */
public final class ThuLuotThanh {
  static int sai;
  static void dung(boolean d, String t) { if (!d) { sai++; System.out.println("SAI " + t); } }

  public static void main(String[] a) {
    java.util.Random r = new java.util.Random(5);
    float w = 2400;
    for (long dai : new long[] {15_000, 60_000, 600_000, 7_200_000}) for (float toc : new float[] {.5f, 1, 4}) for (int hz : new int[] {24, 60, 120}) {
      LuotThanh l = new LuotThanh();
      float truoc = 0, xa = 0, lui = 0, deu = w / dai * toc * 1000 / hz;
      for (int i = 0; i < 4 * hz; i++) {
        long n = Math.round(i * 1000. / hz);
        long ms = (long) (1000 + n * toc) - r.nextInt(12); // bộ phát cập nhật khoảng 10 ms một lần
        float x = l.tinh(n, ms, toc, false, dai, w, 24);
        if (i > hz / 2) { xa = Math.max(xa, x - truoc); lui = Math.min(lui, x - truoc); }
        truoc = x;
      }
      dung(lui >= 0, "lui lai " + dai + " x" + toc + " " + hz + " Hz: " + lui);
      dung(xa < deu * 1.3f + .12f, "khong deu " + dai + " x" + toc + " " + hz + " Hz: " + xa + " / " + deu);
    }
    // Nhảy 30 giây trong video 60 giây khi đang dừng: đi qua các điểm ở giữa, không vọt quá, tới nơi trong 0,5 giây
    LuotThanh l = new LuotThanh();
    l.tinh(0, 10_000, 0, false, 60_000, w, 24);
    float x = l.tinh(3000, 40_000, 0, false, 60_000, w, 24), dau = x;
    dung(dau > 400 && dau < 700, "khung dau cua lan nhay: " + dau);
    int khung = 1;
    for (long n = 3008; l.dangLuot() && khung < 200; n += 8, khung++) { float y = l.tinh(n, 40_000, 0, false, 60_000, w, 24); dung(y >= x && y <= 1600.01f, "nhay vot " + y); x = y; }
    dung(Math.abs(x - 1600) < .01f && khung < 63, "nhay toi " + x + " sau " + khung + " khung");
    // Kéo thì đúng chỗ ngón tay; hiện lại thì đứng ngay vào chỗ
    dung(l.tinh(5000, 12_345, 0, true, 60_000, w, 24) == w * 12_345f / 60_000, "keo lech");
    l.datNgay();
    dung(l.tinh(9000, 50_000, 1, false, 60_000, w, 24) == 2000 && !l.dangLuot(), "hien lai con luot");
    dung(l.tinh(9010, 50_000, 1, false, 0, w, 24) >= 0, "chua biet dai");
    System.out.println("ThuLuotThanh sai " + sai + ", nhay xong sau " + khung + " khung");
  }
}
