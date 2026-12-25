package dev.n3on.tua;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.InputType;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;

/**
 * Một dòng cài đặt dạng thanh trượt. Các mốc chia không đều (nhỏ thì dày, lớn thì thưa) nên một thanh
 * vẫn chỉnh kỹ được cả dải rộng. Chạm vào con số để gõ thẳng giá trị; ↺ để về mặc định.
 */
final class Truot extends LinearLayout {
  interface Nghe { void doi(float v); }

  private final float[] moc;
  private final float min, max, macDinh, d;
  private final String donVi, ten;
  private final Nghe nghe;
  private final TextView so;
  private final android.widget.ImageView lai;
  private final Thanh thanh;
  private float v;

  Truot(Context c, String ten, String giai, String donVi, float[] moc, float v, float macDinh, Nghe nghe) {
    super(c);
    this.ten = ten; this.donVi = donVi; this.moc = moc; this.macDinh = macDinh; this.nghe = nghe;
    min = moc[0];
    max = moc[moc.length - 1];
    d = getResources().getDisplayMetrics().density;
    setOrientation(VERTICAL);
    setPadding(0, dp(8), 0, dp(2));
    LinearLayout h = new LinearLayout(c);
    h.setGravity(Gravity.CENTER_VERTICAL);
    h.addView(chu(c, ten, 15, Ve.CHU, true), new LayoutParams(0, -2, 1));
    lai = Ve.nut(c, R.drawable.i_lai, 18, "Về mặc định", x -> dat(this.macDinh, true));
    lai.setImageTintList(android.content.res.ColorStateList.valueOf(Ve.MO));
    h.addView(lai, new LayoutParams(dp(40), dp(36)));
    so = Ve.so(c, 15, Ve.NHAN);
    so.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
    so.setMinWidth(dp(48));
    so.setPadding(dp(6), 0, 0, 0);
    so.setOnClickListener(x -> go());
    h.addView(so, new LayoutParams(-2, dp(36)));
    addView(h);
    if (giai != null) addView(chu(c, giai, 12.5f, Ve.MO, false));
    thanh = new Thanh(c);
    addView(thanh, new LayoutParams(-1, dp(44)));
    dat(v, false);
  }

  static TextView chu(Context c, String s, float sp, int mau, boolean dam) {
    return Ve.chu(c, s, sp, mau, dam ? 1 : 0);
  }

  private int dp(float x) { return Math.round(x * d); }

  static String viet(float v) {
    if (Math.abs(v - Math.round(v)) < .001f) return "" + Math.round(v);
    String s = String.format(Locale.ROOT, "%.2f", v);
    return s.endsWith("0") ? s.substring(0, s.length() - 1) : s;
  }

  void dat(float moi, boolean bao) {
    v = Math.max(min, Math.min(max, moi));
    so.setText(donVi.equals("×") ? "×" + viet(v) : viet(v) + (donVi.isEmpty() ? "" : " " + donVi));
    so.setTextColor(Ve.NHAN);
    lai.setVisibility(Math.abs(v - macDinh) > .001f ? VISIBLE : INVISIBLE);
    thanh.setContentDescription(ten + " " + so.getText());
    thanh.invalidate();
    if (bao) nghe.doi(v);
  }

  /** Màu chủ đạo vừa đổi. */
  void toLai() { so.setTextColor(Ve.NHAN); }

  /** Thanh chọn sắc màu: rãnh là cả dải màu. */
  void cauVong() { thanh.vong = true; thanh.invalidate(); }

  private void go() {
    hoi(getContext(), ten, "Từ " + viet(min) + " đến " + viet(max) + (donVi.isEmpty() ? "" : " " + donVi), viet(v), true, s -> {
      try {
        float x = Float.parseFloat(s.trim().replace(',', '.'));
        if (x < min || x > max) {
          Toast.makeText(getContext(), "Nhập từ " + viet(min) + " đến " + viet(max), Toast.LENGTH_SHORT).show();
          return;
        }
        dat(x, true);
      } catch (NumberFormatException e) {
        Toast.makeText(getContext(), "Chưa phải là một con số", Toast.LENGTH_SHORT).show();
      }
    });
  }

  interface Tra { void co(String s); }

  static void hoi(Context c, String ten, String giai, String san, boolean laSo, Tra tra) {
    float d = c.getResources().getDisplayMetrics().density;
    EditText e = new EditText(c);
    e.setInputType(laSo ? InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED
        : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
    e.setSingleLine();
    e.setText(san);
    e.setSelectAllOnFocus(true);
    // Màn hình ngang: đừng để bàn phím chiếm cả màn hình.
    e.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI | android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
    FrameLayout f = new FrameLayout(c);
    f.setPadding((int) (22 * d), (int) (8 * d), (int) (22 * d), 0);
    f.addView(e);
    AlertDialog a = new AlertDialog.Builder(c, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle(ten).setMessage(giai).setView(f)
        .setPositiveButton("Xong", (x, w) -> tra.co(e.getText().toString()))
        .setNegativeButton("Huỷ", null).create();
    a.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
    e.setOnEditorActionListener((x, id, k) -> { a.dismiss(); tra.co(e.getText().toString()); return true; });
    a.show();
    e.requestFocus();
  }

  private final class Thanh extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float x0, y0;
    private boolean keo;
    boolean vong;

    Thanh(Context c) { super(c); }

    private float viTri(float g) {
      for (int i = 1; i < moc.length; i++)
        if (g <= moc[i]) return (i - 1 + (g - moc[i - 1]) / (moc[i] - moc[i - 1])) / (moc.length - 1);
      return 1;
    }

    @Override protected void onDraw(Canvas c) {
      // Rãnh dày, tay nắm là một vạch đứng: dễ thấy và dễ nắm hơn chấm tròn nhỏ.
      float le = 10 * d, w = getWidth() - 2 * le, y = getHeight() / 2f, x = le + w * viTri(v), h = 5 * d, khe = 6 * d;
      if (vong) {
        int[] m = new int[7];
        for (int i = 0; i < 7; i++) m[i] = android.graphics.Color.HSVToColor(new float[] {i * 60, .5f, 1});
        p.setShader(new android.graphics.LinearGradient(le, 0, le + w, 0, m, null, android.graphics.Shader.TileMode.CLAMP));
      }
      p.setColor(vong ? -1 : Khoi.ranh());
      if (x + khe < le + w) c.drawRoundRect(x + khe, y - h, le + w + 4 * d, y + h, h, h, p);
      p.setColor(vong ? -1 : Ve.NHAN);
      if (x - khe > le - 4 * d) c.drawRoundRect(le - 4 * d, y - h, x - khe, y + h, h, h, p);
      p.setShader(null);
      p.setColor(Ve.CHU);
      float r = (keo ? 1.5f : 2.25f) * d;
      c.drawRoundRect(x - r, y - 13 * d, x + r, y + 13 * d, r, r, p);
    }

    private void theo(float x) {
      float f = Math.max(0, Math.min(1, (x - 10 * d) / (getWidth() - 20 * d)));
      float moi = moc[Math.round(f * (moc.length - 1))];
      if (Math.abs(moi - v) > .0001f) {
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        dat(moi, true);
      }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN: x0 = e.getX(); y0 = e.getY(); keo = false; return true;
        case MotionEvent.ACTION_MOVE:
          // Chỉ nhận khi kéo ngang, để cuộn bảng không vô tình đổi giá trị.
          if (!keo && Math.abs(e.getX() - x0) > ViewConfiguration.get(getContext()).getScaledTouchSlop() * .6f
              && Math.abs(e.getX() - x0) > Math.abs(e.getY() - y0)) {
            keo = true;
            getParent().requestDisallowInterceptTouchEvent(true);
          }
          if (keo) theo(e.getX());
          break;
        case MotionEvent.ACTION_UP: if (!keo) theo(e.getX()); keo = false; invalidate(); break;
        case MotionEvent.ACTION_CANCEL: keo = false; invalidate(); break;
      }
      return true;
    }
  }
}
