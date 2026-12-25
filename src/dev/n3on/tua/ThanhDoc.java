package dev.n3on.tua;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Vạch đứng mảnh cho độ sáng và âm lượng, không có nền để ít che hình: số ở trên, biểu tượng ở dưới. */
final class ThanhDoc extends View {
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final float d;
  private Drawable icon;
  private int iconCu;
  private float v;

  ThanhDoc(Context c) {
    super(c);
    d = getResources().getDisplayMetrics().density;
    p.setTypeface(Typeface.create("sans-serif-medium", 0));
    p.setFontFeatureSettings("tnum");
    p.setTextAlign(Paint.Align.CENTER);
    p.setTextSize(13 * d);
  }

  void dat(float v, int icon) {
    this.v = Math.max(0, Math.min(1, v));
    if (icon != iconCu) { iconCu = icon; this.icon = getContext().getDrawable(icon).mutate(); }
    invalidate();
  }

  @Override protected void onDraw(Canvas c) {
    float x = getWidth() / 2f, h = getHeight(), nua = 2 * d, tren = 24 * d, duoi = h - 28 * d;
    p.setColor(Ve.CHU);
    p.setShadowLayer(3 * d, 0, d, 0xB3000000);
    c.drawText("" + Math.round(v * 100), x, 13 * d, p);
    p.setShadowLayer(2 * d, 0, 0, 0x80000000);
    p.setColor(0x4DFFFFFF);
    c.drawRoundRect(x - nua, tren, x + nua, duoi, nua, nua, p);
    p.clearShadowLayer();
    p.setColor(Ve.CHU);
    if (v > 0) c.drawRoundRect(x - nua, duoi - (duoi - tren) * v, x + nua, duoi, nua, nua, p);
    if (icon == null) return;
    int co = Math.round(9 * d), y = Math.round(h - co - d), xi = Math.round(x);
    for (int k = 1; k >= 0; k--) { // lớp tối phía sau để thấy rõ trên cảnh sáng
      int o = Math.round(k * d);
      icon.setBounds(xi - co, y - co + o, xi + co, y + co + o);
      icon.setTint(k == 1 ? 0x80000000 : Ve.CHU);
      icon.draw(c);
    }
  }
}
