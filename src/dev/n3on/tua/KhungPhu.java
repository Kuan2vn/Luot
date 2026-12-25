package dev.n3on.tua;

import java.nio.ByteBuffer;

/** Nhận ra khung không khung nào khác cần tới (H.264, H.265): bỏ đi trước khi giải mã thì các khung còn lại vẫn đúng. */
final class KhungPhu {
  static final int H264 = 1, H265 = 2;

  /** b: một khung đầy đủ, các phần cách nhau bằng mã 00 00 01. lop: số lớp thời gian của H.265, -1 nếu không rõ. */
  static boolean la(ByteBuffer b, int kieu, int lop) {
    int p = b.position(), n = b.limit(), khong = 0;
    for (; p < n - 2; p++) {
      int x = b.get(p);
      if (x == 0) { khong++; continue; }
      boolean dau = x == 1 && khong >= 2;
      khong = 0;
      if (!dau) continue;
      int h = b.get(p + 1) & 0xff;
      if (kieu == H264) {
        int t = h & 31;
        if (t >= 1 && t <= 5) return t == 1 && (h & 0x60) == 0; // mọi mảnh của một hình đều giống nhau ở điểm này
        if (t == 7 || t == 8 || t == 13 || t == 15) return false; // kèm thông số giải mã
      } else {
        int t = h >> 1 & 63;
        if (t < 32) return t <= 14 && t % 2 == 0 && lop > 0 && (b.get(p + 2) & 7) == lop;
        if (t <= 34) return false;
      }
    }
    return false;
  }
}
