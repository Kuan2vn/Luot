package dev.n3on.tua;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.util.Log;
import android.view.PixelCopy;
import android.view.SurfaceView;

/**
 * Chép hình phim đang chiếu ra một ảnh nhỏ để kiểu Kính lỏng làm mờ và bẻ cong phần nằm sau các nút.
 * Hình phim do Android ghép riêng nên view thường không nhìn thấy; PixelCopy là cách chính thức để lấy lại.
 * Chỉ chạy khi có kính đang hiện, ở luồng riêng, mỗi lần một ảnh khoảng 1/6 màn hình.
 */
final class ChupPhim {
  private static final int NHO = 6;
  private final SurfaceView hinh;
  private final Handler ui = new Handler(Looper.getMainLooper());
  private HandlerThread luong;
  private Handler h;
  private volatile long nhip; // ms giữa hai lần chép, 0 là nghỉ
  private Bitmap chep;
  private final Bitmap[][] kho = new Bitmap[3][];
  private int luot, hong;
  private final int[] cho = new int[2];
  private int[] a, b;

  ChupPhim(SurfaceView hinh) { this.hinh = hinh; }

  /** ms giữa hai lần chép; 0 là thôi. */
  void chay(long ms) {
    if (ms == nhip) return;
    boolean nghi = nhip == 0;
    nhip = ms;
    if (ms == 0) return;
    if (luong == null) { luong = new HandlerThread("kinh", android.os.Process.THREAD_PRIORITY_DISPLAY); luong.start(); h = new Handler(luong.getLooper()); }
    h.removeCallbacks(mot);
    if (nghi) h.post(mot); else h.postDelayed(mot, ms);
  }

  void dong() {
    nhip = 0;
    if (luong != null) luong.quitSafely();
    luong = null;
    Khoi.phim = null;
  }

  private final Runnable mot = this::chepMot;

  private void chepMot() {
    long ms = nhip;
    int W = hinh.getWidth(), H = hinh.getHeight();
    if (ms == 0) return;
    if (W < 16 || H < 16 || !hinh.getHolder().getSurface().isValid()) { hen(120); return; }
    int w = Math.max(16, W / NHO), k = Math.max(16, H / NHO);
    if (W > 6000 || H > 6000) { w = 480; k = Math.max(16, 480 * H / W); } // đang phóng to hình
    if (chep == null || chep.getWidth() != w || chep.getHeight() != k) { chep = Bitmap.createBitmap(w, k, Bitmap.Config.ARGB_8888); java.util.Arrays.fill(kho, null); }
    try {
      PixelCopy.request(hinh, (Rect) null, chep, kq -> {
        if (kq == PixelCopy.SUCCESS) { hong = 0; dua(); hen(ms); }
        else { if (hong++ == 0) Log.i("Tua", "kinh: khong chep duoc hinh, ma " + kq); hen(Math.min(2000, 150L * hong)); }
      }, h);
    } catch (IllegalArgumentException e) { hen(150); } // mặt vẽ vừa bị thu hồi
  }

  private void hen(long ms) { if (nhip > 0 && h != null) { h.removeCallbacks(mot); h.postDelayed(mot, ms); } }

  /** Làm bản nhoè, rồi đưa cho luồng vẽ. Ba bộ ảnh xoay vòng để không ghi vào ảnh đang được vẽ. */
  private void dua() {
    int w = chep.getWidth(), k = chep.getHeight(), w2 = w / 2, k2 = k / 2;
    luot = (luot + 1) % kho.length;
    if (kho[luot] == null) kho[luot] = new Bitmap[] {Bitmap.createBitmap(w, k, Bitmap.Config.ARGB_8888), Bitmap.createBitmap(w2, k2, Bitmap.Config.ARGB_8888)};
    Bitmap ro = kho[luot][0], mo = kho[luot][1];
    if (a == null || a.length < w * k) { a = new int[w * k]; b = new int[w * k]; }
    chep.getPixels(a, 0, w, 0, 0, w, k);
    ro.setPixels(a, 0, w, 0, 0, w, k);
    for (int y = 0; y < k2; y++) for (int x = 0; x < w2; x++) {
      int i = 2 * y * w + 2 * x, c0 = a[i], c1 = a[i + 1], c2 = a[i + w], c3 = a[i + w + 1];
      b[y * w2 + x] = 0xFF000000 | ((c0 & 0xFF00FF) + (c1 & 0xFF00FF) + (c2 & 0xFF00FF) + (c3 & 0xFF00FF) >>> 2 & 0xFF00FF) | ((c0 & 0xFF00) + (c1 & 0xFF00) + (c2 & 0xFF00) + (c3 & 0xFF00) >>> 2 & 0xFF00);
    }
    int r = Math.max(2, w2 / 60);
    for (int l = 0; l < 2; l++) { NhoeHop.ngang(b, a, w2, k2, r); NhoeHop.ngang(a, b, k2, w2, r); }
    mo.setPixels(b, 0, w2, 0, 0, w2, k2);
    Khoi.Phim p = new Khoi.Phim(ro, mo); // tạo mới mỗi khung để Android nhận ra ảnh đã đổi
    ui.post(() -> {
      if (nhip == 0) return;
      hinh.getLocationInWindow(cho);
      p.x = cho[0]; p.y = cho[1]; p.w = hinh.getWidth(); p.h = hinh.getHeight();
      Khoi.phim = p;
      Khoi.veLai();
    });
  }
}
