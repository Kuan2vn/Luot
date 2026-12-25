package dev.n3on.tua;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.util.Log;
import android.view.View;
import io.github.peerless2012.ass.Ass;
import io.github.peerless2012.ass.AssFrame;
import io.github.peerless2012.ass.AssRender;
import io.github.peerless2012.ass.AssTex;
import io.github.peerless2012.ass.AssTexType;
import io.github.peerless2012.ass.AssTrack;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

/** Vẽ phụ đề .ass đúng như người làm phụ đề thiết kế, bằng libass (thư viện VLC và mpv dùng). Phủ đúng lên khung hình. */
final class AssView extends View {
  private static final AssTex[] TRONG = {};
  private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
  private HandlerThread luong;
  private Handler h;
  // Chỉ dùng trong luồng vẽ.
  private Ass ass;
  private AssRender ve;
  private AssTrack chu;
  private volatile AssTex[] anh = TRONG;
  private volatile long muonMs;
  private volatile boolean chay;
  private long khungCu = Long.MIN_VALUE;
  private int phimW, phimH;
  private final Runnable veLai = this::ve;

  AssView(Context c) { super(c); }

  private static boolean daDat;

  /**
   * libass hỏi Fontconfig khi thiếu chữ. Để mặc định thì nó đọc lại toàn bộ phông của máy mỗi lần mở, mất nhiều giây.
   * Ở đây chỉ cho thấy vài phông bù chữ (Hán, Nhật, Hàn, Thái, Ả Rập, ký hiệu) và nhớ kết quả đọc.
   */
  private static synchronized void datFontconfig(Context c) {
    if (daDat) return;
    daDat = true;
    try {
      File thu = new File(c.getFilesDir(), "phong-may"), dat = new File(c.getFilesDir(), "fonts.conf");
      thu.mkdirs();
      File[] may = new File("/system/fonts").listFiles((d, n) -> n.matches("(NotoSansCJK|DroidSansFallback|NotoSansSymbols-|NotoSansThai-|NotoNaskhArabic-|NotoSansHebrew-|NotoSansDevanagari-|Roboto-Regular).*\\.(ttf|ttc|otf)"));
      for (File f : may == null ? new File[0] : may) {
        try { Os.symlink(f.getPath(), new File(thu, f.getName()).getPath()); } catch (ErrnoException e) { if (e.errno != OsConstants.EEXIST) Log.w("Tua", "phong may: " + e.getMessage()); }
      }
      Files.write(dat.toPath(), ("<?xml version=\"1.0\"?><!DOCTYPE fontconfig SYSTEM \"fonts.dtd\"><fontconfig><dir>" + thu + "</dir><cachedir>" + new File(c.getCacheDir(), "fontconfig") + "</cachedir></fontconfig>").getBytes("UTF-8"));
      Os.setenv("FONTCONFIG_FILE", dat.getPath(), true);
    } catch (IOException | ErrnoException e) { Log.w("Tua", "fontconfig: " + e.getMessage()); }
  }

  boolean dangDung() { return chay; }

  /** Phụ đề mới cùng các phông nó cần. phimW, phimH: cỡ gốc của hình. */
  void dat(byte[] ass, List<byte[]> phong, int phimW, int phimH) {
    if (luong == null) {
      luong = new HandlerThread("ass");
      luong.start();
      h = new Handler(luong.getLooper());
    }
    chay = true;
    int w = getWidth(), cao = getHeight();
    h.post(() -> {
      long t = SystemClock.elapsedRealtime();
      thaRa();
      datFontconfig(getContext());
      this.phimW = phimW;
      this.phimH = phimH;
      this.ass = new Ass();
      for (int i = 0; i < phong.size(); i++) this.ass.addFont("p" + i, phong.get(i));
      chu = this.ass.createTrack();
      chu.readBuffer(ass, 0, ass.length);
      ve = this.ass.createRender();
      ve.setTrack(chu);
      ve.setCacheLimit(0, 96); // MB ảnh chữ giữ lại
      co(w, cao);
      ve();
      Log.i("Tua", "ass: san sang sau " + (SystemClock.elapsedRealtime() - t) + " ms, " + phong.size() + " phong");
    });
  }

  /** Cỡ hình chỉ biết sau khi giải mã khung đầu. */
  void phim(int w, int cao) {
    if (chay) h.post(() -> { phimW = w; phimH = cao; co(getWidth(), getHeight()); ve(); });
  }

  void bo() {
    if (!chay) return;
    chay = false;
    h.removeCallbacks(veLai);
    h.post(this::thaRa);
    anh = TRONG;
    invalidate();
  }

  /** Đóng hẳn, khi màn hình phát bị huỷ. */
  void dong() {
    bo();
    if (luong != null) luong.quitSafely();
  }

  private void thaRa() {
    if (ve != null) ve.release();
    if (chu != null) chu.release();
    if (ass != null) ass.release();
    ve = null;
    chu = null;
    ass = null;
  }

  /** Giờ của phim lúc này, gọi từ luồng phát. Chỉ vẽ lại khi sang khung hình khác. */
  void luc(long us, float khungGiay) {
    long k = (long) Math.floor(us * (double) khungGiay / 1e6 + .01);
    if (k == khungCu) return;
    khungCu = k;
    muonMs = Math.max(0, us / 1000);
    if (!chay) return;
    if (!h.hasCallbacks(veLai)) h.post(veLai);
  }

  private void co(int w, int cao) {
    if (ve == null || w == 0 || cao == 0) return;
    if (phimW > 0) ve.setStorageSize(phimW, phimH);
    ve.setFrameSize(w, cao);
  }

  @Override protected void onSizeChanged(int w, int cao, int cw, int ch) {
    if (chay) h.post(() -> { co(w, cao); ve(); });
  }

  private void ve() {
    if (ve == null || !chay) return;
    AssFrame f = ve.renderFrame(muonMs, AssTexType.BITMAP_ALPHA);
    AssTex[] moi = f == null ? TRONG : f.getImages();
    if (moi == null || moi.length == 0 && anh.length == 0) return; // không đổi so với lần trước
    if (!chay) return;
    anh = moi;
    postInvalidateOnAnimation();
  }

  @Override protected void onDraw(Canvas c) {
    for (AssTex t : anh) {
      if (t.getBitmap() == null) continue;
      int m = t.getColor(); // RRGGBB rồi độ trong suốt
      p.setColor((255 - (m & 255)) << 24 | m >>> 8);
      c.drawBitmap(t.getBitmap(), t.getX(), t.getY(), p);
    }
  }
}
