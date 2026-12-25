package dev.n3on.tua;

/**
 * Chỗ của đầu thanh tiến trình ở từng khung hình, theo cách của Cone: khi phát thì chạy theo đồng hồ riêng nên trôi đều,
 * khi nhảy thì lướt tới chỗ mới, khi kéo thì dính vào ngón tay.
 */
final class LuotThanh {
  private double gio;
  private float x, dichCu;
  private long luc;
  private boolean moi = true, luot;

  /** Lần vẽ tới đứng ngay vào chỗ, không lướt: thanh vừa hiện ra hoặc vừa sang video khác. */
  void datNgay() { moi = true; }

  /** Còn đang lướt tới đích, cần vẽ tiếp khung sau. */
  boolean dangLuot() { return luot; }

  /**
   * n: giờ của khung hình (ms), ms: vị trí bộ phát báo, toc: tốc độ phát (0 là đang dừng), w: bề ngang thanh (px), buoc: nhích dưới mức này là trôi bình thường (px).
   * Trả về khoảng cách từ đầu thanh (px).
   */
  float tinh(long n, long ms, float toc, boolean keo, long dai, float w, float buoc) {
    double p = gio + (n - luc) * (double) toc, lech = ms - p;
    // Vị trí bộ phát báo có rung vài ms; kéo đồng hồ về dần thay vì giật theo.
    gio = moi || keo || toc == 0 || Math.abs(lech) > 260 * Math.max(1, toc) ? ms : p + lech * (1 - Math.exp((luc - n) / 250.));
    float dich = dai <= 0 ? 0 : (float) (w * Math.max(0, Math.min(1, gio / dai)));
    if (moi || keo) { x = dich; luot = false; }
    else {
      if (Math.abs(dich - dichCu) < buoc) x += dich - dichCu;
      float con = dich - x;
      // Khung đầu của một lần lướt: thanh vừa đứng yên nên khoảng cách với lần vẽ trước không nói lên điều gì.
      long dt = luot ? Math.min(50, n - luc) : 8;
      luot = Math.abs(con) > 1;
      x = luot ? x + con * (float) (1 - Math.exp(-dt / 60.)) : dich;
    }
    moi = false;
    dichCu = dich;
    luc = n;
    return x;
  }
}
