package dev.n3on.tua;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

/** Thanh tiến trình: chạm là nhảy ngay, kéo là hình chạy theo. Kiểu Mảnh là kiểu YouTube; các kiểu khác lấy từ Cone. */
final class ThanhTua extends View {
  interface Nghe { void batDau(); void toi(long ms); void xong(); }
  /** Hỏi thẳng bộ phát ở mỗi khung hình. ms âm là chưa có gì để hỏi; tocDo 0 là đang đứng. */
  interface Nguon { long ms(); float tocDo(); boolean keo(); }
  Nguon nguon;
  private final LuotThanh luotTai = new LuotThanh(), luotDem = new LuotThanh();
  private final Runnable veTiep = this::invalidate;
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final float d;
  private final Dat dat;
  private final Vet vet = new Vet();
  private long dai, tai, dem, a = -1, b = -1;
  private long[] dau = {};
  private boolean keo, chay;
  private float to, song;
  private int kieu, dayMau;
  private float day, sang;
  private boolean dong;
  private final long moLuc = SystemClock.uptimeMillis();
  private int[] mau;
  Nghe nghe;

  ThanhTua(Context c, Dat dat) { super(c); this.dat = dat; d = getResources().getDisplayMetrics().density; doc(); }

  /** Đọc lại kiểu thanh trong cài đặt. */
  void doc() { doc(dat.so("thanhKieu", Vet.MANH)); }

  /** Đọc lại màu, độ dày, độ sáng nhưng giữ kiểu đang vẽ. */
  void docGiuKieu() { doc(kieu); }

  void doc(int k) {
    kieu = Vet.duoc() && k >= 0 && k < Vet.TEN.length ? k : Vet.MANH;
    dayMau = dat.so("thanhMau", 0);
    day = dat.le("thanhDay", 4);
    sang = dat.le("thanhSang", 80) / 100;
    dong = dat.bat("thanhDong", true);
    mau = Vet.mau(dayMau, kieu);
    invalidate();
  }

  void dat(long tai, long dem, long dai) {
    if (dai != this.dai) datNgay();
    this.tai = tai; this.dem = dem; this.dai = dai;
    invalidate();
  }

  /** Thanh vừa hiện lại: đứng ngay vào chỗ, không lướt từ chỗ cũ. */
  void datNgay() { luotTai.datNgay(); luotDem.datNgay(); }

  /** Phim đang chạy thì ánh sáng trên thanh mới chuyển động. */
  void chay(boolean c) { if (c != chay) { chay = c; invalidate(); } }

  /** Đoạn lặp A-B và các dấu trang hiện trên thanh. */
  void datMoc(long a, long b, long[] dau) { this.a = a; this.b = b; this.dau = dau; invalidate(); }

  @Override protected void onDraw(Canvas c) {
    float dich = keo ? 1 : 0;
    to += (dich - to) * .3f;
    float cho = Math.abs(dich - to) > .01f ? 0 : 1000; // bao lâu nữa (ms) phải vẽ lại
    float y = getHeight() / 2f, le = 10 * d, w = getWidth() - 2 * le, h = (1.4f + 1.6f * to) * d;
    long luc = android.view.animation.AnimationUtils.currentAnimationTimeMillis(), ms = nguon == null ? -1 : nguon.ms();
    float toc = ms < 0 ? 0 : nguon.tocDo();
    float x = le + luotTai.tinh(luc, ms < 0 ? tai : ms, toc, nguon == null || nguon.keo(), dai, w, 8 * d);
    float bd = le + luotDem.tinh(luc, dem, 0, nguon == null, dai, w, 0);
    if (luotTai.dangLuot() || luotDem.dangLuot()) cho = 0;
    // Đang phát: vẽ lại mỗi khi thanh nhích được một phần ba điểm ảnh. Video ngắn là từng khung, phim dài chỉ vài lần mỗi giây.
    else if (toc > 0 && dai > 0 && !nguon.keo()) cho = Math.min(cho, .33f * dai / (w * toc));
    if (kieu == Vet.MANH) {
      p.setColor(0x38FFFFFF); c.drawRoundRect(le, y - h, le + w, y + h, h, h, p);
      p.setColor(0x59FFFFFF); c.drawRoundRect(le, y - h, Math.max(bd, le), y + h, h, h, p);
      p.setColor(Ve.NHAN); c.drawRoundRect(le, y - h, x, y + h, h, h, p);
    } else {
      float dichSong = chay && dong && !keo ? 1 : 0;
      song += (dichSong - song) * .12f;
      if (Math.abs(dichSong - song) > .01f) cho = 0;
      else if (dichSong > 0 && Vet.dong(kieu)) cho = Math.min(cho, 12); // khoảng 60 hình/giây
      float tren = 34 * d, duoi = 22 * d, ben = 24 * d; // chỗ cho ánh sáng toả ra ngoài thanh
      c.save();
      c.translate(-ben, -tren);
      if (Vet.dong(kieu)) vet.ve(c, kieu, mau, getWidth() + 2 * ben, getHeight() + tren + duoi, y + tren, x + ben, bd + ben, le + ben, day / 2 * (1 + .6f * to), d,
          (SystemClock.uptimeMillis() - moLuc) % 3_600_000 / 1000f, sang, song);
      c.restore();
      if (!Vet.dong(kieu)) {
        h = day / 2 * (1 + .6f * to) * d;
        p.setColor(0x3DFFFFFF); c.drawRoundRect(le, y - h, le + w, y + h, h, h, p);
        p.setColor(0x40FFFFFF); c.drawRoundRect(le, y - h, Math.max(bd, le), y + h, h, h, p);
        p.setColor(mau[1]); c.drawRoundRect(le, y - h, x, y + h, h, h, p);
      }
    }
    if (dai > 0) {
      p.setColor(0xFFFFFFFF);
      if (this.a >= 0) {
        float xa = le + w * this.a / dai, xb = b > this.a ? le + w * b / dai : xa;
        c.drawRect(xa - d, y - 8 * d, xa + d, y + 8 * d, p);
        if (b > this.a) { c.drawRect(xb - d, y - 8 * d, xb + d, y + 8 * d, p); c.drawRect(xa, y - 8 * d, xb, y - 6.5f * d, p); }
      }
      for (long m : dau) c.drawCircle(le + w * Math.min(m, dai) / dai, y - 9 * d, 2.5f * d, p);
    }
    // Đầu thanh: kiểu có ánh sáng tự có đầu sáng, chỉ cần chấm khi đang kéo.
    p.setColor(kieu == Vet.MANH ? Ve.NHAN : kieu == Vet.PHANG ? mau[1] : 0xFFFFFFFF);
    float r = kieu == Vet.MANH || kieu == Vet.PHANG ? 6 + 3 * to : kieu == Vet.NEON || kieu == Vet.CHAY ? 5 + 3 * to : kieu == Vet.SONG ? 0 : 7 * to;
    if (r > .1f) c.drawCircle(x, y, Math.max(r, kieu == Vet.PHANG ? day * .9f : 0) * d, p);
    // Mỗi lúc chỉ có một lần hẹn vẽ, kẻo mỗi lần vẽ thêm lại đẻ ra một chuỗi hẹn mới.
    removeCallbacks(veTiep);
    if (cho < 9) postInvalidateOnAnimation(); else if (cho < 1000) postDelayed(veTiep, (long) cho);
  }

  @Override public boolean onTouchEvent(MotionEvent e) {
    if (dai <= 0 || nghe == null) return false;
    long ms = (long) (Math.max(0, Math.min(1, (e.getX() - 10 * d) / (getWidth() - 20 * d))) * dai);
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        keo = true;
        getParent().requestDisallowInterceptTouchEvent(true);
        nghe.batDau(); nghe.toi(ms); break;
      case MotionEvent.ACTION_MOVE: nghe.toi(ms); break;
      case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL: keo = false; nghe.xong(); break;
    }
    invalidate();
    return true;
  }
}
