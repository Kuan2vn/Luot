package dev.n3on.tua;

import android.content.Context;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewConfiguration;

/** Đọc thao tác tay trên màn hình: kéo ngang, vuốt dọc, giữ, chạm, chạm đôi, chụm. */
final class CuChi extends View {
  interface Nghe {
    void keoBatDau(); void keo(float phanManHinh); void keoXong();
    void giuBatDau(); void giuTruot(float dp); void giuXong();
    void docBatDau(boolean trai); void doc(boolean trai, float phanManHinh); void docXong();
    void cham(); boolean chamDoi(int vung);
    void phong(float heSo); void phongXong();
  }
  private static final int KHONG = 0, KEO = 1, DOC = 2, GIU = 3, CHUM = 4, BO = 5;
  private final float d, nguong;
  private final ScaleGestureDetector chum;
  private final Runnable giuLau = this::batDauGiu;
  private int che;
  private float x0, y0;
  private boolean trai;
  private long chamTruoc;
  private float xTruoc;
  Nghe nghe;
  boolean khoa;

  CuChi(Context c) {
    super(c);
    d = getResources().getDisplayMetrics().density;
    nguong = ViewConfiguration.get(c).getScaledTouchSlop();
    chum = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
      @Override public boolean onScale(ScaleGestureDetector g) {
        if (che == CHUM) nghe.phong(g.getScaleFactor());
        return true;
      }
    });
    chum.setQuickScaleEnabled(false);
  }

  private void batDauGiu() {
    if (che != KHONG) return;
    che = GIU;
    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
    nghe.giuBatDau();
  }

  @Override public boolean onTouchEvent(MotionEvent e) {
    if (khoa) {
      if (e.getActionMasked() == MotionEvent.ACTION_UP) nghe.cham();
      return true;
    }
    chum.onTouchEvent(e);
    float x = e.getX(), y = e.getY();
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        x0 = x; y0 = y; trai = x < getWidth() / 2f;
        // Chừa mép trên/dưới cho thao tác của hệ thống.
        che = y < 24 * d || y > getHeight() - 24 * d ? BO : KHONG;
        if (che == KHONG) postDelayed(giuLau, 300);
        break;
      case MotionEvent.ACTION_POINTER_DOWN:
        removeCallbacks(giuLau);
        if (che == KHONG) che = CHUM;
        break;
      case MotionEvent.ACTION_MOVE:
        if (che == KHONG) {
          float dx = Math.abs(x - x0), dy = Math.abs(y - y0);
          if (Math.max(dx, dy) > nguong) {
            removeCallbacks(giuLau);
            che = dx >= dy ? KEO : DOC;
            x0 = x; y0 = y; // bắt đầu từ đây, hình không bị nhảy một đoạn đầu
            if (che == KEO) nghe.keoBatDau(); else nghe.docBatDau(trai);
          }
        }
        if (che == KEO) nghe.keo((x - x0) / getWidth());
        else if (che == DOC) nghe.doc(trai, (y0 - y) / getHeight());
        else if (che == GIU) nghe.giuTruot((x - x0) / d);
        break;
      case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
        removeCallbacks(giuLau);
        int cu = che;
        che = KHONG;
        if (cu == KEO) nghe.keoXong();
        else if (cu == DOC) nghe.docXong();
        else if (cu == GIU) nghe.giuXong();
        else if (cu == CHUM) nghe.phongXong();
        else if (e.getActionMasked() == MotionEvent.ACTION_UP) {
          long n = e.getEventTime();
          nghe.cham(); // phản hồi ngay, không đợi xem có phải chạm đôi không
          if (n - chamTruoc < 280 && Math.abs(x - xTruoc) < 90 * d) {
            int vung = x < getWidth() * .35f ? -1 : x > getWidth() * .65f ? 1 : 0;
            chamTruoc = nghe.chamDoi(vung) ? n : 0;
          } else chamTruoc = n;
          xTruoc = x;
        }
        break;
    }
    return true;
  }
}
