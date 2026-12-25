package dev.n3on.tua;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

/** Nút tua lùi / tới, có ghi số giây. Giữ để tua liên tục. */
final class NutTua extends View {
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path mui = new Path();
  private final RectF o = new RectF();
  private final float d;
  private final boolean toi;
  private final Runnable lap = this::lapLai;
  private Runnable viec;
  private int giay = 10;
  private float mo;

  NutTua(Context c, boolean toi) {
    super(c);
    this.toi = toi;
    d = getResources().getDisplayMetrics().density;
  }

  /** Nút nằm gọn trong lề đen thì không cần nền. */
  void boNen(boolean bo) { if (getBackground() != null) nen(bo ? 0 : mo); }

  private void nen(float m) {
    if (Khoi.coKhung() && mo > 0) {
      setBackground(viec == null ? new Khoi.Nen(this, 999 * d, false) : Khoi.bam(this, 999 * d));
      return;
    }
    int mau = ((int) (m * 2.55f) << 24) | Ve.NEN & 0xFFFFFF;
    setBackground(viec == null ? Ve.nen(mau, 999 * d) : Ve.bam(mau, 999 * d));
  }

  void dat(int giay, float mo, Runnable viec) {
    this.mo = mo;
    this.giay = giay;
    this.viec = viec;
    nen(mo);
    setContentDescription((toi ? "Tới " : "Lùi ") + giay + " giây");
    invalidate();
  }

  @Override protected void onDraw(Canvas c) {
    float w = getWidth(), x = w / 2f, y = getHeight() / 2f, r = w * .35f, g = w * .045f;
    p.setColor(Ve.CHU);
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(g);
    p.setStrokeCap(Paint.Cap.ROUND);
    o.set(x - r, y - r, x + r, y + r);
    if (toi) c.drawArc(o, -50, 315, false, p); else c.drawArc(o, -130, -315, false, p);
    p.setStyle(Paint.Style.FILL);
    // Mũi tên ở đỉnh vòng tròn.
    float s = toi ? 1 : -1, a = w * .095f, my = y - r;
    mui.rewind();
    mui.moveTo(x + s * a * 1.1f, my);
    mui.lineTo(x - s * a * .5f, my - a);
    mui.lineTo(x - s * a * .5f, my + a);
    mui.close();
    c.drawPath(mui, p);
    p.setTypeface(Typeface.create("sans-serif-medium", 0));
    p.setTextAlign(Paint.Align.CENTER);
    p.setTextSize(w * (giay >= 100 ? .22f : .3f));
    c.drawText("" + giay, x, y - (p.ascent() + p.descent()) / 2, p);
  }

  @Override protected void onDetachedFromWindow() {
    super.onDetachedFromWindow();
    removeCallbacks(lap);
    setPressed(false);
  }

  private void lapLai() {
    if (viec == null) return;
    viec.run();
    postDelayed(lap, 280);
  }

  @Override public boolean onTouchEvent(MotionEvent e) {
    // Nút đang ẩn thì để thao tác lọt xuống hình bên dưới.
    if (viec == null || !isEnabled() && !isPressed()) return false;
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        setPressed(true);
        viec.run();
        postDelayed(lap, 500);
        break;
      case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
        setPressed(false);
        removeCallbacks(lap);
        break;
    }
    return true;
  }
}
