package dev.n3on.tua;

/** Làm nhoè kiểu hộp trượt, đủ nhanh để chạy bằng CPU trên ảnh nhỏ. */
final class NhoeHop {
  /** Nhoè từng hàng của vao (w x h) và ghi ra đã xoay (h x w), nên gọi hai lần là nhoè cả hai chiều. */
  static void ngang(int[] vao, int[] ra, int w, int h, int r) {
    int n = 2 * r + 1;
    for (int y = 0; y < h; y++) {
      int o = y * w, R = 0, G = 0, B = 0;
      for (int i = -r; i <= r; i++) { int c = vao[o + Math.max(0, Math.min(w - 1, i))]; R += c >> 16 & 255; G += c >> 8 & 255; B += c & 255; }
      for (int x = 0; x < w; x++) {
        ra[x * h + y] = 0xFF000000 | R / n << 16 | G / n << 8 | B / n;
        int c = vao[o + Math.min(w - 1, x + r + 1)], b = vao[o + Math.max(0, x - r)];
        R += (c >> 16 & 255) - (b >> 16 & 255); G += (c >> 8 & 255) - (b >> 8 & 255); B += (c & 255) - (b & 255);
      }
    }
  }
}
