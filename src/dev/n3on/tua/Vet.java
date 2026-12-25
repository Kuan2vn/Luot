package dev.n3on.tua;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RuntimeShader;
import android.os.Build;

/** Các kiểu thanh tiến trình của Cone, vẽ bằng một shader: ánh sáng cộng vào hình nên có lõi nóng và quầng loe dần. */
final class Vet {
  static final int MANH = 0, VET = 1, CHAY = 2, NEON = 3, SONG = 4, LUA = 5, PHANG = 6;
  static final String[] TEN = {"Mảnh", "Vệt sáng", "Dải màu chảy", "Đèn neon", "Gợn sóng", "Lửa", "Phẳng"};
  static final String[] TEN_DAI = {"Màu chủ đạo", "Hoàng hôn", "Cực quang", "Biển nông", "Kẹo ngọt", "Tím", "Lá non", "Than hồng", "Vàng kim", "Băng", "Cầu vồng"};
  private static final int[][] DAI = {null, {0xFFFFD166, 0xFFFF9147, 0xFFFF4E6A}, {0xFF22D3EE, 0xFF7A5CFF, 0xFFFF5EDB}, {0xFF2DD4BF, 0xFF38A3FF, 0xFF6D7BFF},
      {0xFFFF7EB6, 0xFFFFB3D1, 0xFFA78BFA}, {0xFFE879F9, 0xFFA855F7, 0xFF6366F1}, {0xFFFDE047, 0xFFA3E635, 0xFF34D399}, {0xFFFFD9A0, 0xFFFF8A1F, 0xFFFF3B2F},
      {0xFFFFF0B3, 0xFFFFC533, 0xFFD98A00}, {0xFFE0F7FF, 0xFF7DD3FC, 0xFF38BDF8}, {0xFFFF5E5B, 0xFF4ADE80, 0xFF5B8CFF}};

  /** Ba màu của một dải, màu đầu nằm ở đầu thanh. Không chọn dải thì lấy quanh màu chủ đạo. */
  static int[] mau(int dai, int kieu) {
    if (dai > 0 && dai < DAI.length) return DAI[dai];
    int n = Ve.NHAN;
    if (kieu == LUA) return new int[] {0xFFFFE680, 0xFFFF751A, 0xFFBF1703};
    if (kieu != CHAY && kieu != SONG) return new int[] {n, n, n};
    return new int[] {xoay(n, -38), n, xoay(n, 42)};
  }

  private static int xoay(int m, float do_) {
    float[] h = new float[3];
    Color.colorToHSV(m, h);
    h[0] = (h[0] + do_ + 360) % 360;
    h[1] = Math.max(.35f, h[1]);
    return Color.HSVToColor(h);
  }

  static boolean dong(int kieu) { return kieu != MANH && kieu != PHANG; }

  private static final String S =
      "uniform float2 R; uniform float S, X, Y, H, T, G, E, W, A, P0, B; uniform int M;\n"
      + "layout(color) uniform float4 C0; layout(color) uniform float4 C1; layout(color) uniform float4 C2;\n"
      // Số ngẫu nhiên bằng phép nhân chia số nguyên nhỏ, GPU nào cũng ra y hệt. Cách dùng sin() của Cone sai số trên GPU điện thoại, sáng thành từng ô.
      + "float md(float x) { return x - 289. * floor((x + .5) / 289.); }\n"
      + "float pm(float x) { return md((34. * x + 1.) * x); }\n"
      + "float h2(float2 p) { return pm(md(pm(md(p.x)) + p.y)) / 288.; }\n"
      + "float nz(float2 p) { float2 i = floor(p), f = fract(p); f = f * f * (3. - 2. * f); return mix(mix(h2(i), h2(i + float2(1., 0.)), f.x), mix(h2(i + float2(0., 1.)), h2(i + 1.), f.x), f.y); }\n"
      + "float fb(float2 p) { return nz(p) * .55 + nz(p * 2.03 + 7.) * .3 + nz(p * 4.1 + 13.) * .15; }\n"
      + "float box(float2 p, float2 a, float2 b, float r) { float2 c = (a + b) / 2., d = abs(p - c) - (b - a) / 2. + r; return length(max(d, 0.)) + min(max(d.x, d.y), 0.) - r; }\n"
      + "float3 ramp(float t) { t = fract(t) * 3.; return t < 1. ? mix(C0.rgb, C1.rgb, smoothstep(0., 1., t)) : t < 2. ? mix(C1.rgb, C2.rgb, smoothstep(1., 2., t)) : mix(C2.rgb, C0.rgb, smoothstep(2., 3., t)); }\n"
      + "float3 chay(float t) { return t < .5 ? mix(C2.rgb, C1.rgb, t * 2.) : mix(C1.rgb, C0.rgb, t * 2. - 1.); }\n"
      + "half4 main(float2 fc) {\n"
      + "  float2 p = float2(fc.x, R.y - fc.y) / S; float3 tr = float3(1.);\n"
      + "  float d = X - p.x, y = p.y - Y, ay = abs(y), aa = .75 / S, t = T;\n"
      + "  float4 c = float4(0.); float3 lit = float3(0.), fill = C0.rgb, rc = chay(clamp((p.x - P0) / max(X - P0, 1.), 0., 1.));\n"
      + "  float st = smoothstep(P0 - 5., P0 + 7., p.x), sd = length(float2(max(max(P0 - p.x, p.x - X), 0.), ay)), wob = 0.;\n"
      + "  if (M == 4) wob = A * smoothstep(0., 18., d) * smoothstep(P0, P0 + 18., p.x) * sin(p.x / 7.2 - t * 3.4);\n"
      + "  float va = .24 + .13 * step(p.x, B);\n" // phần đã tải sẵn sáng hơn một chút
      + "  c = float4(tr * va, va) * smoothstep(aa, -aa, box(p, float2(M == 4 ? X + 5. : P0, Y - H), float2(W - P0, Y + H), H));\n"
      + "  float sl = M == 4 ? 1. + pow(abs(A / 7.2 * cos(p.x / 7.2 - t * 3.4)), 2.) : 1., th = M == 4 ? min(H, 2.6) : H;\n"
      + "  float cov = X > P0 + .3 ? smoothstep(aa, -aa, box(p - float2(0., wob), float2(P0, Y - th), float2(max(X, P0 + .01), Y + th), th) / sqrt(sl)) : 0.;\n"
      + "  float hot = exp(-max(d, 0.) / 52.), core = exp(-pow(max(d - 3., 0.) / 34., 1.6)), flow = E > .001 ? fb(float2((d - t * 46.) / 64., y / 30. + t * .13)) : .5;\n"
      + "  if (M == 1) {\n"
      + "    fill = mix(mix(rc, float3(1.), .07), float3(1.), clamp(max(core, hot * .72), 0., 1.));\n"
      + "    float dd = max(d, 0.), sg = 2.2 + H * .7 + 25. * (1. - exp(-dd / 66.)), v = .62 * exp(-pow(ay / sg, 2.)) + .38 * exp(-ay / (sg * 1.05));\n"
      + "    float cone = v * smoothstep(-3., 24., d) * exp(-dd / 92.) * 1.25 * (1. + (flow - .5) * 1.1 * E) * smoothstep(P0 - 6., P0 + 80., p.x);\n"
      + "    float rr = length(float2(d > 0. ? d * .45 : d * 1.15, y * 1.05)), halo = exp(-rr / 5.5) * 1.15 + exp(-rr / 17.) * .34;\n"
      + "    lit = rc * (cone * 1.18 + exp(-sd / (H + 3.)) * st * .1) + mix(C0.rgb, float3(1.), .62) * halo * .82 + mix(C0.rgb, float3(1.), .35) * cone * exp(-ay / (H + 4.)) * .55;\n"
      + "  } else if (M == 2) {\n"
      + "    float3 q = ramp((p.x - P0) / max(W, 1.) * 1.6 - t * .055); lit = q * exp(-sd / (H * 1.1 + 3.5)) * (.42 + .16 * flow); fill = mix(q, float3(1.), .2 * hot);\n"
      + "  } else if (M == 3) {\n"
      + "    fill = mix(rc, float3(1.), smoothstep(H * 1.02, H * .2, ay) * .94);\n"
      + "    lit = rc * (exp(-sd / (H * .8 + 3.2)) * .95 + exp(-sd / 17.) * .3) * (1. + .05 * sin(t * 2.1) * E + (flow - .5) * .22 * E);\n"
      + "  } else if (M == 4) {\n"
      + "    lit = rc * exp(-abs(y - wob) / 5.) * .32 * smoothstep(-5., 3., d) * st;\n"
      + "    float k = smoothstep(aa, -aa, box(p, float2(X - 2., Y - 8. - H * .4), float2(X + 2., Y + 8. + H * .4), 2.)); fill = mix(rc, mix(C0.rgb, float3(1.), .75), k); cov = max(cov, k);\n"
      + "  } else if (M == 5) {\n"
      + "    float up = y + H * .6, hh = 8. + 17. * exp(-max(d, 0.) / 95.), n = fb(float2(p.x / 9.5, up / 13. - t * 2.3)) + .35 * nz(float2(p.x / 3.6, up / 6. - t * 4.2)) - .17;\n"
      + "    float e = clamp(1.25 * n + .62 - up / hh * 1.15, 0., 1.) * smoothstep(-6., 8., d) * st * step(0., up), a = smoothstep(.06, .5, e);\n"
      + "    float3 fc2 = mix(mix(C2.rgb, C1.rgb, smoothstep(.1, .55, e)), C0.rgb, smoothstep(.5, .95, e));\n"
      + "    fill = mix(mix(C2.rgb, C1.rgb, .45), mix(C1.rgb, C0.rgb, .5), n); c = mix(c, float4(fc2, 1.), a * .92);\n"
      + "    lit = mix(C2.rgb, C1.rgb, .6) * (up > 0. ? exp(-up / 14.) : exp(up / 6.)) * .3 * smoothstep(-20., 20., d) * st;\n"
      + "  }\n"
      + "  lit *= G * smoothstep(0., 8., min(p.y, R.y / S - p.y)); c = mix(c, float4(fill, 1.), cov);\n"
      + "  float m = max(lit.r, max(lit.g, lit.b)); float3 l = mix(1. - exp(-lit * 1.35), m > 0. ? lit / m * (1. - exp(-m * 1.35)) : lit, .65); float la = max(l.r, max(l.g, l.b));\n"
      + "  c = float4(c.rgb * (1. - la * .5) + l * (1. - cov * .4), max(c.a, la + c.a * (1. - la)));\n"
      // Rắc hạt mịn dưới một nấc màu để quầng sáng chuyển dần, không thành vằn
      + "  float g = fract(52.9829189 * fract(dot(floor(fc), float2(.06711056, .00583715)))) - .5;\n"
      + "  return half4(clamp(c + g / 255. * step(.002, c.a), 0., 1.));\n"
      + "}\n";

  private RuntimeShader s;
  private final Paint p = new Paint();

  static boolean duoc() { return Build.VERSION.SDK_INT >= 33; }

  /** Vẽ trong khung rộng w cao h (px), tâm vạch ở y. x: đầu thanh, dem: đã tải tới đâu, le: lề hai đầu, nua: nửa bề dày (dp). */
  void ve(Canvas c, int kieu, int[] m, float w, float h, float y, float x, float dem, float le, float nua, float d, float gio, float sang, float dang) {
    if (s == null) s = new RuntimeShader(S);
    s.setFloatUniform("R", w, h);
    s.setFloatUniform("S", d);
    s.setFloatUniform("X", x / d);
    s.setFloatUniform("Y", (h - y) / d);
    s.setFloatUniform("H", nua);
    s.setFloatUniform("T", gio);
    s.setFloatUniform("G", sang);
    s.setFloatUniform("E", dang);
    s.setFloatUniform("W", w / d);
    s.setFloatUniform("A", 3.6f * dang);
    s.setFloatUniform("P0", le / d);
    s.setFloatUniform("B", dem / d);
    s.setIntUniform("M", kieu);
    s.setColorUniform("C0", m[0]);
    s.setColorUniform("C1", m[1]);
    s.setColorUniform("C2", m[2]);
    p.setShader(s);
    c.drawRect(0, 0, w, h, p);
  }
}
