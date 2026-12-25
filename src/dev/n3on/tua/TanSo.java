package dev.n3on.tua;

import android.app.Activity;
import android.view.Display;
import android.view.WindowManager;
import java.util.ArrayList;
import java.util.List;

/**
 * Chọn tần số quét màn hình. Đang xem yên thì theo số khung của video để đỡ tốn pin, có tay chạm thì lên 120 Hz cho mượt.
 * Chỉ dùng các mức mà màn hình đổi qua lại được không chớp.
 */
final class TanSo {
  static final int THEO_VIDEO = 0, CAO_NHAT = 1, MAY_CHON = 2;
  private final Activity a;
  private final List<Display.Mode> muc = new ArrayList<>();
  private Display.Mode cao;
  private boolean arr;
  private int dang; // mode đang xin, 0 là không xin

  TanSo(Activity a) {
    this.a = a;
    Display m = a.getDisplay();
    if (m == null) return;
    Display.Mode nay = m.getMode();
    cao = nay;
    float[] em = nay.getAlternativeRefreshRates();
    for (Display.Mode k : m.getSupportedModes()) {
      if (k.getPhysicalWidth() != nay.getPhysicalWidth() || k.getPhysicalHeight() != nay.getPhysicalHeight()) continue;
      // Trên 120 Hz cũng lấy mức 120 vì 24, 30, 60 đều chia hết.
      if (Math.abs(k.getRefreshRate() - 120) < Math.abs(cao.getRefreshRate() - 120)) cao = k;
      boolean duoc = k.getModeId() == nay.getModeId();
      for (float f : em) duoc |= Math.abs(f - k.getRefreshRate()) < .01f;
      if (duoc) muc.add(k);
    }
    arr = android.os.Build.VERSION.SDK_INT >= 36 && m.hasArrSupport();
    HinhRenderer.hz = cao.getRefreshRate();
  }

  /** Mức thấp nhất là bội số của fps, 0 nếu không có. Tách riêng để thử được trên máy tính. */
  static float hop(float[] hz, float fps) {
    float tot = 0;
    for (float h : hz) {
      float k = h / fps;
      int n = Math.round(k);
      if (n >= 1 && Math.abs(k - n) < .004f * n && (tot == 0 || h < tot)) tot = h;
    }
    return tot;
  }

  /** fps: số khung mỗi giây thật sự hiện ra (đã nhân tốc độ), 0 là chưa rõ hoặc thay đổi liên tục. */
  void dat(int kieu, boolean cham, boolean chay, float fps) {
    if (cao == null) return;
    int xin = 0;
    if (kieu == CAO_NHAT || kieu == THEO_VIDEO && (cham || chay && fps <= 0)) xin = cao.getModeId();
    else if (kieu == THEO_VIDEO && chay && !arr) {
      float[] hz = new float[muc.size()];
      for (int i = 0; i < hz.length; i++) hz[i] = muc.get(i).getRefreshRate();
      float h = hop(hz, fps);
      // Mức hợp mà cao (24 khung trên màn 60/120) thì để hệ thống tự chọn theo số khung bộ phát đã báo, màn hình còn hạ được tiếp.
      if (h > 0 && h < 61) for (Display.Mode k : muc) if (k.getRefreshRate() == h) xin = k.getModeId();
    }
    if (xin == dang) return;
    dang = xin;
    WindowManager.LayoutParams p = a.getWindow().getAttributes();
    p.preferredDisplayModeId = xin;
    a.getWindow().setAttributes(p);
  }

  /** Các mức màn hình có, để xem trong Thông tin. */
  String ds() {
    java.util.TreeSet<Integer> t = new java.util.TreeSet<>();
    for (Display.Mode k : muc) t.add(Math.round(k.getRefreshRate()));
    StringBuilder b = new StringBuilder();
    for (int x : t) b.append(b.length() > 0 ? ", " : "").append(x);
    return b + " Hz" + (arr ? ", tự hạ theo hình" : "");
  }
}
