package dev.n3on.tua;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.os.SystemClock;
import android.text.format.DateFormat;
import android.view.View;

/** Giờ và pin ở thanh trên, canh phải. */
final class TinView extends View {
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final float d;
  private final Dat dat;
  private String gio = "";
  private int pin = -1;
  private boolean sac;
  private long luc;

  TinView(Context c, Dat dat) {
    super(c);
    this.dat = dat;
    d = getResources().getDisplayMetrics().density;
    p.setTypeface(Typeface.create("sans-serif-medium", 0));
    p.setFontFeatureSettings("tnum");
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
  }

  void capNhat(boolean ngay) {
    long n = SystemClock.elapsedRealtime();
    if (!ngay && n - luc < 5000) return;
    luc = n;
    gio = DateFormat.getTimeFormat(getContext()).format(new java.util.Date());
    Intent i = getContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    if (i != null) {
      pin = Math.round(100f * i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) / Math.max(1, i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)));
      sac = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
    }
    setContentDescription(gio + (pin >= 0 ? ", pin " + pin + "%" : ""));
    invalidate();
  }

  /** Bề ngang phần chữ đang hiện (px). */
  float rong() {
    p.setTextSize(12.5f * d);
    boolean cp = dat.bat("hienPin", true) && pin >= 0;
    return 4 * d + (cp ? p.measureText(pin + "%") + 25 * d : 0) + (dat.bat("hienGio", true) ? p.measureText(gio) + (cp ? 10 * d : 0) : 0);
  }

  @Override protected void onDraw(Canvas c) {
    float x = getWidth() - 4 * d, y = getHeight() / 2f;
    p.setTextSize(12.5f * d);
    float chan = y - (p.ascent() + p.descent()) / 2;
    p.setTextAlign(Paint.Align.RIGHT);
    if (dat.bat("hienPin", true) && pin >= 0) {
      String s = pin + "%";
      p.setColor(Ve.CHU);
      c.drawText(s, x, chan, p);
      x -= p.measureText(s) + 5 * d;
      float w = 20 * d, h = 10 * d;
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(1.2f * d);
      p.setColor(0xB3EEF4F7);
      c.drawRoundRect(x - w, y - h / 2, x - 2 * d, y + h / 2, 3 * d, 3 * d, p);
      p.setStyle(Paint.Style.FILL);
      c.drawRoundRect(x - 1 * d, y - 2 * d, x + .8f * d, y + 2 * d, d, d, p);
      p.setColor(sac ? Ve.NHAN : pin <= 15 ? 0xFFFF9D8A : Ve.CHU);
      float trong = w - 6 * d;
      c.drawRoundRect(x - w + 2 * d, y - h / 2 + 2 * d, x - w + 2 * d + Math.max(1.5f * d, trong * pin / 100), y + h / 2 - 2 * d, 1.5f * d, 1.5f * d, p);
      x -= w + 10 * d;
    }
    p.setColor(Ve.CHU);
    if (dat.bat("hienGio", true)) c.drawText(gio, x, chan, p);
  }
}
