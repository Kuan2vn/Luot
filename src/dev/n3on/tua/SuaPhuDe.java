package dev.n3on.tua;

import android.content.Context;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** Màn hình kéo thả để tự chọn vị trí phụ đề chính và phụ đề phụ (chế độ Song ngữ). */
final class SuaPhuDe extends FrameLayout {
  interface Xong { void xong(float x1, float y1, float x2, float y2); }

  private final TextView[] v = new TextView[2];
  private final float[][] cho;

  SuaPhuDe(Context c, Dat dat, Xong xong, Runnable huy) {
    super(c);
    float d = dpNow();
    cho = new float[][] {{dat.pdTuX1(), dat.pdTuY1()}, {dat.pdTuX2(), dat.pdTuY2()}};
    setBackgroundColor(0x8C000000);
    setClickable(true);

    int mauChinh = PhuDeView.MAU[dat.so("pdMau", 0) % PhuDeView.MAU.length];
    int mauPhu = PhuDeView.MAU[dat.pdMauPhu() % PhuDeView.MAU.length];
    float coChinh = Math.max(12, Math.min(26, dat.le("pdCo", 20) * .8f));
    float coPhu = Math.max(11, Math.min(24, coChinh * dat.pdCoPhu() / 100f));

    v[0] = taoO("Phụ đề chính\nKéo tới vị trí bạn muốn", coChinh, mauChinh, d);
    v[1] = taoO("Phụ đề phụ (Song ngữ)", coPhu, mauPhu, d);
    for (int k = 0; k < 2; k++) {
      addView(v[k], new LayoutParams(-2, -2));
      keoDuoc(k);
    }

    LinearLayout h = new LinearLayout(c);
    h.setGravity(Gravity.CENTER);
    h.setOrientation(LinearLayout.VERTICAL);
    h.setPadding((int) (18 * d), (int) (14 * d), (int) (18 * d), (int) (14 * d));
    h.setBackground(Ve.khoi(Ve.mo(Ve.NEN, 0xD8), 0x26FFFFFF, 20 * d, d));
    h.addView(Truot.chu(c, "Kéo hai ô phụ đề tới vị trí bạn muốn", 14, Ve.CHU, false), new LinearLayout.LayoutParams(-2, -2));

    LinearLayout o = new LinearLayout(c);
    o.addView(vien("Huỷ", Ve.MAT2, Ve.CHU, Ve.VIEN, x -> huy.run()));
    o.addView(vien("Mặc định", Ve.MAT2, Ve.CHU, Ve.VIEN, x -> {
      cho[0][0] = .5f; cho[0][1] = .88f;
      cho[1][0] = .5f; cho[1][1] = .12f;
      xep(0); xep(1); capNhatLoaTru();
    }));
    o.addView(vien("Xong", Ve.NHAN, Ve.MUC, 0, x -> xong.xong(cho[0][0], cho[0][1], cho[1][0], cho[1][1])));
    LinearLayout.LayoutParams po = new LinearLayout.LayoutParams(-2, -2);
    po.topMargin = (int) (12 * d);
    h.addView(o, po);

    LayoutParams p = new LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
    p.bottomMargin = (int) (24 * d);
    addView(h, p);
  }

  private float dpNow() { return getResources().getDisplayMetrics().density; }

  private TextView taoO(String text, float sp, int mau, float d) {
    TextView t = Ve.chu(getContext(), text, sp, mau, 2);
    t.setGravity(Gravity.CENTER);
    t.setPadding((int) (16 * d), (int) (10 * d), (int) (16 * d), (int) (10 * d));
    t.setBackground(Ve.khoi(Ve.mo(Ve.NEN, 0xC8), Ve.mo(Ve.NHAN, 0x70), 14 * d, d));
    t.setShadowLayer(2 * d, 0, d, 0xCC000000);
    return t;
  }

  private TextView vien(String s, int nen, int mau, int vienMau, OnClickListener l) {
    float d = dpNow();
    TextView t = Truot.chu(getContext(), s, 14, mau, true);
    t.setGravity(Gravity.CENTER);
    t.setPadding((int) (16 * d), 0, (int) (16 * d), 0);
    t.setBackground(Ve.bamKhoi(nen, vienMau, 14 * d, d));
    t.setOnClickListener(l);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, (int) (40 * d));
    p.leftMargin = p.rightMargin = (int) (4 * d);
    t.setLayoutParams(p);
    return t;
  }

  @Override protected void onLayout(boolean c, int l, int t, int r, int b) {
    super.onLayout(c, l, t, r, b);
    xep(0); xep(1);
    capNhatLoaTru();
  }

  private void xep(int k) {
    if (getWidth() <= 0 || getHeight() <= 0) return;
    float hw = v[k].getWidth() / 2f / getWidth(), hh = v[k].getHeight() / 2f / getHeight();
    cho[k][0] = Math.max(hw, Math.min(1 - hw, cho[k][0]));
    cho[k][1] = Math.max(hh, Math.min(1 - hh, cho[k][1]));
    v[k].setX(cho[k][0] * getWidth() - v[k].getWidth() / 2f);
    v[k].setY(cho[k][1] * getHeight() - v[k].getHeight() / 2f);
  }

  private void capNhatLoaTru() {
    int w = getWidth(), h = getHeight();
    if (w <= 0 || h <= 0) return;
    float d = dpNow();
    int edgeW = Math.round(48 * d), maxH = Math.round(200 * d);
    List<Rect> rects = new ArrayList<>();
    rects.add(new Rect(0, h / 2 - maxH / 2, edgeW, Math.min(h, h / 2 + maxH / 2)));
    rects.add(new Rect(Math.max(0, w - edgeW), h / 2 - maxH / 2, w, Math.min(h, h / 2 + maxH / 2)));
    setSystemGestureExclusionRects(rects);
  }

  private void keoDuoc(int k) {
    float[] lech = new float[2];
    v[k].setOnTouchListener((x, e) -> {
      float[] n = LopXoay.trong(this, e);
      float rx = n[0], ry = n[1];
      if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
        lech[0] = rx - cho[k][0] * getWidth();
        lech[1] = ry - cho[k][1] * getHeight();
      } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
        float hw = x.getWidth() / 2f / getWidth(), hh = x.getHeight() / 2f / getHeight();
        cho[k][0] = Math.max(hw, Math.min(1 - hw, (rx - lech[0]) / getWidth()));
        cho[k][1] = Math.max(hh, Math.min(1 - hh, (ry - lech[1]) / getHeight()));
        xep(k);
        capNhatLoaTru();
      }
      return true;
    });
  }
}
