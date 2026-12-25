package dev.n3on.tua;

import android.content.Context;
import android.graphics.Matrix;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;

/**
 * Lớp chứa mọi thứ nằm trên hình phim: nút, thẻ báo, phụ đề, cử chỉ, bảng cài đặt. Cả lớp quay được mà hình phim bên dưới đứng yên.
 * Android tự đổi toạ độ chạm theo góc quay, nên các view bên trong không cần biết mình đang bị quay.
 */
final class LopXoay extends FrameLayout {
  /** Số lần 90° theo chiều kim đồng hồ. */
  private int goc;

  LopXoay(Context c) { super(c); setClipChildren(false); }

  int goc() { return goc; }

  void dat(int g, boolean chuyen) {
    if (g == goc) return;
    int cu = goc;
    goc = g;
    animate().cancel();
    setAlpha(1);
    xepLai();
    if (!chuyen) { setRotation(g * 90); return; }
    int lech = ((g - cu + 6) % 4 - 2) * 90; // đi đường ngắn
    setRotation(g * 90 - lech * .35f);
    setAlpha(0);
    animate().rotation(g * 90).alpha(1).setDuration(260).setInterpolator(new PathInterpolator(.2f, 0, 0, 1)).start();
  }

  void xepLai() {
    requestLayout();
    for (int i = 0; i < getChildCount(); i++) getChildAt(i).requestLayout();
  }

  @Override protected void onMeasure(int w, int h) {
    if (goc % 2 == 0) super.onMeasure(w, h); else super.onMeasure(h, w); // nằm giữa cha nên quay xong là phủ kín
  }

  /** Chỗ chạm tính theo v, đúng cả khi v đang di chuyển hay bị quay. */
  static float[] trong(View v, MotionEvent e) {
    Matrix m = new Matrix();
    v.transformMatrixToLocal(m);
    float[] p = {e.getRawX(), e.getRawY()};
    m.mapPoints(p);
    return p;
  }
}
