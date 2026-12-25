package dev.n3on.tua;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Đọc tên và bảng ký tự của một tệp phông TTF, OTF hoặc TTC. */
final class PhongTep {
  final byte[] b;
  /** Mọi tên mà phụ đề có thể dùng để gọi phông này, chữ thường. */
  final Set<String> ten = new HashSet<>();
  /** Tên họ phông, để ghi vào phụ đề khi dùng phông này thay phông khác. */
  String ho;
  private int bang = -1, kieu;

  private PhongTep(byte[] b) { this.b = b; }

  /** null nếu không phải phông chữ đọc được. */
  static PhongTep doc(byte[] b) {
    try {
      PhongTep p = new PhongTep(b);
      int k = p.i32(0);
      if (k == 0x74746366) { int n = p.i32(8); for (int i = 0; i < n && i < 64; i++) p.mot(p.i32(12 + 4 * i)); }
      else if (k == 0x00010000 || k == 0x4F54544F || k == 0x74727565) p.mot(0);
      return p.ho == null ? null : p;
    } catch (IndexOutOfBoundsException e) { return null; }
  }

  private int u8(int i) { return b[i] & 255; }
  private int u16(int i) { return u8(i) << 8 | u8(i + 1); }
  private int i32(int i) { return u16(i) << 16 | u16(i + 2); }

  private void mot(int dau) {
    int n = u16(dau + 4);
    for (int i = 0; i < n; i++) {
      int r = dau + 12 + 16 * i, o = i32(r + 8);
      if (i32(r) == 0x6E616D65) docTen(o);
      else if (i32(r) == 0x636D6170 && bang < 0) docBang(o);
    }
  }

  private void docTen(int o) {
    int n = u16(o + 2), chu = o + u16(o + 4);
    String anh = null, khac = null;
    for (int i = 0; i < n; i++) {
      int r = o + 6 + 12 * i, nen = u16(r), tieng = u16(r + 4), ma = u16(r + 6);
      if (ma != 1 && ma != 4 && ma != 6 && ma != 16) continue;
      String s = new String(b, chu + u16(r + 10), u16(r + 8), nen == 1 ? StandardCharsets.ISO_8859_1 : StandardCharsets.UTF_16BE).trim();
      if (s.isEmpty()) continue;
      ten.add(s.toLowerCase(Locale.ROOT));
      if (ma == 1) { if (nen == 3 && tieng == 0x409) anh = s; else if (khac == null) khac = s; }
    }
    if (ho == null) ho = anh != null ? anh : khac;
  }

  private void docBang(int o) {
    int n = u16(o + 2);
    for (int i = 0; i < n; i++) {
      int p = u16(o + 4 + 8 * i), c = o + i32(o + 8 + 8 * i), f = u16(c);
      if (p != 0 && p != 3 || f != 4 && f != 12 || bang >= 0 && f <= kieu) continue;
      bang = c;
      kieu = f;
    }
  }

  /** Phông có hình cho ký tự này không. */
  boolean co(int cp) {
    if (bang < 0) return false;
    try {
      if (kieu == 12) {
        for (int i = 0, n = i32(bang + 12); i < n; i++) { int r = bang + 16 + 12 * i; if (cp >= i32(r) && cp <= i32(r + 4)) return i32(r + 8) + cp - i32(r) != 0; }
        return false;
      }
      int n2 = u16(bang + 6), het = bang + 14, dau = het + n2 + 2;
      for (int i = 0; i < n2; i += 2) {
        if (cp > u16(het + i)) continue;
        int d = u16(dau + i), lech = u16(dau + n2 + i), cho = dau + 2 * n2 + i, xa = u16(cho);
        if (cp < d) return false;
        int g = xa == 0 ? cp : u16(cho + xa + 2 * (cp - d));
        return g != 0 && (g + lech & 0xFFFF) != 0;
      }
    } catch (IndexOutOfBoundsException e) { return false; }
    return false;
  }
}
