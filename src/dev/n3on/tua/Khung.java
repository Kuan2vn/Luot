package dev.n3on.tua;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewGroup;

/** Một lớp trên màn hình phát: mỗi phần tử nằm đúng ô cùng tên trong BoTri, tính lại mỗi khi kích thước đổi. */
final class Khung extends ViewGroup {
  private final BoTri bt;
  private final float d;
  private final Paint p = new Paint();
  /** Chỉ phủ tối nhẹ ở mép trên và dưới để chữ dễ đọc, giữa hình giữ nguyên. */
  boolean man;

  Khung(Context c, BoTri bt) {
    super(c);
    this.bt = bt;
    d = getResources().getDisplayMetrics().density;
    setWillNotDraw(false);
    setClipChildren(false);
  }

  void them(String ten, View v) {
    v.setTag(ten);
    if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v);
    addView(v);
  }

  @Override protected void onMeasure(int w, int h) {
    for (int i = 0; i < getChildCount(); i++) {
      float[] o = bt.o.get((String) getChildAt(i).getTag());
      getChildAt(i).measure(co(o == null ? 0 : (o[2] - o[0]) * d), co(o == null ? 0 : (o[3] - o[1]) * d));
    }
    setMeasuredDimension(MeasureSpec.getSize(w), MeasureSpec.getSize(h));
  }

  private static int co(float v) { return MeasureSpec.makeMeasureSpec(Math.round(v), MeasureSpec.EXACTLY); }

  @Override protected void onLayout(boolean c, int l, int t, int r, int b) {
    for (int i = 0; i < getChildCount(); i++) {
      View v = getChildAt(i);
      float[] o = bt.o.get((String) v.getTag());
      int x = o == null ? 0 : Math.round(o[0] * d), y = o == null ? 0 : Math.round(o[1] * d);
      v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
    }
    if (man) invalidate(); // viên ôm theo chữ, chữ đổi bề rộng thì vẽ lại
  }

  @Override protected void onDraw(Canvas c) {
    if (!man) return;
    if (Khoi.coKhung()) { khoi(c); return; }
    float a = (bt.dayTren + 34) * d, b = (bt.dinhDuoi - 40) * d;
    p.setShader(new LinearGradient(0, 0, 0, a, new int[] {0x99000000, 0x4D000000, 0}, new float[] {0, .5f, 1}, Shader.TileMode.CLAMP));
    c.drawRect(0, 0, getWidth(), a, p);
    p.setShader(new LinearGradient(0, b, 0, getHeight(), new int[] {0, 0x66000000, 0xA6000000}, new float[] {0, .5f, 1}, Shader.TileMode.CLAMP));
    c.drawRect(0, b, getWidth(), getHeight(), p);
  }

  // ---------- Kiểu khối: mỗi cụm nút nằm trong một viên ôm vừa cụm đó ----------

  private final android.graphics.RectF r = new android.graphics.RectF(), t = new android.graphics.RectF();
  private final int[] cho = new int[2];

  private void khoi(Canvas c) {
    if (Khoi.kieu == Khoi.KINH) { Khoi.ghi(this); getLocationInWindow(cho); }
    float b = (bt.dinhDuoi - 16) * d;
    p.setShader(new LinearGradient(0, b, 0, getHeight(), 0, 0x73000000, Shader.TileMode.CLAMP));
    c.drawRect(0, b, getWidth(), getHeight(), p);
    vien(c, 3, "back", "ten");
    if (bt.ngang()) vien(c, 3, "tin", "ds", "cc", "tune"); else vien(c, 3, "ds", "cc", "tune");
    vien(c, 0, "tai");
    vien(c, 0, "khungLui", "khungToi");
    vien(c, 0, bt.nut == BoCuc.NUT_DUOI ? new String[] {"lui", "toi", "toc", "hinh", "xoay"} : new String[] {"toc", "hinh", "xoay"});
    if (bt.duoiThanh) vien(c, 0, bt.nut == BoCuc.NUT_GIUA ? new String[] {"truoc", "lui", "phat", "toi", "ke"} : new String[] {"truoc", "phat", "ke"});
    vien(c, 0, "nhanh");
    vien(c, 0, "xoaygd", "khoa");
  }

  /** Một viên bao các phần tử đang hiện trong danh sách. bot: thu bớt trên dưới (dp). */
  private void vien(Canvas c, float bot, String... ten) {
    boolean co = false;
    for (String s : ten) {
      View v = findViewWithTag(s);
      if (v == null || v.getVisibility() != VISIBLE || !om(s, v)) continue;
      if (co) r.union(t); else r.set(t);
      co = true;
    }
    if (!co) return;
    r.top += bot * d;
    r.bottom -= bot * d;
    Khoi.ve(c, Khoi.kieu, r, 99 * d, d, cho[0], cho[1], 1, false, Khoi.phim);
  }

  /** Phần thật sự có nội dung của v, ghi vào t. */
  private boolean om(String ten, View v) {
    t.set(v.getLeft(), v.getTop(), v.getRight(), v.getBottom());
    if (v.getWidth() == 0) return false;
    if (ten.equals("ten")) {
      float w = 0;
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        android.widget.TextView x = (android.widget.TextView) g.getChildAt(i);
        if (x.getVisibility() == VISIBLE && x.getLayout() != null && x.getLayout().getLineCount() > 0) w = Math.max(w, x.getLayout().getLineWidth(0));
      }
      if (w == 0) return false;
      t.right = Math.min(t.right, t.left + w) + 14 * d;
    } else if (ten.equals("tin")) t.left = t.right - ((TinView) v).rong() - 14 * d;
    else if (ten.equals("tai") || ten.equals("nhanh")) {
      View con = ((ViewGroup) v).getChildAt(0);
      if (con.getWidth() == 0) return false;
      t.right = Math.min(t.right, t.left + con.getWidth());
    }
    return true;
  }

  @Override public boolean shouldDelayChildPressedState() { return false; }
}
