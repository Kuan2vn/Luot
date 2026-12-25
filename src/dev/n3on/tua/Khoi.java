package dev.n3on.tua;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * Kiểu khối của giao diện, theo Cone: các nút trên hình, thẻ báo và bảng cài đặt được làm bằng gì.
 * TRON là kiểu YouTube: không khung, nút nằm thẳng trên hình.
 */
final class Khoi {
  static final int TRON = 0, KINH = 1, NOI = 2, DAT = 3, TRANH = 4, VIEN = 5;
  static final String[] TEN = {"YouTube", "Kính lỏng", "Khối nổi", "Đất nặn", "Truyện tranh", "Viền mảnh"};
  static final String[] MO_TA = {"Không khung, nút nằm thẳng trên hình.", "Trong suốt, làm mờ và bẻ cong hình phía sau.", "Khối đặc bo tròn, có bóng.",
      "Phồng và tròn như nặn bằng tay.", "Nét mực đậm, bóng cứng.", "Chỉ một đường viền mỏng."};

  static int kieu = TRON;
  /** Độ trong của kính, 0 tới 1. */
  static float trong = .6f;
  /** Mép kính bẻ cong hình phía sau. */
  static boolean cong = true;

  static void doc(Dat dat) {
    int k = dat.so("khoi", TRON);
    kieu = k < 0 || k >= TEN.length ? TRON : k;
    trong = dat.le("khoiTrong", 60) / 100;
    cong = dat.bat("khoiCong", true);
  }

  /** Rãnh thanh trượt và công tắc đang tắt: trong khối thì trắng mờ để nổi trên mọi nền. */
  static int ranh() { return coKhung() ? 0x3DFFFFFF : Ve.MAT3; }

  static boolean coKhung() { return kieu != TRON; }

  // ---------- Hình phim phía sau kính ----------

  /** Ảnh nhỏ của phim (rõ và nhoè) cùng chỗ phim nằm trên màn hình (px). */
  static final class Phim {
    final Bitmap ro, mo;
    final BitmapShader sRo, sMo;
    float x, y, w, h;
    Phim(Bitmap ro, Bitmap mo) {
      this.ro = ro; this.mo = mo;
      sRo = new BitmapShader(ro, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
      sMo = new BitmapShader(mo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
      if (Build.VERSION.SDK_INT >= 33) { sRo.setFilterMode(BitmapShader.FILTER_MODE_LINEAR); sMo.setFilterMode(BitmapShader.FILTER_MODE_LINEAR); }
    }
  }

  static volatile Phim phim;
  /** Lớp giao diện đang quay mấy lần 90° so với hình. */
  static int goc;
  private static final List<WeakReference<View>> khach = new ArrayList<>();

  /** Các view có kính: vẽ lại mỗi khi hình phim phía sau đổi. */
  static void ghi(View v) {
    for (int i = khach.size() - 1; i >= 0; i--) { View x = khach.get(i).get(); if (x == null) khach.remove(i); else if (x == v) return; }
    khach.add(new WeakReference<>(v));
  }

  static void veLai() {
    for (int i = khach.size() - 1; i >= 0; i--) {
      View v = khach.get(i).get();
      if (v == null) khach.remove(i); else if (v.isAttachedToWindow() && v.isShown()) v.invalidate();
    }
  }

  // ---------- Vẽ ----------

  private static final String CHUNG =
      "uniform float4 o; uniform float bo, d;\n"
      + "float sd(float2 p, out float2 n) {\n"
      + "  float2 h = (o.zw - o.xy) * .5, q = p - (o.xy + o.zw) * .5, a = abs(q) - h + bo;\n"
      + "  n = (a.x > 0. && a.y > 0. ? normalize(a) : a.x > a.y ? float2(1., 0.) : float2(0., 1.)) * float2(q.x < 0. ? -1. : 1., q.y < 0. ? -1. : 1.);\n"
      + "  return length(max(a, 0.)) + min(max(a.x, a.y), 0.) - bo;\n"
      + "}\n";

  /** Kính: hình phía sau nhoè nhẹ, cong lại ở mép, viền bắt sáng từ trên trái. */
  private static final String KINH_S = CHUNG
      + "uniform shader ro, mo; uniform float2 coRo, coMo, xo; uniform float4 cho; uniform float nhoe, toi, cong;\n"
      + "half3 lay(float2 p) {\n"
      + "  float2 q = (float2(p.x * xo.x - p.y * xo.y, p.x * xo.y + p.y * xo.x) - cho.xy) / cho.zw, v = smoothstep(float2(-.004), float2(.004), q) * smoothstep(float2(1.004), float2(.996), q);\n"
      + "  q = clamp(q, 0., 1.);\n"
      + "  return mix(ro.eval(q * coRo).rgb, mo.eval(q * coMo).rgb, nhoe) * v.x * v.y;\n"
      + "}\n"
      + "half4 main(float2 p) {\n"
      + "  float2 n; float s = sd(p, n), a = smoothstep(.6, -.6, s);\n"
      + "  if (a <= 0.) return half4(0.);\n"
      + "  float day = min(20. * d, min(o.z - o.x, o.w - o.y) * .46), m = pow(1. - clamp(-s / day, 0., 1.), 2.2);\n"
      + "  float2 u = n * m * day * 1.25 * cong;\n"
      + "  half3 c = m < .01 ? lay(p) : half3(lay(p - u * .92).r, lay(p - u).g, lay(p - u * 1.08).b);\n"
      + "  float l = dot(c, half3(.3, .59, .11));\n"
      + "  c = mix(half3(l), c, 1.4) * (1. - toi - .26 * l);\n"
      + "  float k = (p.y - o.y) / (o.w - o.y);\n"
      + "  c += mix(.13, .035, smoothstep(0., .5, k));\n"
      + "  float vien = smoothstep(1.5 * d, .1 * d, abs(s + .75 * d));\n"
      + "  c += vien * (.1 + .5 * pow(max(dot(n, float2(-.33, -.944)), 0.), 2.) + .2 * pow(max(dot(n, float2(.33, .944)), 0.), 3.)) + m * .035;\n"
      + "  return half4(clamp(c, 0., 1.) * a, a);\n"
      + "}\n";

  /** Đất nặn: sáng phồng ở mép trên, tối dần ở mép dưới. */
  private static final String DAT_S = CHUNG
      + "layout(color) uniform half4 mau;\n"
      + "half4 main(float2 p) {\n"
      + "  float2 n; float s = sd(p, n), a = smoothstep(.6, -.6, s) * mau.a, co = min(o.z - o.x, o.w - o.y);\n"
      + "  float t = min(9. * d, co * .3), b = min(13. * d, co * .42);\n"
      + "  half3 c = mau.rgb;\n"
      + "  c += .3 * pow(1. - clamp(-s / t, 0., 1.), 1.7) * max(-n.y, 0.);\n"
      + "  c *= 1. - .55 * pow(1. - clamp(-s / b, 0., 1.), 1.4) * max(n.y, 0.);\n"
      + "  return half4(clamp(c, 0., 1.) * a, a);\n"
      + "}\n";

  private static final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private static Object sKinh, sDat;

  /** Vẽ một khối trong khung r, bo góc bo. dx, dy: chỗ của khung vẽ trên màn hình, để kính lấy đúng phần hình phía sau. alpha: 0 tới 1. dac: khối lớn có nhiều chữ, cần nền đậm hơn. */
  static void ve(Canvas c, int kieu, RectF r, float bo, float d, float dx, float dy, float alpha, boolean dac, Phim ph) { ve(c, kieu, r, bo, d, dx, dy, alpha, dac, ph, !dac); }

  private static void ve(Canvas c, int kieu, RectF r, float bo, float d, float dx, float dy, float alpha, boolean dac, Phim ph, boolean bong) {
    if (kieu == TRON || r.width() <= 0 || alpha <= 0) return;
    bo = Math.min(bo, Math.min(r.width(), r.height()) / 2);
    p.reset();
    p.setAntiAlias(true);
    int al = Math.round(255 * Math.min(1, alpha));
    switch (kieu) {
      case KINH:
        if (Build.VERSION.SDK_INT >= 33 && ph != null) {
          if (sKinh == null) sKinh = new RuntimeShader(KINH_S);
          RuntimeShader s = (RuntimeShader) sKinh;
          chung(s, r, bo, d);
          s.setInputShader("ro", ph.sRo);
          s.setInputShader("mo", ph.sMo);
          s.setFloatUniform("coRo", ph.ro.getWidth(), ph.ro.getHeight());
          s.setFloatUniform("coMo", ph.mo.getWidth(), ph.mo.getHeight());
          s.setFloatUniform("cho", ph.x - dx, ph.y - dy, Math.max(1, ph.w), Math.max(1, ph.h));
          int g = ph == phim ? goc : 0; // ảnh xem thử trong cài đặt không quay
          s.setFloatUniform("xo", g == 0 ? 1 : g == 2 ? -1 : 0, g == 1 ? 1 : g == 3 ? -1 : 0);
          s.setFloatUniform("cong", cong ? 1 : 0);
          s.setFloatUniform("nhoe", dac ? 1 : Math.max(0, Math.min(1, 1.15f - trong)));
          s.setFloatUniform("toi", dac ? .72f - .2f * trong : .52f - .4f * trong);
          p.setShader(s);
          p.setAlpha(al);
          c.drawRect(r.left - 1, r.top - 1, r.right + 1, r.bottom + 1, p);
        } else { // chưa có hình phía sau, hoặc máy cũ: kính mờ đơn giản
          p.setColor(Ve.mo(dac ? Ve.tron(Ve.NEN, 0xFF000000, .1f) : 0xFF121216, dac ? 0xE6 : Math.round(255 * (.72f - .34f * trong))));
          p.setAlpha(p.getAlpha() * al / 255);
          c.drawRoundRect(r, bo, bo, p);
          vienSang(c, r, bo, d, al, .13f, .42f);
        }
        break;
      case NOI:
        p.setColor(dac ? Ve.MAT : 0xFF1A1A1E);
        p.setAlpha((dac ? 255 : 214) * al / 255);
        if (bong) p.setShadowLayer(9 * d, 0, 4 * d, Ve.mo(0, 120 * al / 255));
        c.drawRoundRect(r, bo, bo, p);
        p.clearShadowLayer();
        vienSang(c, r, bo, d, al, 0, .2f);
        break;
      case DAT:
        int m = dac ? Ve.tron(Ve.MAT, Ve.NHAN, .06f) : Ve.tron(0xFF1D1D22, Ve.NHAN, .17f);
        if (Build.VERSION.SDK_INT >= 33) {
          if (sDat == null) sDat = new RuntimeShader(DAT_S);
          RuntimeShader s = (RuntimeShader) sDat;
          chung(s, r, bo, d);
          s.setColorUniform("mau", m);
          p.setShader(s);
          p.setAlpha(al);
          c.drawRect(r.left - 1, r.top - 1, r.right + 1, r.bottom + 1, p);
        } else { p.setColor(m); p.setAlpha(al); c.drawRoundRect(r, bo, bo, p); }
        break;
      case TRANH:
        float w = 2 * d;
        if (!dac) {
          p.setColor(Ve.NHAN); p.setAlpha(al);
          c.drawRoundRect(r.left + 3 * d, r.top + 3.5f * d, r.right + 3 * d, r.bottom + 3.5f * d, bo, bo, p);
        }
        p.setColor(dac ? Ve.MAT : 0xFF131316); p.setAlpha(al);
        c.drawRoundRect(r, bo, bo, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); p.setColor(0xFFFFFFFF); p.setAlpha(al);
        c.drawRoundRect(r.left + w / 2, r.top + w / 2, r.right - w / 2, r.bottom - w / 2, bo - w / 2, bo - w / 2, p);
        break;
      case VIEN:
        p.setColor(dac ? Ve.NEN : 0xFF000000); p.setAlpha((dac ? 242 : 92) * al / 255);
        c.drawRoundRect(r, bo, bo, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d); p.setColor(0xFFFFFFFF); p.setAlpha((dac ? 46 : 92) * al / 255);
        c.drawRoundRect(r.left + d / 2, r.top + d / 2, r.right - d / 2, r.bottom - d / 2, bo, bo, p);
        break;
    }
  }

  private static void chung(RuntimeShader s, RectF r, float bo, float d) {
    s.setFloatUniform("o", r.left, r.top, r.right, r.bottom);
    s.setFloatUniform("bo", bo);
    s.setFloatUniform("d", d);
  }

  /** Viền sáng ở mép trên, nhạt dần xuống dưới. */
  private static void vienSang(Canvas c, RectF r, float bo, float d, int al, float duoi, float tren) {
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(d);
    p.setColor(-1);
    p.setAlpha(al);
    p.setShader(new LinearGradient(0, r.top, 0, r.top + Math.min(r.height(), 40 * d), Ve.mo(-1, Math.round(255 * tren)), Ve.mo(-1, Math.round(255 * duoi)), Shader.TileMode.CLAMP));
    c.drawRoundRect(r.left + d / 2, r.top + d / 2, r.right - d / 2, r.bottom - d / 2, bo - d / 2, bo - d / 2, p);
    p.setShader(null);
  }

  /** Nền một view theo kiểu khối đang chọn. */
  static final class Nen extends Drawable {
    private final View v;
    private final float bo, d;
    private final boolean dac;
    private final int[] cho = new int[2];
    private final RectF r = new RectF();
    private int al = 255;

    Nen(View v, float bo, boolean dac) { this.v = v; this.bo = bo; this.dac = dac; d = v.getResources().getDisplayMetrics().density; if (kieu == KINH) ghi(v); }
    @Override public void draw(Canvas c) {
      r.set(getBounds());
      if (kieu == TRANH && !dac) { r.right -= 3 * d; r.bottom -= 3.5f * d; }
      if (kieu == KINH) v.getLocationInWindow(cho);
      ve(c, kieu, r, bo, d, cho[0], cho[1], al / 255f, dac, phim, false); // bóng sẽ bị cắt ở mép view
    }
    @Override public void setAlpha(int a) { al = a; invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    @Override public void getOutline(android.graphics.Outline o) { o.setRoundRect(getBounds(), Math.min(bo, Math.min(getBounds().width(), getBounds().height()) / 2f)); o.setAlpha(0); }
  }

  /** Nền một nhóm dòng trong cài đặt, theo kiểu khối đang chọn. Bảng đã là kính rồi thì nhóm chỉ là lớp sáng mỏng, không lồng kính vào kính. */
  static Drawable hop(View v, boolean trenHinh) {
    float d = v.getResources().getDisplayMetrics().density;
    switch (kieu) {
      case KINH: return Ve.khoi(trenHinh ? 0x14FFFFFF : Ve.MAT, 0x1FFFFFFF, 18 * d, d);
      case NOI: case DAT: case TRANH: return new Hop(d);
      case VIEN: return Ve.khoi(0, 0x33FFFFFF, 12 * d, d);
      default: return Ve.nen(trenHinh ? Ve.mo(Ve.MAT2, 0x66) : Ve.MAT, 16 * d);
    }
  }

  private static final class Hop extends Drawable {
    private final float d;
    private final RectF r = new RectF();
    Hop(float d) { this.d = d; }
    @Override public void draw(Canvas c) {
      r.set(getBounds());
      if (kieu == TRANH) {
        r.right -= 4 * d; r.bottom -= 4 * d;
        p.reset(); p.setAntiAlias(true); p.setColor(Ve.NHAN);
        c.drawRoundRect(r.left + 4 * d, r.top + 4 * d, r.right + 4 * d, r.bottom + 4 * d, 14 * d, 14 * d, p);
      }
      ve(c, kieu, r, (kieu == DAT ? 24 : kieu == TRANH ? 14 : 18) * d, d, 0, 0, 1, true, null);
    }
    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
  }

  /** Nền có hiệu ứng khi chạm. */
  static Drawable bam(View v, float bo) {
    return new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(Ve.GON), new Nen(v, bo, false), Ve.nen(-1, bo));
  }
}
