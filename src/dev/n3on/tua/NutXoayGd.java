package dev.n3on.tua;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/**
 * Nút xoay riêng giao diện. Ba mũi tên quanh khung nhỏ và nhịp lắc nhẹ mỗi khi các nút hiện ra là để thấy ngay nút này vuốt được.
 * Vuốt trái, phải: xoay 90°. Vuốt lên: 180°. Chạm: về mặc định. Giữ: tự xoay.
 */
final class NutXoayGd extends View {
  static final int PHAI = 1, LEN = 2, TRAI = 3;
  interface Nghe { void cham(); void giu(); void vuot(int huong); void dangVuot(int huong); }

  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path ve = new Path();
  private final float d;
  private Nghe nghe;
  private float x0, y0, dx, dy, lac;
  private int huong;
  private boolean dangCham, daVuot, daGiu, bat, tu;
  private ValueAnimator nhip, ve0;
  private final Runnable giu = () -> { daGiu = true; performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); ngungGoiY(); huy(); nghe.giu(); };

  NutXoayGd(Context c, Nghe n) {
    super(c);
    nghe = n;
    d = getResources().getDisplayMetrics().density;
    setContentDescription("Xoay giao diện");
    setClickable(true);
    p.setStrokeCap(Paint.Cap.ROUND);
    p.setStrokeJoin(Paint.Join.ROUND);
    // Người dùng trình đọc màn hình không vuốt được trên nút
    setAccessibilityDelegate(new AccessibilityDelegate() {
      @Override public boolean performAccessibilityAction(View v, int a, android.os.Bundle b) {
        if (a == android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK) { nghe.vuot(PHAI); return true; }
        return super.performAccessibilityAction(v, a, b);
      }
    });
  }

  /** bat: giao diện đang bị xoay. tu: đang tự xoay theo tay cầm. */
  void trangThai(boolean bat, boolean tu) { this.bat = bat; this.tu = tu; setSelected(bat || tu); invalidate(); }

  /** Lắc nhẹ, các mũi tên lần lượt nhích ra ngoài. */
  void goiY(int lan) {
    ngungGoiY();
    if (lan <= 0 || !ValueAnimator.areAnimatorsEnabled()) return;
    nhip = ValueAnimator.ofFloat(0, lan);
    nhip.setDuration(1300L * lan);
    nhip.setStartDelay(250);
    nhip.setInterpolator(null);
    nhip.addUpdateListener(a -> { lac = (float) a.getAnimatedValue(); if (lac >= lan) lac = 0; invalidate(); });
    nhip.start();
  }

  void ngungGoiY() { if (nhip != null) nhip.cancel(); nhip = null; lac = 0; invalidate(); }

  private void huy() {
    removeCallbacks(giu);
    dangCham = false;
    huong = 0;
    float a = dx, b = dy;
    if (ve0 != null) ve0.cancel();
    ve0 = ValueAnimator.ofFloat(1, 0);
    ve0.setDuration(180);
    ve0.addUpdateListener(v -> { float k = (float) v.getAnimatedValue(); dx = a * k; dy = b * k; invalidate(); });
    ve0.start();
  }

  @Override protected void onLayout(boolean c, int l, int t, int r, int b) {
    // Nút nằm gần mép: vuốt trên nút không được hiểu thành Quay lại
    setSystemGestureExclusionRects(java.util.List.of(new android.graphics.Rect(0, 0, r - l, b - t)));
  }

  @Override public boolean onTouchEvent(MotionEvent e) {
    float x = e.getX(), y = e.getY();
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        if (ve0 != null) ve0.cancel();
        ngungGoiY();
        x0 = x; y0 = y; dx = dy = 0; huong = 0;
        dangCham = true;
        daVuot = daGiu = false;
        getParent().requestDisallowInterceptTouchEvent(true);
        postDelayed(giu, ViewConfiguration.getLongPressTimeout());
        break;
      case MotionEvent.ACTION_MOVE:
        if (!dangCham) return true;
        dx = x - x0; dy = Math.min(0, y - y0);
        float ax = Math.abs(dx), ay = -dy;
        if (Math.max(ax, ay) > 9 * d) { daVuot = true; removeCallbacks(giu); }
        int h = Math.max(ax, ay) < 20 * d ? 0 : ay > ax ? LEN : dx > 0 ? PHAI : TRAI;
        if (h != huong) {
          huong = h;
          if (h != 0) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
          nghe.dangVuot(h);
        }
        break;
      case MotionEvent.ACTION_UP:
        if (dangCham) {
          int k = huong;
          huy();
          if (k != 0) nghe.vuot(k); else { nghe.dangVuot(0); if (!daVuot && !daGiu) { playSoundEffect(android.view.SoundEffectConstants.CLICK); nghe.cham(); } }
        }
        break;
      case MotionEvent.ACTION_CANCEL:
        if (dangCham) { huy(); nghe.dangVuot(0); }
        break;
    }
    invalidate();
    return true;
  }

  private static float nhay(float t, float luc) { float x = (t - luc) / .26f; return x <= 0 || x >= 1 ? 0 : (float) Math.sin(Math.PI * x); }

  @Override protected void onDraw(Canvas c) {
    float cx = getWidth() / 2f, cy = getHeight() / 2f + 3 * d, t = lac % 1;
    int mau = bat || tu ? Ve.NHAN : Ve.CHU;
    if (dangCham) {
      p.setStyle(Paint.Style.FILL);
      p.setColor(0x24FFFFFF);
      c.drawRoundRect(0, 0, getWidth(), getHeight(), getHeight() / 2f, getHeight() / 2f, p);
    }
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(1.9f * d);
    muiTen(c, cx - 18.5f * d, cy, TRAI, nhay(t, .08f), mau);
    muiTen(c, cx, cy - 13.5f * d, LEN, nhay(t, .34f), mau);
    muiTen(c, cx + 18.5f * d, cy, PHAI, nhay(t, .6f), mau);

    // Khung nhỏ đi theo ngón tay và nghiêng về phía sắp xoay
    float keoX = Math.max(-6, Math.min(6, dx / d * .22f)) * d, keoY = Math.max(-5, dy / d * .2f) * d;
    float nghieng = Math.max(-40, Math.min(40, dx / d * 1.3f)) + (nhay(t, .6f) - nhay(t, .08f)) * 16;
    c.save();
    c.translate(cx + keoX, cy + keoY);
    c.rotate(nghieng);
    p.setColor(mau);
    float w = 8.6f * d, h = 6.4f * d;
    c.drawRoundRect(-w, -h, w, h, 3 * d, 3 * d, p);
    if (tu) { // chữ A: tự động
      ve.rewind();
      ve.moveTo(-2.9f * d, 3.3f * d); ve.lineTo(0, -3.4f * d); ve.lineTo(2.9f * d, 3.3f * d);
      ve.moveTo(-1.8f * d, 1.2f * d); ve.lineTo(1.8f * d, 1.2f * d);
      p.setStrokeWidth(1.6f * d);
      c.drawPath(ve, p);
    } else { // hình thu nhỏ của giao diện: nút phát và thanh tua
      c.drawLine(-5 * d, 3 * d, 5 * d, 3 * d, p);
      p.setStyle(Paint.Style.FILL);
      ve.rewind();
      ve.moveTo(-1.7f * d, -3.9f * d); ve.lineTo(2.4f * d, -1.6f * d); ve.lineTo(-1.7f * d, .7f * d); ve.close();
      c.drawPath(ve, p);
    }
    c.restore();
  }

  private void muiTen(Canvas c, float x, float y, int h, float nhay, int mau) {
    boolean chon = huong == h;
    float ra = (nhay * 3.2f + (chon ? 3 : 0)) * d, k = (chon ? 4.4f : 3.5f) * d;
    p.setColor(Ve.mo(chon ? Ve.NHAN : mau, Math.round(255 * (chon ? 1 : dangCham ? .85f : .55f + .45f * nhay))));
    ve.rewind();
    if (h == LEN) { ve.moveTo(x - k, y + k * .55f - ra); ve.lineTo(x, y - k * .45f - ra); ve.lineTo(x + k, y + k * .55f - ra); }
    else {
      float s = h == PHAI ? 1 : -1;
      ve.moveTo(x - s * k * .5f + s * ra, y - k); ve.lineTo(x + s * k * .5f + s * ra, y); ve.lineTo(x - s * k * .5f + s * ra, y + k);
    }
    c.drawPath(ve, p);
  }

  @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); ngungGoiY(); removeCallbacks(giu); }
}
