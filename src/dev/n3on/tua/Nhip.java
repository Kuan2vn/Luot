package dev.n3on.tua;

import java.util.Arrays;

/** Đếm hình hiện ra trong lần kéo tua gần nhất, để biết kéo có mượt không. */
final class Nhip {
  private final int[] cach = new int[2000];
  private int n;
  private long truoc, dau;

  void batDau(long luc) { n = 0; dau = truoc = luc; }

  void hinh(long luc) {
    if (n < cach.length) cach[n++] = (int) (luc - truoc);
    truoc = luc;
  }

  boolean co() { return n > 2 && truoc > dau; }

  /** Hình mỗi giây, tính từ lúc bắt đầu kéo tới hình cuối cùng. */
  int moiGiay() { return co() ? (int) (n * 1000L / (truoc - dau)) : 0; }

  int chamNhat() {
    int m = 0;
    for (int i = 0; i < n; i++) m = Math.max(m, cach[i]);
    return m;
  }

  @Override public String toString() {
    int[] c = Arrays.copyOf(cach, n);
    Arrays.sort(c);
    return n + " hinh, " + moiGiay() + " hinh/giay, giua " + (n == 0 ? 0 : c[n / 2]) + " ms, cham nhat " + chamNhat() + " ms";
  }
}
