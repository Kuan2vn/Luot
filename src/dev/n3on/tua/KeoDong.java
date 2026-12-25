package dev.n3on.tua;

import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;

/** Nắm một dòng rồi kéo lên xuống để đổi chỗ. Các dòng khác dạt ra, thả tay mới đổi thật. */
final class KeoDong implements View.OnTouchListener {
  interface Xong { void doi(int tu, int toi); }

  private final ViewGroup hop;
  private final View dong;
  private final ScrollView cuon;
  private final Xong xong;
  private float yNgon, yDau;
  private int tu, toi, cuonDau;
  private android.graphics.drawable.Drawable nenCu;
  private final Runnable tuCuon = new Runnable() {
    @Override public void run() {
      float d = cuon.getResources().getDisplayMetrics().density, tren = 56 * d - yNgon, duoi = yNgon - (cuon.getHeight() - 56 * d);
      int b = tren > 0 ? (int) (-tren / 5) : duoi > 0 ? (int) (duoi / 5) : 0;
      if (b != 0) { cuon.scrollBy(0, b); xe(); }
      cuon.postOnAnimation(this);
    }
  };

  KeoDong(ViewGroup hop, View dong, ScrollView cuon, Xong xong) { this.hop = hop; this.dong = dong; this.cuon = cuon; this.xong = xong; }

  private void xe() {
    float dy = yNgon - yDau + cuon.getScrollY() - cuonDau;
    dy = Math.max(-dong.getTop(), Math.min(hop.getHeight() - dong.getBottom(), dy));
    dong.setTranslationY(dy);
    float giua = dong.getTop() + dy + dong.getHeight() / 2f;
    int moi = tu;
    for (int i = 0; i < hop.getChildCount(); i++) {
      View v = hop.getChildAt(i);
      float g = v.getTop() + v.getHeight() / 2f, le = v.getHeight() / 4f; // đổi sớm một chút, để tới được đầu và cuối danh sách
      if (i < tu && giua < g + le) { moi = i; break; }
      if (i > tu && giua > g - le) moi = i;
    }
    if (moi == toi) return;
    toi = moi;
    dong.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    for (int i = 0; i < hop.getChildCount(); i++) if (i != tu)
      hop.getChildAt(i).animate().translationY(i > tu && i <= toi ? -dong.getHeight() : i < tu && i >= toi ? dong.getHeight() : 0).setDuration(140);
  }

  @Override public boolean onTouch(View v, MotionEvent e) {
    yNgon = LopXoay.trong(cuon, e)[1];
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        cuon.requestDisallowInterceptTouchEvent(true);
        yDau = yNgon;
        cuonDau = cuon.getScrollY();
        tu = toi = hop.indexOfChild(dong);
        dong.setElevation(8 * cuon.getResources().getDisplayMetrics().density);
        nenCu = dong.getBackground();
        dong.setBackground(Ve.nen(Ve.MAT3, 12 * cuon.getResources().getDisplayMetrics().density));
        dong.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        cuon.postOnAnimation(tuCuon);
        return true;
      case MotionEvent.ACTION_MOVE:
        xe();
        return true;
      case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
        cuon.removeCallbacks(tuCuon);
        for (int i = 0; i < hop.getChildCount(); i++) { View x = hop.getChildAt(i); x.animate().cancel(); x.setTranslationY(0); }
        dong.setElevation(0);
        dong.setBackground(nenCu);
        if (toi != tu && e.getActionMasked() == MotionEvent.ACTION_UP) {
          hop.removeView(dong);
          hop.addView(dong, toi);
          xong.doi(tu, toi);
        }
        return true;
    }
    return false;
  }
}
