package dev.n3on.tua;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** Màn hình kéo thả để đặt nút tua và thẻ báo ở bất cứ đâu, hỗ trợ kéo sát mép trên màn dài. */
final class SuaBoCuc extends FrameLayout {
  interface Xong { void xong(float[][] cho, boolean doiNut, boolean doiThe); }
  private final View[] v = new View[3];
  private final boolean[] doi = new boolean[3];
  private final float[][] cho;
  private final List<Rect> catRects;
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

  /** tam: tâm hiện tại của [nút lùi, nút tới, thẻ] theo tỷ lệ màn hình. */
  SuaBoCuc(Context c, BoCuc b, float[][] tam, int giay, List<Rect> catRects, Xong xong, Runnable huy) {
    super(c);
    float d = dpNow();
    cho = tam;
    this.catRects = catRects == null ? List.of() : catRects;
    setWillNotDraw(false);
    setBackgroundColor(0x8C000000);
    setClickable(true);
    for (int k = 0; k < 2; k++) {
      NutTua n = new NutTua(c, k == 1);
      n.dat(giay, Math.max(60, b.moNut), null);
      v[k] = n;
      addView(n, new LayoutParams((int) (b.coNut * d), (int) (b.coNut * d)));
    }
    TextView t = Truot.chu(c, "1:02:33", b.coThe, Color.WHITE, true);
    t.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
    t.setBackground(Ve.khoi(Ve.mo(Ve.NEN, 0xCC), 0x28FFFFFF, 12 * d, d));
    v[2] = t;
    addView(t, new LayoutParams(-2, -2));
    for (int k = 0; k < 3; k++) keoDuoc(k);

    LinearLayout h = new LinearLayout(c);
    h.setGravity(Gravity.CENTER);
    h.setOrientation(LinearLayout.VERTICAL);
    h.setPadding((int) (18 * d), (int) (14 * d), (int) (18 * d), (int) (14 * d));
    h.setBackground(Ve.khoi(Ve.mo(Ve.NEN, 0xD8), 0x26FFFFFF, 20 * d, d));
    TextView g = Truot.chu(c, "Kéo nút tua và thẻ báo tới chỗ bạn muốn", 14, Ve.CHU, false);
    h.addView(g, new LinearLayout.LayoutParams(-2, -2));
    LinearLayout o = new LinearLayout(c);
    o.addView(vien("Huỷ", Ve.MAT2, Ve.CHU, Ve.VIEN, x -> huy.run()));
    o.addView(vien("Xong", Ve.NHAN, Ve.MUC, 0, x -> xong.xong(cho, doi[0] || doi[1], doi[2])));
    LinearLayout.LayoutParams po = new LinearLayout.LayoutParams(-2, -2);
    po.topMargin = (int) (12 * d);
    h.addView(o, po);
    LayoutParams p = new LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
    p.bottomMargin = (int) (24 * d);
    addView(h, p);
  }

  private float dpNow() { return getResources().getDisplayMetrics().density; }

  private TextView vien(String s, int nen, int mau, int vienMau, OnClickListener l) {
    float d = dpNow();
    TextView t = Truot.chu(getContext(), s, 14, mau, true);
    t.setGravity(Gravity.CENTER);
    t.setPadding((int) (20 * d), 0, (int) (20 * d), 0);
    t.setBackground(Ve.bamKhoi(nen, vienMau, 14 * d, d));
    t.setOnClickListener(l);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, (int) (40 * d));
    p.leftMargin = p.rightMargin = (int) (5 * d);
    t.setLayoutParams(p);
    return t;
  }

  @Override protected void onDraw(Canvas c) {
    super.onDraw(c);
    if (catRects.isEmpty()) return;
    float d = dpNow();
    for (Rect r : catRects) {
      float l = r.left, t = r.top, ri = r.right, b = r.bottom;
      float rad = Math.min(ri - l, b - t) / 2f;
      p.setStyle(Paint.Style.FILL);
      p.setColor(0x22FF6B6B);
      c.drawRoundRect(l, t, ri, b, rad, rad, p);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(Math.max(1, d));
      p.setColor(0x33FFFFFF);
      c.drawRoundRect(l, t, ri, b, rad, rad, p);
    }
  }

  @Override protected void onLayout(boolean c, int l, int t, int r, int b) {
    super.onLayout(c, l, t, r, b);
    for (int k = 0; k < 3; k++) xep(k);
    capNhatLoaTru();
  }

  private void xep(int k) {
    if (getWidth() <= 0 || getHeight() <= 0) return;
    // Giữ trọn trong mép vật lý của màn hình, không đẩy lùi vào trong vùng camera.
    float hw = v[k].getWidth() / 2f / getWidth(), hh = v[k].getHeight() / 2f / getHeight();
    cho[k][0] = Math.max(hw, Math.min(1 - hw, cho[k][0]));
    cho[k][1] = Math.max(hh, Math.min(1 - hh, cho[k][1]));
    v[k].setX(cho[k][0] * getWidth() - v[k].getWidth() / 2f);
    v[k].setY(cho[k][1] * getHeight() - v[k].getHeight() / 2f);
    v[k].invalidate(); // kiểu kính: lấy lại đúng phần hình phía sau
  }

  /** Chặn thao tác vuốt quay lại của hệ thống ở vùng quanh các nút đang nằm sát mép trái/phải. */
  private void capNhatLoaTru() {
    int w = getWidth(), h = getHeight();
    if (w <= 0 || h <= 0) return;
    float d = dpNow();
    int edgeW = Math.round(48 * d), maxH = Math.round(200 * d), padY = Math.round(24 * d);
    List<Rect> rects = new ArrayList<>();
    int leftH = 0, rightH = 0;
    for (View item : v) {
      int l = Math.round(item.getX()), t = Math.round(item.getY());
      int r = l + item.getWidth(), b = t + item.getHeight();
      int rt = Math.max(0, t - padY), rb = Math.min(h, b + padY);
      if (l < edgeW && leftH < maxH) {
        int rh = Math.min(rb - rt, maxH - leftH);
        if (rh > 0) { rects.add(new Rect(0, rt, Math.min(w, Math.max(edgeW, r)), rt + rh)); leftH += rh; }
      } else if (r > w - edgeW && rightH < maxH) {
        int rh = Math.min(rb - rt, maxH - rightH);
        if (rh > 0) { rects.add(new Rect(Math.max(0, Math.min(w - edgeW, l)), rt, w, rt + rh)); rightH += rh; }
      }
    }
    // Luôn chừa dải thao tác dọc ở hai mép để có thể bắt đầu kéo từ mép bất kỳ.
    if (leftH == 0) rects.add(new Rect(0, h / 2 - maxH / 2, edgeW, Math.min(h, h / 2 + maxH / 2)));
    if (rightH == 0) rects.add(new Rect(Math.max(0, w - edgeW), h / 2 - maxH / 2, w, Math.min(h, h / 2 + maxH / 2)));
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
        doi[k] = true;
        xep(k);
        capNhatLoaTru();
      }
      return true;
    });
  }
}
