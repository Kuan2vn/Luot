package dev.n3on.tua;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** Ô xem thử một kiểu khối: vài nút trên một cảnh vẽ sẵn, dùng đúng cách vẽ của màn hình phát. */
final class XemKhoi extends View {
  private static Khoi.Phim canh;
  private final int kieu;
  private final float d;
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  private final RectF r = new RectF();
  private final Path bo = new Path();
  boolean chon;

  XemKhoi(Context c, int kieu, boolean chon) { super(c); this.kieu = kieu; this.chon = chon; d = getResources().getDisplayMetrics().density; }

  private static Khoi.Phim canh() {
    if (canh != null) return canh;
    int w = 240, h = 136;
    Bitmap a = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(a);
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    p.setShader(new LinearGradient(0, 0, 0, h, new int[] {0xFF3D5C94, 0xFFB07F93, 0xFFF2A35E}, null, Shader.TileMode.CLAMP));
    c.drawRect(0, 0, w, h, p);
    p.setShader(null);
    p.setColor(0xFFFFE9B8);
    c.drawCircle(168, 50, 20, p);
    int[] mau = {0xFFB06A78, 0xFF6E4A78, 0xFF332A4A};
    for (int k = 0; k < 3; k++) {
      Path q = new Path();
      q.moveTo(0, h);
      for (int x = 0; x <= w; x += 4) q.lineTo(x, 72 + 20 * k + (float) (Math.sin(x / (26. - 4 * k) + k * 2.1) * (13 - 2 * k)));
      q.lineTo(w, h);
      q.close();
      p.setColor(mau[k]);
      c.drawPath(q, p);
    }
    int w2 = w / 4, h2 = h / 4, n = w2 * h2;
    int[] x = new int[n], y = new int[n];
    Bitmap b = Bitmap.createScaledBitmap(a, w2, h2, true);
    b.getPixels(x, 0, w2, 0, 0, w2, h2);
    for (int l = 0; l < 2; l++) { NhoeHop.ngang(x, y, w2, h2, 3); NhoeHop.ngang(y, x, h2, w2, 3); }
    Bitmap m = Bitmap.createBitmap(w2, h2, Bitmap.Config.ARGB_8888);
    m.setPixels(x, 0, w2, 0, 0, w2, h2);
    return canh = new Khoi.Phim(a, m);
  }

  @Override protected void onDraw(Canvas c) {
    float w = getWidth(), h = getHeight();
    Khoi.Phim ph = canh();
    ph.x = 0; ph.y = 0; ph.w = w; ph.h = h;
    bo.rewind();
    bo.addRoundRect(0, 0, w, h, 12 * d, 12 * d, Path.Direction.CW);
    c.save();
    c.clipPath(bo);
    r.set(0, 0, w, h);
    c.drawBitmap(ph.ro, null, r, p);
    if (kieu == Khoi.TRON) {
      p.setShader(new LinearGradient(0, h * .4f, 0, h, 0, 0xA6000000, Shader.TileMode.CLAMP));
      c.drawRect(0, 0, w, h, p);
      p.setShader(null);
    }
    float cao = 24 * d, y = h - 18 * d - cao / 2, rong = 74 * d, x = (w - rong) / 2;
    r.set(x, y - cao / 2, x + rong, y + cao / 2);
    Khoi.ve(c, kieu, r, 99 * d, d * .8f, 0, 0, 1, false, ph);
    // Ba nút: lùi, phát, tới
    p.setColor(0xFFFFFFFF);
    float cx = x + rong / 2, s = 5 * d;
    Path q = new Path();
    q.moveTo(cx - s * .7f, y - s); q.lineTo(cx + s, y); q.lineTo(cx - s * .7f, y + s); q.close();
    for (int k = -1; k <= 1; k += 2) {
      float b = cx + k * 22 * d;
      q.moveTo(b - k * s * .5f, y - s * .7f); q.lineTo(b + k * s * .5f, y); q.lineTo(b - k * s * .5f, y + s * .7f); q.close();
      q.addRect(k > 0 ? b + s * .6f : b - s * .9f, y - s * .7f, k > 0 ? b + s * .9f : b - s * .6f, y + s * .7f, Path.Direction.CW);
    }
    c.drawPath(q, p);
    p.setColor(0x59FFFFFF);
    c.drawRoundRect(10 * d, h - 9 * d, w - 10 * d, h - 7 * d, d, d, p);
    p.setColor(Ve.NHAN);
    c.drawRoundRect(10 * d, h - 9 * d, w * .55f, h - 7 * d, d, d, p);
    c.restore();
    if (!chon) return;
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(2.5f * d);
    c.drawRoundRect(1.25f * d, 1.25f * d, w - 1.25f * d, h - 1.25f * d, 11 * d, 11 * d, p);
    p.setStyle(Paint.Style.FILL);
  }
}
