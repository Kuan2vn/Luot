package dev.n3on.tua;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.TextView;

/** Màu, chữ và các mảnh ghép chung. Màu mặc định cùng tông với giao diện "Rạp Đêm" của Jellyfin. */
final class Ve {
  /** Nền trang, mặt bảng, rồi các lớp nổi dần. Đổi theo màu chủ đạo. */
  static int NEN = 0xFF0B1219, MAT = 0xFF141E28, MAT2 = 0xFF22303D, MAT3 = 0xFF2B3A47;
  /** NHAN: màu chủ đạo, MUC: chữ nằm trên màu đó, MO: chữ phụ. */
  static int MO = 0xFF9DB0BD, NHAN = 0xFF86E3CF, MUC = 0xFF06231E;
  static final int CHU = 0xFFEEF4F7, GON = 0x33FFFFFF;
  static final int VIEN = 0x1EFFFFFF, CHIA = 0x12FFFFFF;

  // ---------- Màu chủ đạo ----------

  static final int THEO_MAY = 100, TU_CHON = 101;
  static final String[] TEN_MAU = {"Bạc hà", "Xanh trời", "Xanh lam", "Tím", "Hồng", "San hô", "Cam", "Vàng", "Xanh lá", "Trắng"};
  static final int[] MAU = {0xFF86E3CF, 0xFF86D3F7, 0xFFA3BDFF, 0xFFC9B3FF, 0xFFFFB0D0, 0xFFFFA699, 0xFFFFBC80, 0xFFF3D668, 0xFFB0E08C, 0xFFE8EDF0};

  static int mauTheoMay(Context c) { return c.getColor(android.R.color.system_accent1_200); }

  static int mauTuChon(Dat dat) { return Color.HSVToColor(new float[] {dat.le("mauSac", 200), dat.le("mauDam", 45) / 100, 1}); }

  /** Đọc màu đã chọn và tính ra cả bộ màu. */
  static void datMau(Context c, Dat dat) {
    int k = dat.so("mau", 0);
    NHAN = k == THEO_MAY ? mauTheoMay(c) : k == TU_CHON ? mauTuChon(dat) : MAU[k >= 0 && k < MAU.length ? k : 0];
    float[] h = new float[3];
    Color.colorToHSV(NHAN, h);
    // Bạc hà đi với nền ngả lam như Jellyfin; các màu khác lấy nền ngả nhẹ theo chính màu đó.
    boolean goc = NHAN == MAU[0];
    float t = goc ? 209 : h[0], s = goc ? 1 : Math.min(1, h[1] * 1.8f) * .55f;
    NEN = hsv(t, .55f * s, .098f);
    MAT = hsv(t, .5f * s, .157f);
    MAT2 = hsv(t, .44f * s, .24f);
    MAT3 = hsv(t, .39f * s, .28f);
    MO = hsv(t, .17f * s, .74f);
    // Màu tự chọn có thể khá sẫm: khi đó chữ bên trên phải là trắng.
    MUC = Color.luminance(NHAN) > .22f ? hsv(h[0], Math.min(.8f, h[1] * 2), .14f) : 0xFFFFFFFF;
  }

  private static int hsv(float h, float s, float v) { return Color.HSVToColor(new float[] {h, s, v}); }

  /** Cùng màu, trong suốt bớt. */
  static int mo(int mau, int a) { return a << 24 | mau & 0xFFFFFF; }

  private static final Typeface[] F = new Typeface[3];

  /** dam: 0 thường, 1 vừa, 2 đậm. */
  static Typeface phong(Context c, int dam) {
    if (F[dam] == null) F[dam] = c.getApplicationContext().getResources().getFont(new int[] {R.font.chu, R.font.chu_vua, R.font.chu_dam}[dam]);
    return F[dam];
  }

  static final String[] TEN_PHONG = {"Của Lướt", "Của máy", "Có chân", "Hẹp", "Đều nét"};
  private static final String[] HO = {null, "sans-serif", "serif", "sans-serif-condensed", "monospace"};
  private static Typeface rieng;

  static java.io.File tepPhong(Context c) { return new java.io.File(c.getFilesDir(), "phong-phu-de"); }

  /** Phông riêng của người dùng; null nếu chưa có hoặc tệp hỏng. */
  static Typeface phongRieng(Context c) {
    if (rieng == null && tepPhong(c).exists()) rieng = new Typeface.Builder(tepPhong(c)).build();
    return rieng;
  }

  static Typeface phongPd(Context c, int kieu, boolean dam) {
    Typeface t = kieu == 5 ? phongRieng(c) : kieu > 0 && kieu < HO.length ? Typeface.create(HO[kieu], Typeface.NORMAL) : null;
    return t == null ? phong(c, dam ? 2 : 1) : Typeface.create(t, dam ? 700 : 400, false);
  }

  /** Chép phông vừa chọn vào app. Trả về false nếu tệp không phải phông chữ. */
  static boolean nhanPhong(Context c, android.net.Uri u) {
    java.io.File tam = new java.io.File(c.getCacheDir(), "phong-tam");
    try (java.io.InputStream in = c.getContentResolver().openInputStream(u); java.io.OutputStream o = new java.io.FileOutputStream(tam)) {
      byte[] b = new byte[65536];
      long tong = 0;
      for (int n; (n = in.read(b)) > 0; ) { o.write(b, 0, n); if ((tong += n) > 40 << 20) return false; }
    } catch (java.io.IOException | RuntimeException e) { return false; }
    Typeface t = new Typeface.Builder(tam).build();
    if (t == null || !tam.renameTo(tepPhong(c))) { tam.delete(); return false; }
    rieng = t;
    return true;
  }

  static TextView chu(Context c, String s, float sp, int mau, int dam) {
    TextView t = new TextView(c);
    t.setText(s);
    t.setTextSize(sp);
    t.setTextColor(mau);
    t.setTypeface(phong(c, dam));
    t.setIncludeFontPadding(false);
    t.setLineSpacing(0, 1.05f);
    return t;
  }

  /** Số chạy liên tục (đồng hồ, thời gian tua): các chữ số rộng bằng nhau để không rung. */
  static TextView so(Context c, float sp, int mau) {
    TextView t = new TextView(c);
    t.setTextSize(sp);
    t.setTextColor(mau);
    t.setTypeface(Typeface.create("sans-serif-medium", 0));
    t.setFontFeatureSettings("tnum");
    t.setIncludeFontPadding(false);
    t.setSingleLine();
    return t;
  }

  static GradientDrawable nen(int mau, float r) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(mau);
    g.setCornerRadius(r);
    return g;
  }

  static GradientDrawable khoi(int nen, int vien, float r, float dayVien) {
    GradientDrawable g = nen(nen, r);
    if (vien != 0) g.setStroke(Math.max(1, Math.round(dayVien)), vien);
    return g;
  }

  static Drawable bamKhoi(int nen, int vien, float r, float dayVien) {
    return new RippleDrawable(ColorStateList.valueOf(GON), khoi(nen, vien, r, dayVien), nen(-1, r));
  }

  static Drawable bam(int mau, float r) {
    return new RippleDrawable(ColorStateList.valueOf(GON), mau == 0 ? null : nen(mau, r), nen(-1, r));
  }

  /** Nút biểu tượng: vùng bấm do khung quyết định, hình cỡ dp ở giữa. */
  static ImageView nut(Context c, int icon, float co, String mota, View.OnClickListener l) {
    float d = c.getResources().getDisplayMetrics().density;
    ImageView v = new ImageView(c) {
      @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        int x = Math.max(0, Math.round((w - co * d) / 2)), y = Math.max(0, Math.round((h - co * d) / 2));
        setPadding(x, y, x, y);
      }
    };
    v.setImageResource(icon);
    v.setImageTintList(ColorStateList.valueOf(CHU));
    v.setContentDescription(mota);
    v.setScaleType(ImageView.ScaleType.FIT_CENTER);
    v.setBackground(bam(0, 99 * d));
    v.setOnClickListener(l);
    return v;
  }

  static ImageView hinh(Context c, int icon, int mau) {
    ImageView v = new ImageView(c);
    v.setImageResource(icon);
    v.setImageTintList(ColorStateList.valueOf(mau));
    return v;
  }

  static TextView nutChu(Context c, String s, boolean chinh, Runnable r) {
    float d = c.getResources().getDisplayMetrics().density;
    TextView t = chu(c, s, 14.5f, chinh ? MUC : CHU, 2);
    t.setGravity(Gravity.CENTER);
    t.setPadding((int) (18 * d), 0, (int) (18 * d), 0);
    t.setBackground(bam(chinh ? NHAN : Khoi.coKhung() ? 0x29FFFFFF : MAT2, 16 * d));
    t.setOnClickListener(x -> r.run());
    return t;
  }

  static CompoundButton congTac(Context c, boolean bat) {
    float d = c.getResources().getDisplayMetrics().density;
    CompoundButton s = new CompoundButton(c) {
      private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
      private float x = bat ? 1 : 0;
      @Override protected void onMeasure(int w, int h) { setMeasuredDimension((int) (50 * d), (int) (30 * d)); }
      @Override protected void onDraw(Canvas v) {
        x += ((isChecked() ? 1 : 0) - x) * .35f;
        if (Math.abs((isChecked() ? 1 : 0) - x) > .01f) postInvalidateOnAnimation();
        float h = getHeight(), r = (8 + 2.5f * x) * d;
        p.setColor(tron(Khoi.ranh(), NHAN, x));
        v.drawRoundRect(0, 0, getWidth(), h, h / 2, h / 2, p);
        p.setColor(tron(MO, MUC, x));
        v.drawCircle(h / 2 + (getWidth() - h) * x, h / 2, r, p);
      }
      // Công tắc tự vẽ, không có hình nền: Android không tự vẽ lại khi đổi trạng thái.
      @Override public void setChecked(boolean b) { super.setChecked(b); invalidate(); }
      @Override public CharSequence getAccessibilityClassName() { return "android.widget.Switch"; }
    };
    s.setClickable(true);
    s.setBackground(null);
    s.setChecked(bat);
    return s;
  }

  static int tron(int a, int b, float x) { return (int) new android.animation.ArgbEvaluator().evaluate(Math.max(0, Math.min(1, x)), a, b); }
}
