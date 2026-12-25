package dev.n3on.tua;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Nút xoay màn hình: chiếc điện thoại nằm đúng chiều đang dùng, hai mũi tên cong quanh nó. Khoá xoay thì mũi tên nhường chỗ cho ổ khoá. */
final class NutXoayMan extends View {
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path ve = new Path();
  private final RectF r = new RectF();
  private final float d;
  private float goc = -1, xoay;
  private boolean khoa;

  NutXoayMan(Context c) {
    super(c);
    d = getResources().getDisplayMetrics().density;
    setContentDescription("Xoay màn hình");
    setBackground(Ve.bam(0, 22 * d));
    p.setStrokeCap(Paint.Cap.ROUND);
    p.setStrokeJoin(Paint.Join.ROUND);
  }

  void trangThai(boolean ngang, boolean khoa) {
    float toi = ngang ? 90 : 0;
    if (khoa != this.khoa) { this.khoa = khoa; setSelected(khoa); invalidate(); }
    if (goc == toi) return;
    if (goc < 0) { goc = xoay = toi; invalidate(); return; }
    float tu = xoay;
    goc = toi;
    ValueAnimator a = ValueAnimator.ofFloat(tu, toi);
    a.setDuration(320);
    a.addUpdateListener(v -> { xoay = (float) v.getAnimatedValue(); invalidate(); });
    a.start();
  }

  @Override protected void onDraw(Canvas c) {
    float cx = getWidth() / 2f, cy = getHeight() / 2f;
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth((khoa ? 1.5f : 1.9f) * d);
    p.setColor(khoa ? Ve.NHAN : Ve.CHU);
    c.save();
    c.translate(cx, cy);
    c.rotate(xoay); // mũi tên quay theo máy, để không bao giờ chạm vào thân máy
    if (khoa) c.scale(1.3f, 1.3f);
    c.drawRoundRect(-4.4f * d, -6.9f * d, 4.4f * d, 6.9f * d, 2.2f * d, 2.2f * d, p);
    if (!khoa) c.drawLine(-1.1f * d, 4.2f * d, 1.1f * d, 4.2f * d, p);
    if (khoa) {
      c.rotate(-xoay); // ổ khoá luôn đứng thẳng
      p.setStyle(Paint.Style.FILL);
      c.drawRoundRect(-2.5f * d, -1f * d, 2.5f * d, 2.8f * d, .9f * d, .9f * d, p);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(1.2f * d);
      r.set(-1.35f * d, -2.7f * d, 1.35f * d, .1f * d);
      c.drawArc(r, 180, 180, false, p);
    } else for (int k = 0; k < 2; k++) {
      float b = 10.6f * d;
      r.set(-b, -b, b, b);
      c.drawArc(r, -84, 54, false, p);
      c.save();
      c.rotate(-30); // đầu mũi tên nằm ở cuối cung
      ve.rewind();
      ve.moveTo(b - 2.7f * d, -2.3f * d); ve.lineTo(b, .4f * d); ve.lineTo(b + 2.5f * d, -2.5f * d);
      c.drawPath(ve, p);
      c.restore();
      c.rotate(180);
    }
    c.restore();
  }
}
