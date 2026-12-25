package dev.n3on.tua;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.media3.common.C;
import androidx.media3.common.ColorInfo;
import androidx.media3.common.Format;
import androidx.media3.common.TrackSelectionOverride;
import androidx.media3.common.Tracks;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;

/**
 * Nội dung mọi mục cài đặt. Các mục hay dùng nằm ngay ngoài, phần ít đổi nằm gọn trong "Khác".
 * Hình thức các nhóm dòng theo kiểu khối đang chọn trong mục Giao diện.
 */
final class Bang {
  static final int PHAT = 0, CU_CHI = 1, NUT = 2, GIAO_DIEN = 3, KHAC = 4;
  static final int DANH_SACH = 5, LUONG = 6, KIEU_PD = 7, DOAN = 8, NHANH = 9, THANH_TREN = 10, CHUNG = 11, HO_SO = 12, THONG_TIN = 13, JELLY = 14, MAU = 15, TIM_PD = 16, GIAI_MA = 17, THANH = 18;
  static final String[] TEN = {
      "Phát", "Cử chỉ", "Bố cục", "Giao diện", "Khác",
      "Danh sách phát", "Tiếng và phụ đề", "Kiểu chữ & song ngữ", "Lặp A-B & dấu trang",
      "Nút nhanh", "Giờ và pin", "Mở video, ảnh chụp", "Hồ sơ bố cục",
      "Thông tin video", "Jellyfin", "Màu chủ đạo", "Tìm phụ đề", "Giải mã & đồng bộ", "Thanh tiến trình"};

  private final Activity c;
  /** Màn hình đang phát, null khi mở từ trang cài đặt riêng. */
  private final PhatActivity a;
  private final Dat dat;
  private final Jelly jelly;
  private BoCuc bcRieng;
  private LinearLayout l, hop;
  private ScrollView cuon;
  private int muc;
  private ViewGroup cha;
  /** Mục đã mở trước đó, để nút quay lại về đúng chỗ. */
  private int truoc = -1;
  private Runnable nhipTin;

  Bang(Activity c, PhatActivity a) {
    this.c = c;
    this.a = a;
    dat = a != null ? a.dat : new Dat(c);
    jelly = a != null ? a.jelly : new Jelly(c);
  }

  private float d() { return c.getResources().getDisplayMetrics().density; }
  private int dp(float v) { return Math.round(v * d()); }

  private BoCuc bc() {
    if (a != null) return a.bc;
    if (bcRieng == null) bcRieng = BoCuc.doc(dat.p.getString("bocuc", null));
    return bcRieng;
  }
  private void datBc(BoCuc b) { if (a != null) a.bc = b; else bcRieng = b; }
  private void luuBc() { if (a != null) a.luuBoCuc(); else dat.p.edit().putString("bocuc", bcRieng.viet()).apply(); }
  private void thuThe() { if (a != null) a.thuThe(); }
  private void vePhuDe() { if (a != null) a.phuDe.invalidate(); }

  /** Danh sách phát vừa đổi: vẽ lại nếu đang mở. */
  void dsDoi() { if (a != null && a.bang.getVisibility() == View.VISIBLE && (muc == DANH_SACH || muc == DOAN || muc == THONG_TIN)) hien(muc); }

  // ---------- Khung ----------

  private boolean laTablet(int w, int h) { return Math.min(w, h) / d() >= 600; }

  private int rong(int w, boolean tab) { return Math.min(dp(tab ? 440 : 396), Math.round(w * (tab ? .44f : .52f))); }

  /** Chỗ của bảng: kiểu YouTube dính mép màn hình, kiểu khối thì nổi, cách mép một chút. */
  private FrameLayout.LayoutParams cho(int w, int h) {
    boolean ngang = w > h, tab = laTablet(w, h);
    FrameLayout.LayoutParams p = ngang ? new FrameLayout.LayoutParams(rong(w, tab), -1, Gravity.RIGHT)
        : new FrameLayout.LayoutParams(tab ? Math.min(w - dp(32), dp(540)) : -1, (int) (h * (tab ? .56f : .6f)), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
    if (Khoi.coKhung()) { int m = dp(10); p.setMargins(m, m, m, m); }
    return p;
  }

  private int nenCu = -1; // kiểu khối và hướng của nền đang dùng

  /** Nền của bảng theo kiểu khối đang chọn. */
  void nenBang() { nenCu = -1; if (a.bang.getVisibility() == View.VISIBLE && a.bang.getChildCount() > 0) a.goc.requestLayout(); }

  private void nenBang(View k, boolean ngang) {
    int nay = Khoi.kieu * 2 + (ngang ? 1 : 0);
    if (nay == nenCu) return;
    nenCu = nay;
    float r = 26 * d();
    if (Khoi.coKhung()) { k.setBackground(new Khoi.Nen(k, 24 * d(), true)); return; }
    GradientDrawable g = Ve.nen(Ve.MAT, 0);
    g.setCornerRadii(ngang ? new float[] {r, r, 0, 0, 0, 0, r, r} : new float[] {r, r, r, r, 0, 0, 0, 0});
    k.setBackground(g);
  }

  /** Phần màn hình bị bảng che, để phụ đề né ra: {bên phải, bên dưới}. Xoay máy thì bảng đổi chỗ theo. */
  int[] che(int w, int h) {
    if (a.bang.getVisibility() != View.VISIBLE || a.bang.getChildCount() == 0) return new int[2];
    View k = a.bang.getChildAt(0);
    FrameLayout.LayoutParams p = cho(w, h);
    k.setLayoutParams(p);
    nenBang(k, w > h);
    return w > h ? new int[] {p.width + p.rightMargin, 0} : new int[] {0, p.height + p.bottomMargin};
  }

  /** Mở bảng cạnh hình khi đang xem. */
  void mo(int m) {
    boolean moi = a.bang.getVisibility() != View.VISIBLE || a.bang.getChildCount() == 0;
    if (moi) {
      a.bang.removeAllViews();
      LinearLayout khung = new LinearLayout(c);
      khung.setOrientation(LinearLayout.VERTICAL);
      khung.setClickable(true);
      khung.setClipToOutline(true);
      int w = a.lop.getWidth(), h = a.lop.getHeight();
      boolean ngang = w > h;
      nenCu = -1;
      nenBang(khung, ngang);
      a.bang.addView(khung, cho(w, h));
      a.bang.setVisibility(View.VISIBLE);
      a.goc.requestLayout();
      cha = khung;
      truoc = -1;
      khung.setAlpha(0);
      if (ngang) khung.setTranslationX(dp(48)); else khung.setTranslationY(dp(48));
      khung.animate().alpha(1).translationX(0).translationY(0).setDuration(220).setInterpolator(new PathInterpolator(.2f, 0, 0, 1));
    }
    dung(m);
  }

  /** Trang cài đặt riêng: dùng cả màn hình. */
  void moTrang(ViewGroup cha, int m) { this.cha = cha; dung(m); }

  int muc() { return muc; }

  /** Lùi một bậc. Trả về false nếu đã ở ngoài cùng. */
  boolean lui() {
    if (truoc < 0) return false;
    int t = truoc;
    truoc = t <= KHAC ? -1 : KHAC;
    if (muc == TIM_PD) truoc = -1;
    dung(t);
    return true;
  }

  private void vao(int m) { truoc = muc; dung(m); }

  private void dung(int m) {
    float density = d();
    cha.removeAllViews();
    boolean goc = m <= KHAC;
    if (goc) truoc = -1;
    LinearLayout dau = new LinearLayout(c);
    dau.setGravity(Gravity.CENTER_VERTICAL);
    if (!goc || a == null) {
      dau.setPadding(dp(8), dp(10), dp(16), dp(2));
      if (!goc && truoc < 0 && a != null) dau.setPadding(dp(20), dp(10), dp(10), dp(2));
      else dau.addView(Ve.nut(c, R.drawable.i_back, 24, "Quay lại", x -> { if (!lui()) c.finish(); }), new LinearLayout.LayoutParams(dp(48), dp(48)));
      TextView t = Ve.chu(c, goc ? "Cài đặt" : TEN[m], goc ? 24 : 18.5f, Ve.CHU, 2);
      t.setPadding(dp(4), 0, 0, 0);
      dau.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
      cha.addView(dau);
    }
    if (goc) {
      LinearLayout h = new LinearLayout(c);
      h.setBackground(Ve.nen(Khoi.kieu == Khoi.KINH && a != null ? 0x1FFFFFFF : a != null ? Ve.NEN : Ve.MAT, 16 * density));
      h.setPadding(dp(4), dp(4), dp(4), dp(4));
      for (int k = 0; k <= KHAC; k++) {
        boolean chon = k == m;
        TextView t = Ve.chu(c, TEN[k], 13, chon ? Ve.CHU : Ve.MO, chon ? 2 : 1);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine();
        t.setBackground(Ve.bam(!chon ? 0 : Khoi.coKhung() ? 0x33FFFFFF : Ve.MAT3, 12 * density));
        t.setSelected(chon);
        int kk = k;
        t.setOnClickListener(x -> { if (kk != muc) dung(kk); });
        h.addView(t, new LinearLayout.LayoutParams(k == GIAO_DIEN ? dp(6) : 0, dp(38), 1));
      }
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
      p.setMargins(dp(16), dp(a != null ? 14 : 8), dp(16), dp(4));
      cha.addView(h, p);
    }
    cuon = new ScrollView(c);
    cuon.setVerticalScrollBarEnabled(false);
    cuon.setVerticalFadingEdgeEnabled(true);
    cuon.setFadingEdgeLength(dp(18));
    l = new LinearLayout(c);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setPadding(dp(16), dp(2), dp(16), dp(28));
    l.setClipToPadding(false);
    cuon.addView(l);
    cha.addView(cuon, new LinearLayout.LayoutParams(-1, 0, 1));
    muc = -1;
    hien(m);
  }

  void dong() {
    ngungTin();
    a.phuDe.datMau(false);
    if (a.bang.getChildCount() == 0 || a.bang.getVisibility() != View.VISIBLE) return;
    View k = a.bang.getChildAt(0);
    k.animate().alpha(0).setDuration(130).withEndAction(() -> { a.bang.setVisibility(View.GONE); a.bang.removeAllViews(); a.goc.requestLayout(); });
  }

  private void ngungTin() { if (nhipTin != null) cuon.removeCallbacks(nhipTin); nhipTin = null; }

  private void hien(int m) {
    boolean cu = muc == m;
    int y = cuon.getScrollY();
    muc = m;
    hop = null;
    ngungTin();
    l.removeAllViews();
    if (a != null) a.phuDe.datMau(m == KIEU_PD);
    switch (m) {
      case PHAT: phat(); break;
      case CU_CHI: cuChi(); break;
      case NUT: nutTua(); break;
      case GIAO_DIEN: giaoDien(); break;
      case THANH: thanhTienTrinh(); break;
      case KHAC: khac(); break;
      case DANH_SACH: danhSach(); break;
      case LUONG: luong(); break;
      case KIEU_PD: kieuPhuDe(); break;
      case DOAN: doan(); break;
      case NHANH: nutNhanh(); break;
      case THANH_TREN: thanhTren(); break;
      case CHUNG: chung(); break;
      case HO_SO: hoSo(); break;
      case THONG_TIN: thongTin(); break;
      case JELLY: jellyfin(); break;
      case MAU: mauChuDao(); break;
      case TIM_PD: timPhuDe(); break;
      case GIAI_MA: giaiMaTrang(); break;
    }
    dongKhoi();
    if (m == DANH_SACH && !cu) return; // tự cuộn tới video đang phát
    cuon.post(() -> cuon.scrollTo(0, cu ? y : 0));
  }

  // ---------- Nhóm dòng ----------

  private void moKhoi(String tieuDe) {
    if (tieuDe != null) {
      TextView t = Ve.chu(c, tieuDe, 13, Ve.MO, 2);
      t.setPadding(dp(4), dp(20), dp(4), dp(8));
      l.addView(t);
    }
    hop = new LinearLayout(c);
    hop.setOrientation(LinearLayout.VERTICAL);
    hop.setBackground(Khoi.hop(hop, a != null));
    int them = Khoi.kieu == Khoi.TRANH ? dp(4) : 0; // chỗ cho bóng cứng
    hop.setPadding(dp(14), dp(4), dp(14) + them, dp(4) + them);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.topMargin = tieuDe == null ? dp(14) : 0;
    l.addView(hop, p);
  }

  private void dongKhoi() { hop = null; }

  private void themVao(View v, ViewGroup.LayoutParams p) {
    if (hop != null) {
      if (hop.getChildCount() > 0) {
        View ke = new View(c);
        ke.setBackgroundColor(Ve.CHIA);
        LinearLayout.LayoutParams pk = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        pk.setMargins(0, dp(2), 0, dp(2));
        hop.addView(ke, pk);
      }
      if (p == null) hop.addView(v); else hop.addView(v, p);
    } else {
      if (p == null) l.addView(v); else l.addView(v, p);
    }
  }

  // ---------- Các kiểu dòng ----------

  private TextView vien(String s) {
    TextView t = Ve.chu(c, s, 13f, Ve.CHU, 1);
    t.setGravity(Gravity.CENTER);
    t.setPadding(dp(13), 0, dp(13), 0);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(36));
    p.rightMargin = dp(8);
    t.setLayoutParams(p);
    return t;
  }

  private void toMau(TextView[] ds, int dang) {
    float density = d();
    boolean net = Khoi.kieu == Khoi.VIEN || Khoi.kieu == Khoi.TRANH;
    for (int k = 0; k < ds.length; k++) {
      boolean chon = k == dang;
      float bo = (Khoi.kieu == Khoi.TRON ? 12 : Khoi.kieu == Khoi.VIEN ? 9 : 18) * density;
      int nen = chon ? Ve.NHAN : Khoi.kieu == Khoi.VIEN ? 0 : Khoi.coKhung() ? 0x24FFFFFF : a != null ? Ve.MAT3 : Ve.MAT2;
      ds[k].setBackground(net ? Ve.bamKhoi(nen, Khoi.kieu == Khoi.TRANH ? 0xFFFFFFFF : chon ? 0 : 0x40FFFFFF, bo, (Khoi.kieu == Khoi.TRANH ? 1.5f : 1) * density) : Ve.bam(nen, bo));
      ds[k].setTextColor(chon ? Ve.MUC : Ve.CHU);
      ds[k].setSelected(chon);
    }
  }

  private void giai(String s) {
    TextView t = Ve.chu(c, s, 12.5f, Ve.MO, 0);
    t.setLineSpacing(0, 1.25f);
    t.setPadding(hop != null ? dp(2) : dp(6), dp(hop != null ? 8 : 10), dp(2), dp(hop != null ? 8 : 2));
    themVao(t, null);
  }

  /** Một dòng dẫn sang mục khác. */
  private void dan(int icon, int m, String phu) {
    float density = d();
    LinearLayout h = new LinearLayout(c);
    h.setGravity(Gravity.CENTER_VERTICAL);
    h.setPadding(dp(6), dp(4), dp(4), dp(4));
    h.setBackground(Ve.bam(0, 12 * density));

    h.addView(Ve.hinh(c, icon, Ve.NHAN), new LinearLayout.LayoutParams(dp(22), dp(22)));

    TextView t = Ve.chu(c, TEN[m], 14.5f, Ve.CHU, 1);
    t.setPadding(dp(14), 0, dp(8), 0);
    h.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    if (phu != null) {
      TextView pv = Ve.chu(c, phu, 12.5f, Ve.MO, 0);
      pv.setPadding(0, 0, dp(4), 0);
      h.addView(pv);
    }
    h.addView(Ve.hinh(c, R.drawable.i_phai, Ve.MO), new LinearLayout.LayoutParams(dp(18), dp(18)));
    h.setOnClickListener(x -> vao(m));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(50));
    p.setMargins(hop != null ? -dp(4) : 0, 0, hop != null ? -dp(4) : 0, 0);
    themVao(h, p);
  }

  private interface Chon { void lay(int k); }

  private TextView[] hang(String ten, String giai, String[] nhan, int dang, Chon chon) {
    LinearLayout o = new LinearLayout(c);
    o.setOrientation(LinearLayout.VERTICAL);
    o.setPadding(0, dp(10), 0, dp(10));
    if (ten != null) o.addView(Ve.chu(c, ten, 14.5f, Ve.CHU, 1));
    if (giai != null) {
      TextView g = Ve.chu(c, giai, 12f, Ve.MO, 0);
      g.setPadding(0, dp(3), 0, 0);
      o.addView(g);
    }
    if (nhan.length > 0) {
      HorizontalScrollView hs = new HorizontalScrollView(c);
      hs.setHorizontalScrollBarEnabled(false);
      hs.setClipToPadding(false);
      int pad = hop != null ? dp(14) : dp(4);
      hs.setPadding(pad, 0, pad, 0);
      LinearLayout h = new LinearLayout(c);
      h.setPadding(0, dp(ten != null || giai != null ? 10 : 2), 0, 0);
      TextView[] v = new TextView[nhan.length];
      for (int k = 0; k < nhan.length; k++) {
        v[k] = vien(nhan[k]);
        int kk = k;
        v[k].setOnClickListener(x -> { toMau(v, kk); chon.lay(kk); });
        h.addView(v[k]);
      }
      toMau(v, dang);
      hs.addView(h);
      LinearLayout.LayoutParams ph = new LinearLayout.LayoutParams(-1, -2);
      if (hop != null) ph.setMargins(-dp(14), 0, -dp(14), 0);
      o.addView(hs, ph);
      if (dang > 1) hs.post(() -> hs.scrollTo(v[dang].getLeft() - dp(48), 0));
      themVao(o, null);
      return v;
    }
    themVao(o, null);
    return new TextView[0];
  }

  private interface Bat { void doi(boolean b); }

  private void congTac(String ten, String giai, boolean dang, Bat b) {
    LinearLayout h = new LinearLayout(c);
    h.setGravity(Gravity.CENTER_VERTICAL);
    h.setPadding(0, dp(10), 0, dp(10));
    LinearLayout t = new LinearLayout(c);
    t.setOrientation(LinearLayout.VERTICAL);
    t.setPadding(0, 0, dp(14), 0);
    t.addView(Ve.chu(c, ten, 14.5f, Ve.CHU, 1));
    if (giai != null) {
      TextView g = Ve.chu(c, giai, 12f, Ve.MO, 0);
      g.setPadding(0, dp(3), 0, 0);
      t.addView(g);
    }
    h.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    CompoundButton s = Ve.congTac(c, dang);
    s.setContentDescription(ten);
    s.setOnCheckedChangeListener((x, co) -> b.doi(co));
    h.addView(s);
    h.setOnClickListener(x -> s.toggle());
    themVao(h, null);
  }

  private void truot(String ten, String giai, String dv, float[] moc, float v, float md, Truot.Nghe n) {
    themVao(new Truot(c, ten, giai, dv, moc, v, md, n), null);
  }

  private void nut(String s, boolean chinh, Runnable r) {
    TextView t = Ve.nutChu(c, s, chinh, r);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(44));
    p.setMargins(0, dp(hop != null ? 8 : 12), 0, dp(hop != null ? 8 : 0));
    themVao(t, p);
  }

  private void mauSac(String ten, String k, int md) {
    LinearLayout wrap = new LinearLayout(c);
    wrap.setOrientation(LinearLayout.VERTICAL);
    wrap.setPadding(0, dp(10), 0, dp(12));
    TextView t = Truot.chu(c, ten, 14.5f, Ve.CHU, true);
    t.setPadding(0, 0, 0, dp(10));
    wrap.addView(t);
    LinearLayout h = new LinearLayout(c);
    String[] tenMau = {"Trắng", "Vàng", "Xanh dương", "Xanh lá", "Hồng", "Đen"};
    View[] v = new View[PhuDeView.MAU.length];
    Runnable ve = () -> {
      for (int i = 0; i < v.length; i++) {
        GradientDrawable g = PhatActivity.nen(PhuDeView.MAU[i], dp(17));
        boolean dang = dat.so(k, md) == i;
        g.setStroke(dp(dang ? 3 : 1), dang ? Ve.NHAN : 0x40FFFFFF);
        v[i].setBackground(g);
      }
    };
    for (int i = 0; i < v.length; i++) {
      v[i] = new View(c);
      v[i].setContentDescription(tenMau[i]);
      int ii = i;
      v[i].setOnClickListener(x -> { dat.datSo(k, ii); ve.run(); vePhuDe(); });
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(34), dp(34));
      p.rightMargin = dp(10);
      h.addView(v[i], p);
    }
    ve.run();
    wrap.addView(h);
    themVao(wrap, null);
  }

  // ---------- Phát (những thứ hay chỉnh nhất) ----------

  private void phat() {
    if (a != null) {
      moKhoi("Tốc độ & khung hình");
      float[] td = Dat.moc(Dat.TOC_MIN, .05f, 2, .1f, 4, .25f, Dat.TOC_MAX);
      truot("Tốc độ phát", null, "×", td, a.tocDo, 1, a::datTocDo);
      hang("Tỷ lệ hình", null, PhatActivity.TEN_HINH, a.kieuHinh, a::datHinh);
      hang("Xoay hình", "Chỉ xoay lúc xem, nhớ riêng cho video này", new String[] {"0°", "90°", "180°", "270°"}, a.xoayHinh() / 90, k -> a.datXoayHinh(k * 90));
    }
    moKhoi("Chế độ phát");
    hang("Lặp lại", null, new String[] {"Không", "Video này", "Cả danh sách"}, dat.lap(), k -> {
      if (a != null) a.datLap(k); else dat.datSo("lapKieu", k);
    });
    congTac("Phát tiếng ở nền", "Chạy tiếp khi rời app hay tắt màn hình", dat.nen(), b -> {
      dat.datBat("nen", b);
      if (a != null) a.mauNhanh();
    });
    if (a != null) {
      truot("Hẹn giờ dừng", "0 là tắt", "phút", Dat.moc(0, 5, 60, 15, 240), a.conPhut(), 0, x -> a.henTat(Math.round(x)));
      moKhoi("Công cụ");
      danCongCu();
    }
  }

  // Các dòng dẫn nằm cuối mỗi mục, tab Khác nhắc lại đủ để khỏi phải nhớ chỗ.

  private void danCongCu() {
    int nDau = a.dsDau().length;
    dan(R.drawable.i_doan, DOAN, a.abB > a.abA && a.abA >= 0 ? "Đang lặp" : nDau > 0 ? nDau + " dấu" : null);
    dan(R.drawable.i_cc, LUONG, dat.pdSong() ? "Song ngữ" : null);
  }

  private void danBoCuc() {
    dan(R.drawable.i_cham, NHANH, "" + dat.nhanh().size());
    dan(R.drawable.i_pin, THANH_TREN, null);
    dan(R.drawable.i_bocuc, HO_SO, dat.p.getString("hosoDang", null));
  }

  private void danMau() {
    dan(R.drawable.i_mau, MAU, tenMau());
    if (Vet.duoc()) dan(R.drawable.i_tune, THANH, Vet.TEN[Math.max(0, Math.min(Vet.TEN.length - 1, dat.so("thanhKieu", 0)))]);
  }

  private void doan() {
    moKhoi("Lặp đoạn A-B");
    boolean co = a.abA >= 0, du = a.abB > a.abA && co;
    hang(null, du ? "Đang lặp " + PhatActivity.gioChu(a.abA) + " đến " + PhatActivity.gioChu(a.abB)
        : co ? "Bắt đầu từ " + PhatActivity.gioChu(a.abA) + ". Tới cuối đoạn thì bấm Điểm B" : "Đánh dấu điểm đầu và điểm cuối",
        new String[] {"Điểm A", "Điểm B", "Bỏ lặp"}, -1, k -> {
          long v = a.may.getCurrentPosition();
          if (k == 0) a.datAB(v, -1); else if (k == 1 && a.abA >= 0 && v > a.abA + 200) a.datAB(a.abA, v); else if (k == 2) a.datAB(-1, -1);
          hien(DOAN);
        });
    moKhoi("Dấu trang");
    long[] dau = a.dsDau();
    String[] ten = new String[dau.length];
    for (int k = 0; k < dau.length; k++) ten[k] = PhatActivity.gioChu(dau[k]);
    TextView[] v = hang(null, dau.length == 0 ? "Bấm nút dấu trang trên màn hình để đánh dấu chỗ đang xem"
        : "Chạm để tới, giữ để xoá", ten, -1, k -> a.toiDau(dau[k]));
    for (int k = 0; k < dau.length; k++) {
      long bo = dau[k];
      v[k].setOnLongClickListener(x -> {
        java.util.TreeSet<Long> t = new java.util.TreeSet<>();
        for (long m : dau) if (m != bo) t.add(m);
        a.luuDau(t);
        hien(DOAN);
        return true;
      });
    }
  }

  // ---------- Khác: danh mục các tuỳ chọn ít dùng ----------

  private void khac() {
    moKhoi("Phụ đề & phát lại");
    dan(R.drawable.i_cochu, KIEU_PD, dat.pdSong() ? "Song ngữ" : null);
    dan(R.drawable.i_phat, CHUNG, null);
    dan(R.drawable.i_tune, GIAI_MA, new String[] {"HW+", "HW", "SW"}[dat.giaiMa()]);

    if (a != null) { moKhoi("Video đang xem"); danCongCu(); }
    moKhoi("Nút & bố cục");
    danBoCuc();
    moKhoi("Màu và thanh");
    danMau();

    moKhoi("Kết nối & thông tin");
    dan(R.drawable.i_may, JELLY, jelly.daNoi() ? "Đã nối" : "Chưa nối");
    if (a != null) dan(R.drawable.i_tin, THONG_TIN, null);
  }

  private void giaiMaTrang() {
    moKhoi("Bộ giải mã");
    giaiMa(GIAI_MA);
    moKhoi("Màn hình");
    hang("Tần số quét", "Theo video: xem yên thì màn hình chạy theo số khung của phim cho đỡ pin, chạm vào là lên mức cao", new String[] {"Theo video", "Cao nhất", "Máy tự chọn"}, dat.tanSo(),
        k -> { dat.datSo("tanSo", k); if (a != null) a.datTanSo(); });
    moKhoi("Đồng bộ hình & tiếng");
    congTac("Phát tiếp liền mạch", "Kéo xong hay thả tay là hình chạy ngay, tiếng vào khớp theo. Tắt thì hình dừng đúng chỗ ngón tay và đợi loa rồi mới chạy", dat.muot(),
        b -> { if (a != null) a.datMuot(b); else dat.datBat("muot", b); });
  }

  // ---------- Giao diện ----------

  private void doiKhoi() {
    if (a != null) a.doiKhoi(); else Khoi.doc(dat);
    int y = cuon.getScrollY();
    dung(GIAO_DIEN);
    cuon.post(() -> cuon.scrollTo(0, y));
  }

  private void giaoDien() {
    moKhoi("Kiểu nút và khung");
    LinearLayout luoi = new LinearLayout(c), h = null;
    luoi.setOrientation(LinearLayout.VERTICAL);
    luoi.setPadding(0, dp(10), 0, dp(6));
    for (int k = 0; k < Khoi.TEN.length; k++) {
      if (k % 3 == 0) { h = new LinearLayout(c); luoi.addView(h); }
      boolean chon = k == Khoi.kieu;
      LinearLayout o = new LinearLayout(c);
      o.setOrientation(LinearLayout.VERTICAL);
      o.addView(new XemKhoi(c, k, chon), new LinearLayout.LayoutParams(-1, dp(64)));
      TextView t = Ve.chu(c, Khoi.TEN[k], 12.5f, chon ? Ve.CHU : Ve.MO, chon ? 2 : 1);
      t.setGravity(Gravity.CENTER);
      t.setPadding(0, dp(6), 0, dp(10));
      o.addView(t);
      o.setContentDescription(Khoi.TEN[k]);
      o.setSelected(chon);
      int kk = k;
      o.setOnClickListener(x -> { if (kk == Khoi.kieu) return; dat.datSo("khoi", kk); doiKhoi(); });
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
      if (k % 3 > 0) p.leftMargin = dp(8);
      h.addView(o, p);
    }
    themVao(luoi, null);
    giai(Khoi.MO_TA[Khoi.kieu]);
    if (Khoi.kieu == Khoi.KINH) {
      moKhoi("Kính");
      Runnable doi = () -> { Khoi.doc(dat); veLaiHet(l); Khoi.veLai(); };
      truot("Độ trong", null, "%", Dat.moc(0, 5, 100), dat.le("khoiTrong", 60), 60, v -> { dat.datLe("khoiTrong", v); doi.run(); });
      congTac("Mép kính bẻ cong hình", null, dat.bat("khoiCong", true), b -> { dat.datBat("khoiCong", b); doi.run(); });
      if (android.os.Build.VERSION.SDK_INT < 33) giai("Máy này dưới Android 13 nên kính chỉ trong mờ, không làm nhoè được hình phía sau.");
    }
    moKhoi("Màu và thanh");
    danMau();
  }

  /** Một thanh tiến trình xem thử, chạy sẵn ở 62%. */
  private ThanhTua thanhMau(int kieu, boolean chay) {
    ThanhTua t = new ThanhTua(c, dat);
    t.doc(kieu);
    t.dat(620, 800, 1000);
    t.chay(chay);
    return t;
  }

  private void thanhTienTrinh() {
    moKhoi("Kiểu thanh");
    hop.setClipChildren(false);
    int dang = dat.so("thanhKieu", 0);
    for (int k = 0; k < Vet.TEN.length; k++) {
      boolean chon = k == dang;
      LinearLayout h = new LinearLayout(c);
      h.setGravity(Gravity.CENTER_VERTICAL);
      h.setClipChildren(false);
      h.addView(Ve.chu(c, Vet.TEN[k], 14.5f, chon ? Ve.NHAN : Ve.CHU, chon ? 2 : 1), new LinearLayout.LayoutParams(dp(112), -2));
      h.addView(thanhMau(k, chon), new LinearLayout.LayoutParams(0, dp(30), 1));
      h.setSelected(chon);
      h.setContentDescription(Vet.TEN[k]);
      int kk = k;
      h.setOnClickListener(x -> { dat.datSo("thanhKieu", kk); apThanh(); });
      themVao(h, new LinearLayout.LayoutParams(-1, dp(50)));
    }
    if (dang == Vet.MANH) { giai("Mảnh là thanh kiểu YouTube, theo màu chủ đạo."); return; }
    moKhoi("Tuỳ chỉnh");
    hang("Dải màu", null, Vet.TEN_DAI, dat.so("thanhMau", 0), k -> { dat.datSo("thanhMau", k); apThanh(); });
    truot("Độ dày", null, "", Dat.moc(2, 1, 12), dat.le("thanhDay", 4), 4, v -> { dat.datLe("thanhDay", v); veThanh(l); });
    if (Vet.dong(dang)) {
      truot("Độ sáng", null, "%", Dat.moc(0, 10, 150), dat.le("thanhSang", 80), 80, v -> { dat.datLe("thanhSang", v); veThanh(l); });
      congTac("Chuyển động", "Chỉ khi phim đang chạy", dat.bat("thanhDong", true), b -> { dat.datBat("thanhDong", b); veThanh(l); });
    }
  }

  private void apThanh() { if (a != null) a.doiThanh(); cuon.post(() -> hien(THANH)); }

  private void veThanh(ViewGroup g) {
    if (g == l) { if (a != null) a.doiThanh(); }
    for (int k = 0; k < g.getChildCount(); k++) {
      View v = g.getChildAt(k);
      if (v instanceof ThanhTua) ((ThanhTua) v).docGiuKieu(); else if (v instanceof ViewGroup) veThanh((ViewGroup) v);
    }
  }

  // ---------- Màu chủ đạo ----------

  private String tenMau() {
    int k = dat.so("mau", 0);
    return k == Ve.THEO_MAY ? "Theo máy" : k == Ve.TU_CHON ? "Tự chọn" : Ve.TEN_MAU[k >= 0 && k < Ve.TEN_MAU.length ? k : 0];
  }

  /** Tính lại bộ màu và tô lại những gì đang hiện phía sau trang này. */
  private void apMau() {
    Ve.datMau(c, dat);
    if (a != null) a.doiMau();
    else c.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Ve.NEN));
  }

  private void mauChuDao() {
    moKhoi("Bảng màu");
    int dang = dat.so("mau", 0), n = Ve.MAU.length, cot = 4;
    LinearLayout h = null;
    View[] cham = new View[n + 2];
    LinearLayout grid = new LinearLayout(c);
    grid.setOrientation(LinearLayout.VERTICAL);
    grid.setPadding(0, dp(6), 0, dp(6));
    for (int k = 0; k < n + 2; k++) {
      if (k % cot == 0) {
        h = new LinearLayout(c);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        if (k > 0) p.topMargin = dp(4);
        grid.addView(h, p);
      }
      int ma = k < n ? k : k == n ? Ve.THEO_MAY : Ve.TU_CHON;
      int mau = k < n ? Ve.MAU[k] : k == n ? Ve.mauTheoMay(c) : Ve.mauTuChon(dat);
      String ten = k < n ? Ve.TEN_MAU[k] : k == n ? "Theo máy" : "Tự chọn";
      LinearLayout o = new LinearLayout(c);
      o.setOrientation(LinearLayout.VERTICAL);
      o.setGravity(Gravity.CENTER_HORIZONTAL);
      o.setPadding(0, dp(8), 0, dp(8));
      o.setBackground(Ve.bam(0, 14 * d()));
      cham[k] = new ChamMau(c, mau, ma == dang, ma == Ve.TU_CHON);
      o.addView(cham[k], new LinearLayout.LayoutParams(dp(44), dp(44)));
      TextView t = Ve.chu(c, ten, 12f, ma == dang ? Ve.CHU : Ve.MO, ma == dang ? 2 : 0);
      t.setGravity(Gravity.CENTER);
      t.setPadding(0, dp(6), 0, 0);
      o.addView(t);
      o.setContentDescription(ten);
      o.setSelected(ma == dang);
      o.setOnClickListener(x -> { dat.datSo("mau", ma); apMau(); dung(MAU); });
      h.addView(o, new LinearLayout.LayoutParams(0, -2, 1));
    }
    themVao(grid, null);
    if (dang == Ve.TU_CHON) {
      moKhoi("Tuỳ chỉnh màu");
      Runnable doi = () -> { apMau(); ((ChamMau) cham[n + 1]).mau = Ve.NHAN; veLaiHet(l); };
      truot("Sắc màu", null, "°", Dat.moc(0, 3, 360), dat.le("mauSac", 200), 200, v -> { dat.datLe("mauSac", v); doi.run(); });
      ((Truot) hop.getChildAt(hop.getChildCount() - 1)).cauVong();
      truot("Độ đậm", null, "%", Dat.moc(0, 5, 100), dat.le("mauDam", 45), 45, v -> { dat.datLe("mauDam", v); doi.run(); });
    } else giai(dang == Ve.THEO_MAY ? "Lấy màu Android tạo từ hình nền của bạn." : "Nền và các nút ngả nhẹ theo màu này.");
  }

  private static void veLaiHet(ViewGroup g) {
    for (int k = 0; k < g.getChildCount(); k++) { View v = g.getChildAt(k); v.invalidate(); if (v instanceof Truot) ((Truot) v).toLai(); if (v instanceof ViewGroup) veLaiHet((ViewGroup) v); }
  }

  /** Một chấm màu; đang chọn thì có vòng ngoài và dấu tích. */
  private static final class ChamMau extends View {
    private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private final boolean chon, vong;
    int mau;
    ChamMau(Context c, int mau, boolean chon, boolean vong) { super(c); this.mau = mau; this.chon = chon; this.vong = vong; }
    @Override protected void onDraw(android.graphics.Canvas v) {
      float m = getResources().getDisplayMetrics().density, x = getWidth() / 2f, r = x - 2 * m;
      p.setStyle(android.graphics.Paint.Style.STROKE);
      if (chon || vong) {
        p.setStrokeWidth(2.5f * m);
        if (vong) p.setShader(new android.graphics.SweepGradient(x, x, new int[] {0xFFFF8080, 0xFFFFE480, 0xFF8CE99A, 0xFF80E0FF, 0xFF9A9AFF, 0xFFFF8CE0, 0xFFFF8080}, null));
        else p.setColor(mau);
        v.drawCircle(x, x, r, p);
        p.setShader(null);
      }
      p.setStyle(android.graphics.Paint.Style.FILL);
      p.setColor(mau);
      v.drawCircle(x, x, r - 5 * m, p);
      if (!chon) return;
      p.setStyle(android.graphics.Paint.Style.STROKE);
      p.setStrokeWidth(3 * m);
      p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
      p.setColor(android.graphics.Color.luminance(mau) > .22f ? 0xFF10181D : 0xFFFFFFFF);
      v.drawLines(new float[] {x - 7 * m, x + .5f * m, x - 2 * m, x + 5.5f * m, x - 2 * m, x + 5.5f * m, x + 7.5f * m, x - 5 * m}, p);
    }
  }

  private void thanhTren() {
    moKhoi("Hiển thị trên thanh trên");
    congTac("Giờ hiện tại", null, dat.bat("hienGio", true), b -> { dat.datBat("hienGio", b); if (a != null) a.datTin(); });
    congTac("Phần trăm pin", null, dat.bat("hienPin", true), b -> { dat.datBat("hienPin", b); if (a != null) a.datTin(); });
    giai("Hiện cùng các nút điều khiển, ở góc trên bên phải.");
  }

  private void giaiMa(int m) {
    hang("Kiểu giải mã", null, new String[] {"HW+", "HW", "SW"}, dat.giaiMa(), k -> {
      if (a != null) a.doiGiaiMa(k); else dat.datSo("giaima", k);
      hien(m);
    });
    giai(new String[] {
        "HW+: chip điện thoại chạy hết tốc độ. Tua và tăng tốc nhanh nhất.",
        "HW: chip điện thoại chạy vừa đủ. Mát máy và đỡ tốn pin hơn.",
        "SW: bằng phần mềm. Chỉ dùng khi hình lỗi, chậm và nóng máy hơn."}[dat.giaiMa()]);
  }

  // ---------- Danh sách phát ----------

  private void danhSach() {
    moKhoi("Chế độ danh sách");
    String[] lap = {"Không lặp", "Lặp video", "Lặp danh sách"};
    hang(null, null, lap, dat.lap(), a::datLap);
    congTac("Phát trộn", null, a.hd.tron, a::datTron);
    if (a.ds.size() < 2) {
      Muc m = a.dang();
      boolean tuJelly = m != null && m.id != null;
      boolean trongMay = !tuJelly && m != null && CungThuMuc.trongMay(m.uri);
      if (trongMay) congTac("Thêm video cùng thư mục", null, dat.bat("cungThuMuc", true), b -> {
        dat.datBat("cungThuMuc", b);
        if (b && a.coQuyenVideo()) a.timCungThuMuc();
        cuon.post(() -> hien(DANH_SACH));
      });
      boolean thieu = trongMay && dat.bat("cungThuMuc", true) && !a.coQuyenVideo();
      boolean muc = trongMay && !thieu && a.biMuc && dat.bat("cungThuMuc", true);
      giai(muc ? "Thư mục này không có trong thư viện video của Android, thường vì bị ẩn. Cho Lướt truy cập mọi tệp thì sẽ thấy đủ."
          : thieu ? "Lướt cần quyền xem video trong máy để tìm các video cùng thư mục."
          : !tuJelly ? "Chỉ có một video. Mở nhiều video hoặc cả thư mục ở trang chính của Lướt để có danh sách."
          : jelly.daNoi() ? "Jellyfin chỉ gửi một video. Trong Jellyfin, bấm Phát cả loạt hoặc chọn nhiều video rồi phát."
          : "Nối Lướt với Jellyfin một lần để nhận cả danh sách phát.");
      if (thieu) nut("Cho phép", true, a::xinQuyenVideo);
      if (muc) nut("Cho phép truy cập mọi tệp", true, a::xinMoiTep);

      if (tuJelly && !jelly.daNoi()) nut("Kết nối Jellyfin", true, () -> vao(JELLY));
      return;
    }
    List<Integer> cach = new ArrayList<>();
    List<String> nhan = new ArrayList<>();
    for (int k = 0; k < XepDs.NHAN.length; k++) if (XepDs.duoc(a.ds, k) && (k != XepDs.BAN_DAU || a.dang().id != null || a.xep == k)) {
      cach.add(k);
      nhan.add(XepDs.NHAN[k] + (k == a.xep && k != XepDs.BAN_DAU ? a.xepNguoc ? "  ↓" : "  ↑" : ""));
    }
    TextView[] nutXep = hang("Sắp xếp", "Bấm lần nữa để đảo chiều, kéo dấu = để tự đổi chỗ", nhan.toArray(new String[0]), cach.indexOf(a.xep), k -> {
      int kieu = cach.get(k);
      a.xepDs(kieu, kieu != XepDs.BAN_DAU && (kieu == a.xep ? !a.xepNguoc : XepDs.nguocLucDau(kieu)));
      cuon.post(() -> hien(DANH_SACH));
    });
    moKhoi(a.ds.size() + " video");
    LinearLayout hopDs = hop;
    hopDs.setPadding(dp(8), dp(6), dp(8), dp(6));
    View[] dang = new View[1];
    for (int k = 0; k < a.ds.size(); k++) {
      Muc m = a.ds.get(k);
      boolean nay = k == a.hd.dang;
      LinearLayout h = new LinearLayout(c);
      h.setGravity(Gravity.CENTER_VERTICAL);
      h.setMinimumHeight(dp(48));
      h.setPadding(dp(10), 0, 0, 0);
      if (nay) { h.setBackground(Ve.khoi(Ve.mo(Ve.NHAN, 0x22), Ve.mo(Ve.NHAN, 0x38), dp(12), d())); dang[0] = h; }
      h.addView(Truot.chu(c, "" + (k + 1), 13, nay ? Ve.NHAN : Ve.MO, nay), new LinearLayout.LayoutParams(dp(30), -2));
      TextView t = Truot.chu(c, m.ten, 14, nay ? Ve.NHAN : Ve.CHU, nay);
      t.setMaxLines(2);
      t.setEllipsize(android.text.TextUtils.TruncateAt.END);
      h.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
      if (m.daiMs > 0) {
        TextView g = Truot.chu(c, PhatActivity.gioChu(m.daiMs), 12.5f, Ve.MO, false);
        g.setPadding(dp(10), 0, 0, 0);
        h.addView(g);
      }
      View nam = Ve.hinh(c, R.drawable.i_nam, Ve.MO);
      nam.setPadding(dp(14), dp(12), dp(6), dp(12));
      nam.setContentDescription("Kéo để đổi chỗ");
      nam.setOnTouchListener(new KeoDong(hopDs, h, cuon, (tu, toi) -> {
        a.doiCho(tu, toi);
        toMau(nutXep, -1);
        for (int i = 0; i < nutXep.length; i++) nutXep[i].setText(XepDs.NHAN[cach.get(i)]);
        for (int i = 0; i < hopDs.getChildCount(); i++) ((TextView) ((LinearLayout) hopDs.getChildAt(i)).getChildAt(0)).setText("" + (i + 1));
      }));
      h.addView(nam, new LinearLayout.LayoutParams(dp(40), dp(46)));
      h.setOnClickListener(x -> { int kk = hopDs.indexOfChild(h); if (kk != a.hd.dang) a.sangMuc(kk, false); });
      hopDs.addView(h);
    }
    dongKhoi();
    if (dang[0] != null) cuon.post(() -> cuon.scrollTo(0, Math.max(0, hopDs.getTop() + dang[0].getTop() - dp(90))));
  }

  // ---------- Phát lại (cài đặt chung) ----------

  private void chung() {
    moKhoi("Mặc định khi mở");
    hang("Tỷ lệ hình", null, PhatActivity.TEN_HINH, dat.so("tyLe", 0), k -> { dat.datSo("tyLe", k); if (a != null) a.datHinh(k); });
    congTac("Xem tiếp chỗ đang dở", "Tắt thì video trong danh sách luôn chạy từ đầu", dat.bat("xemTiep", true), b -> dat.datBat("xemTiep", b));
    congTac("Tự phát video kế tiếp", null, dat.bat("tuKe", true), b -> dat.datBat("tuKe", b));
    congTac("Phát trộn", null, dat.bat("tron", false), b -> { if (a != null) a.datTron(b); else dat.datBat("tron", b); });
    moKhoi("Thông báo & ảnh chụp");
    congTac("Tên video trên thông báo", "Tắt thì màn hình khoá chỉ ghi “Đang phát trong Lướt”", dat.bat("tenThongBao", false), b -> dat.datBat("tenThongBao", b));
    hang("Nơi lưu ảnh chụp", "Tự chọn: video từ Jellyfin giữ riêng trong Lướt, video trong máy vào thư viện ảnh",
        new String[] {"Tự chọn", "Thư viện ảnh", "Riêng trong Lướt"}, dat.so("noiAnh", 0), k -> dat.datSo("noiAnh", k));
    if (a == null) nut("Xem ảnh riêng trong Lướt", false, () -> c.startActivity(new Intent(c, AnhActivity.class)));
  }

  // ---------- Nút nhanh ----------

  private void nutNhanh() {
    moKhoi("Hàng nút dưới thanh tua");
    giai("Bật sau thì nằm sau.");
    List<String> dang = dat.nhanh();
    for (String[] n : Dat.NHANH) {
      int cho = dang.indexOf(n[0]);
      congTac(n[1], cho >= 0 ? "Vị trí " + (cho + 1) : null, cho >= 0, b -> {
        List<String> moi = dat.nhanh();
        moi.remove(n[0]);
        if (b) moi.add(n[0]);
        dat.p.edit().putString("nhanh", String.join(",", moi)).apply();
        if (a != null) a.dungNhanh();
        cuon.post(() -> hien(NHANH));
      });
    }
    nut("Về bộ nút mặc định", false, () -> { dat.p.edit().remove("nhanh").apply(); if (a != null) a.dungNhanh(); hien(NHANH); });
  }

  // ---------- Jellyfin ----------

  private void jellyfin() {
    moKhoi("Tài khoản Jellyfin");
    if (jelly.daNoi()) {
      dong("Tài khoản", jelly.ten());
      dong("Máy chủ", jelly.goc().replaceFirst("^https?://", ""));
      giai("Khi phát nhiều video trong Jellyfin, Lướt nhận cả danh sách, tự chuyển video và lưu chỗ đang xem lên máy chủ.");
      nut("Ngắt kết nối", false, () -> new android.app.AlertDialog.Builder(c, android.R.style.Theme_DeviceDefault_Dialog_Alert)
          .setTitle("Ngắt kết nối Jellyfin?").setMessage("Lướt vẫn phát được từng video, chỉ không nhận danh sách phát nữa.")
          .setPositiveButton("Ngắt", (x, w) -> { jelly.ngat(); cuon.postDelayed(() -> hien(JELLY), 1200); })
          .setNegativeButton("Huỷ", null).show());
      return;
    }
    giai("Nối một lần để Jellyfin gửi cả danh sách phát sang Lướt. Lướt không hỏi mật khẩu: bạn duyệt một mã trong Jellyfin, và gỡ được bất cứ lúc nào.");
    if (Jelly.maDang != null) {
      TextView t = Truot.chu(c, Jelly.maDang, 38, Ve.NHAN, true);
      t.setLetterSpacing(.12f);
      t.setGravity(Gravity.CENTER);
      t.setPadding(0, dp(14), 0, dp(6));
      themVao(t, null);
      giai("Trong Jellyfin, bấm hình tài khoản ở góc trên, chọn Kết nối nhanh (Quick Connect) rồi nhập mã này. Rời Lướt trong lúc đó cũng được.");
      nut("Sao chép mã", true, () -> c.getSystemService(android.content.ClipboardManager.class)
          .setPrimaryClip(android.content.ClipData.newPlainText("Mã", Jelly.maDang)));
      Intent mo = c.getPackageManager().getLaunchIntentForPackage("org.jellyfin.mobile");
      if (mo != null && a == null) nut("Mở Jellyfin", false, () -> c.startActivity(mo));
      nut("Huỷ", false, () -> { jelly.huyNoi(); hien(JELLY); });
      return;
    }
    if (Jelly.loiDang != null) giai(Jelly.loiDang);
    String san = a != null && a.dang() != null && a.dang().id != null ? Jelly.gocTu(a.dang().uri) : jelly.goc();
    nut("Lấy mã kết nối", true, () -> {
      if (san != null) noi(san);
      else jelly.timMay(tim -> { if (!c.isFinishing()) hoiMay(tim); });
    });
    if (san != null) nut("Đổi địa chỉ máy chủ", false, () -> hoiMay(san));
  }

  private void hoiMay(String san) {
    Truot.hoi(c, "Địa chỉ Jellyfin", san != null ? "Kiểm tra lại rồi bấm Xong" : "Ví dụ: 192.168.1.10:8096", san == null ? "" : san, false,
        s -> { if (!s.trim().isEmpty()) noi(s); });
  }

  private void noi(String diaChi) { jelly.noi(diaChi, ma -> lamMoiJelly(), loi -> lamMoiJelly()); }
  private void lamMoiJelly() { if (!c.isDestroyed() && muc == JELLY && l.isAttachedToWindow()) hien(JELLY); }

  // ---------- Cử chỉ ----------

  private String giaiTuDong(long dai, boolean tu, boolean rieng) {
    if (!tu) return "Mức chung là một số giây cố định";
    if (!rieng) return "Từ 300 giây, phim dài thì kéo được xa hơn";
    if (a == null || Dat.nhomDai(dai / 1000) < 0) return "Theo mức bạn hay chỉnh ở các video dài tương tự, chưa có thì theo gợi ý";
    String nhom = Dat.TEN_NHOM[Dat.nhomDai(dai / 1000)];
    int n = dat.keoNhom(dai, a.dang() == null ? null : a.dang().khoa()).length;
    return n > 0 ? "Video " + nhom + ": mức chung " + Truot.viet(a.keoChung()) + " giây, lấy từ " + n + " video khác bạn đã chỉnh"
        : "Video " + nhom + ": bạn chưa chỉnh video nào khác, đang theo gợi ý";
  }

  private void cuChi() {
    long dai = a == null ? 0 : Math.max(0, a.may.getDuration());
    boolean tu = dat.keoTuDong(), rieng = dat.keoRieng();
    moKhoi("Kéo ngang để tua");
    truot("Kéo ngang hết màn hình", null, "giây", Dat.moc(Dat.KEO_MIN, 1, 10, 5, 60, 10, 300, 30, 1200, 60, 3600, 300, Dat.KEO_MAX),
        a == null ? dat.keoChung(dai, null) : a.keoGiay(), a != null && rieng ? a.keoChung() : tu ? Dat.keoGoiY(dai) : 300,
        v -> { if (a == null) dat.datKeo(v, dai); else a.datKeo(v); });
    congTac("Nhớ riêng từng video", !rieng ? "Đang chỉnh mức chung cho mọi video" : a == null ? "Chỉnh lúc đang xem thì chỉ đổi cho video đó"
        : "Thanh trên chỉ đổi cho video này, bấm ↺ để về mức chung", rieng, b -> { dat.datBat("keoRieng", b); hien(CU_CHI); });
    congTac("Tự theo độ dài video", giaiTuDong(dai, tu, rieng),
        tu, b -> { dat.datBat("keoTuDong", b); hien(CU_CHI); });

    moKhoi("Chạm đôi & nút tua");
    truot("Bước tua", null, "giây", Dat.moc(1, 1, 30, 5, 60, 15, 300, 30, 600), dat.chamDoi(), 3,
        v -> { dat.datSo("cham", Math.max(1, Math.round(v))); if (a != null) a.datBoCuc(); });

    moKhoi("Giữ để tăng tốc");
    truot("Tốc độ khi giữ", null, "×", Dat.moc(Dat.TOC_MIN, .25f, Dat.TOC_MAX), dat.giuTocDo(), 4, v -> dat.datLe("giu", v));
    congTac("Trượt ngang khi đang giữ", "Trượt tay sang hai bên để đổi tốc độ, tắt thì luôn giữ một mức", dat.giuTruot(), b -> dat.datBat("giuTruot", b));
    congTac("Có tiếng khi giữ", null, dat.giuTieng(), b -> dat.datBat("giuTieng", b));

    moKhoi("Vuốt dọc");
    congTac("Độ sáng (trái) & âm lượng (phải)", null, dat.vuotDoc(), b -> dat.datBat("doc", b));

    moKhoi("Nút xoay giao diện");
    congTac("Hiện nút xoay giao diện", "Chỉ xoay các nút, hình đứng yên. Vuốt trái, phải: 90°. Vuốt lên: lật ngược. Chạm: về mặc định. Giữ: tự xoay theo tay cầm. Mỗi video nhớ riêng", dat.nutXoayGd(),
        b -> { dat.datBat("nutXoayGd", b); if (a != null) a.datNutXoayGd(); });
  }

  // ---------- Bố cục (nút tua, thẻ báo, thanh công cụ) ----------

  private void nutTua() {
    BoCuc b = bc();
    moKhoi("Nút phát & nút tua");
    hang("Nút phát và chuyển video", null, new String[] {"Giữa màn", "Dưới thanh tua"}, dat.bat("nutDuoi", false) ? 1 : 0, k -> {
      dat.datBat("nutDuoi", k == 1);
      if (a != null) { a.datNutPhat(); a.datBoCuc(); }
    });
    hang("Vị trí nút tua", null, new String[] {"Cạnh nút phát", "Dọc trái", "Dọc phải", "Hàng dưới", "Tự đặt", "Ẩn"},
        new int[] {5, 3, 0, 1, 2, 4}[b.nut], k -> {
          b.nut = new int[] {2, 3, 4, 1, 5, 0}[k];
          if (b.nut < BoCuc.NUT_TRAI) b.luon = false;
          dat.p.edit().remove("nutTruocGhim").apply();
          luuBc();
          if (b.nut == BoCuc.NUT_TU_DAT && a != null) a.moSua(); else hien(NUT);
        });
    boolean noi = b.nut >= BoCuc.NUT_TRAI;
    congTac("Ghim trên màn hình", noi ? "Nút tua ở lại khi các nút khác đã ẩn" : "Đưa nút tua ra lề và giữ luôn trên màn hình", noi && b.luon, x -> {
      if (a != null) a.datGhim(x);
      else { if (x && !noi) b.nut = BoCuc.NUT_TRAI; b.luon = x; luuBc(); }
      cuon.post(() -> hien(NUT));
    });
    if (b.nut != BoCuc.NUT_AN) truot("Cỡ nút", null, "", Dat.moc(32, 2, 96), b.coNut, 46, v -> { b.coNut = v; luuBc(); });
    if (noi) truot("Độ đậm nền nút", null, "%", Dat.moc(0, 5, 100), b.moNut, 55, v -> { b.moNut = v; luuBc(); });
    if (a != null) nut("Kéo thả để đặt vị trí", false, a::moSua);
    else giai("Muốn kéo thả vị trí: mở một video, vào Cài đặt, Bố cục.");

    moKhoi("Thẻ báo");
    hang("Vị trí", "Số hiện ra khi tua hoặc tăng tốc", new String[] {"Giữa trên", "Lề trái", "Lề phải", "Tự đặt"}, b.the, k -> {
      b.the = k;
      luuBc();
      if (k == BoCuc.THE_TU_DAT && a != null) a.moSua(); else thuThe();
    });
    hang("Kiểu", null, new String[] {"Đầy đủ", "Tối giản"}, b.gon ? 1 : 0, k -> { b.gon = k == 1; luuBc(); thuThe(); });
    truot("Cỡ chữ", null, "", Dat.moc(9, 1, 40), b.coThe, 15, v -> { b.coThe = v; luuBc(); thuThe(); });

    moKhoi("Thanh công cụ & hồ sơ");
    danBoCuc();
  }

  private void hoSo() {
    moKhoi("Lưu trữ bố cục");
    giai("Lưu nhiều bộ vị trí nút tua để đổi nhanh.");
    congTac("Ghi nhớ bố cục", "Tắt thì thay đổi chỉ dùng cho lần xem này", dat.bat("nhoBoCuc", true), x -> {
      dat.datBat("nhoBoCuc", x);
      if (x) luuBc();
    });
    JSONArray ds = BoCuc.dsHoSo(dat);
    String dang = dat.p.getString("hosoDang", null);
    if (ds.length() > 0) {
      String[] ten = new String[ds.length()];
      int d = -1;
      for (int i = 0; i < ten.length; i++) { ten[i] = ds.optJSONObject(i).optString("ten"); if (ten[i].equals(dang)) d = i; }
      hang("Chọn hồ sơ", null, ten, d, k -> {
        datBc(BoCuc.doc(ds.optJSONObject(k).optString("bc")));
        dat.p.edit().putString("hosoDang", ten[k]).apply();
        luuBc();
        thuThe();
        hien(HO_SO);
      });
      if (d >= 0) {
        nut("Cập nhật “" + dang + "” theo bố cục hiện tại", false, () -> {
          BoCuc.luuHoSo(dat, dang, bc());
          android.widget.Toast.makeText(c, "Đã cập nhật", android.widget.Toast.LENGTH_SHORT).show();
        });
        nut("Xoá “" + dang + "”", false, () -> new android.app.AlertDialog.Builder(c, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Xoá hồ sơ “" + dang + "”?").setMessage("Bố cục đang dùng vẫn giữ nguyên.")
            .setPositiveButton("Xoá", (x, w) -> { BoCuc.xoaHoSo(dat, dang); hien(HO_SO); })
            .setNegativeButton("Huỷ", null).show());
      }
    }
    nut("Lưu thành hồ sơ mới", false, () -> Truot.hoi(c, "Tên hồ sơ", "Ví dụ: Một tay, Nằm xem", "", false, s -> {
      if (s.trim().isEmpty()) return;
      BoCuc.luuHoSo(dat, s.trim(), bc());
      hien(HO_SO);
    }));
  }

  // ---------- Tiếng, phụ đề & song ngữ ----------

  private void luong() {
    moKhoi("Âm thanh");
    chonLuong(null, C.TRACK_TYPE_AUDIO, false);

    moKhoi("Phụ đề chính");
    chonLuong(null, C.TRACK_TYPE_TEXT, true);
    haiNut("Tìm trên mạng", () -> vao(TIM_PD), "Mở tệp", () -> {
      try { c.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), CHON_PD); }
      catch (android.content.ActivityNotFoundException e) { android.widget.Toast.makeText(c, "Máy này không có trình chọn tệp", android.widget.Toast.LENGTH_LONG).show(); }
    });
    int k = a.themDangBat();
    if (k >= 0 && a.dang().themTep.get(k) != null) nut("Gỡ phụ đề đang bật khỏi Lướt", false, () -> { a.goPhuDe(k); cuon.postDelayed(this::pdDoi, 700); });

    moKhoi("Phụ đề song ngữ");
    congTac("Hiện song ngữ", "Hiển thị đồng thời 2 phụ đề", dat.pdSong(), b -> {
      a.datSongNgu(b);
      cuon.post(() -> hien(LUONG));
    });
    if (dat.pdSong()) {
      chonLuongPhu();
      hang("Vị trí song ngữ", null, Dat.TEN_SONG, dat.pdSongBoCuc(), idx -> {
        dat.datSo("pdSongBoCuc", idx);
        vePhuDe();
        cuon.post(() -> hien(LUONG));
      });
      if (dat.pdSongBoCuc() == Dat.SONG_TU_CHON) nut("Kéo thả đặt vị trí phụ đề", false, a::moSuaPhuDe);
      if (a.pd.khoPhu != null) {
        truot("Lệch phụ đề phụ", "Dương là hiện muộn hơn", "giây",
            Dat.moc(-60, 5, -10, .5f, -3, .1f, 3, .5f, 10, 5, 60), a.pd.lechPhuUs / 1e6f, 0, v -> a.pd.lechPhuUs = (long) (v * 1e6));
      }
    }

    moKhoi("Đồng bộ & kiểu chữ");
    truot("Lệch phụ đề chính", "Dương là hiện muộn hơn, chỉ cho video này", "giây",
        Dat.moc(-60, 5, -10, .5f, -3, .1f, 3, .5f, 10, 5, 60), a.pd.lechUs / 1e6f, 0, v -> a.pd.lechUs = (long) (v * 1e6));
    dan(R.drawable.i_cochu, KIEU_PD, null);
  }

  private void chonLuongPhu() {
    Muc m = a.dang();
    List<String> nhan = new ArrayList<>();
    List<String> ids = new ArrayList<>();
    List<Tracks.Group> groups = new ArrayList<>();
    List<Integer> idxList = new ArrayList<>();
    List<Integer> embList = new ArrayList<>();

    nhan.add("Tắt");
    ids.add(null);
    groups.add(null);
    idxList.add(0);
    embList.add(-1);

    int dang = 0, embDem = 0;
    for (Tracks.Group g : a.may.getCurrentTracks().getGroups()) {
      if (g.getType() != C.TRACK_TYPE_TEXT) continue;
      String gid = g.getMediaTrackGroup().id;
      boolean laRoi = m != null && !m.moiPhuDe().isEmpty() && !gid.startsWith("0:");
      int embOrd = laRoi ? -1 : embDem++;
      for (int k = 0; k < g.length; k++) {
        if (!g.isTrackSupported(k)) continue;
        Format f = g.getTrackFormat(k);
        String id = laRoi ? "roi:" + gid : "emb:" + f.id + ":" + embOrd;
        if (id.equals(a.pdPhuId)) dang = ids.size();
        String tl = f.language == null || f.language.equals("und") ? "" : Locale.forLanguageTag(f.language).getDisplayLanguage();
        String lb = f.label != null && !f.label.isBlank() ? f.label : !tl.isEmpty() ? tl : "Phụ đề " + nhan.size();
        nhan.add(lb);
        ids.add(id);
        groups.add(g);
        idxList.add(k);
        embList.add(embOrd);
      }
    }
    if (nhan.size() <= 1) {
      giai("Video này chưa có phụ đề thứ hai. Dùng Tìm trên mạng hoặc Mở tệp để thêm.");
      return;
    }
    hang("Chọn phụ đề phụ", a.pdPhuLoi, nhan.toArray(new String[0]), dang, k -> {
      if (k == 0) a.boPhuDePhu();
      else a.chonPhuDePhu(ids.get(k), groups.get(k), idxList.get(k), embList.get(k));
      cuon.post(() -> hien(LUONG));
    });
  }

  static final int CHON_PD = 32;

  private void haiNut(String s1, Runnable r1, String s2, Runnable r2) {
    LinearLayout h = new LinearLayout(c);
    for (int i = 0; i < 2; i++) {
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(42), 1);
      if (i == 1) p.leftMargin = dp(8);
      h.addView(Ve.nutChu(c, i == 0 ? s1 : s2, false, i == 0 ? r1 : r2), p);
    }
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(8), 0, dp(8));
    themVao(h, p);
  }

  /** Danh sách phụ đề vừa đổi: vẽ lại nếu đang mở. */
  void pdDoi() { if (a != null && a.bang.getVisibility() == View.VISIBLE && muc == LUONG) hien(LUONG); }

  // ---------- Tìm phụ đề trên mạng ----------

  private TimPhuDe.Y y;
  private Muc yCua;
  private List<TimPhuDe.Phim> phim = List.of();
  private List<TimPhuDe.Ban> ban;
  private int phimDang, luotTim;
  private boolean dangTim, xemAnh;
  private String loiTim, banDang;

  private void timPhuDe() {
    if (yCua != a.dang()) { // video khác thì bắt đầu lại
      yCua = a.dang();
      y = null;
      ban = null;
      phim = List.of();
      loiTim = banDang = null;
      Muc m = yCua;
      jelly.laPhimGi(m, kq -> {
        if (m != yCua) return;
        y = kq != null ? kq : TimPhuDe.doan(m.ten);
        if (kq == null && m.tenTep != null && !m.tenTep.equals(m.ten)) { // ứng dụng khác gửi tên phim riêng: tên tệp chỉ bù số tập và bản phim
          TimPhuDe.Y t = TimPhuDe.doan(m.tenTep);
          if (y.tap == 0) { y.mua = t.mua; y.tap = t.tap; }
          y.ban += " " + t.ban;
        }
        if (y.imdb != null) tim(true); else if (muc == TIM_PD) hien(TIM_PD);
      });
    }
    moKhoi("Tìm phụ đề");
    if (y == null) { giai("Đang xem đây là phim gì…"); return; }
    boolean bo = y.tap > 0;
    if (dangTim) { giai("Đang tìm…"); return; }
    if (ban == null) { // chưa tìm, hoặc muốn đổi phim
      oNhap("Tên phim", y.ten, false, s -> { y.ten = s.trim(); y.nam = 0; doiY(); });
      hang(null, null, new String[] {"Phim lẻ", "Phim bộ"}, bo ? 1 : 0, k -> { y.tap = k; y.mua = k; doiY(); });
      if (bo) {
        LinearLayout h = new LinearLayout(c);
        h.setPadding(0, dp(8), 0, dp(8));
        h.addView(dem("Phần", y.mua, 0, v -> y.mua = v), new LinearLayout.LayoutParams(0, -2, 1));
        h.addView(dem("Tập", y.tap, 1, v -> y.tap = v), new LinearLayout.LayoutParams(0, -2, 1));
        themVao(h, null);
      }
      nut("Tìm", true, () -> tim(y.imdb != null));
      if (loiTim != null) giai(loiTim);
      if (phim.size() > 1) {
        String[] ten = new String[phim.size()];
        for (int k = 0; k < ten.length; k++) ten[k] = tenPhim(phim.get(k));
        hang("Phim tên gần giống", null, ten, phimDang, k -> { phimDang = k; y.imdb = phim.get(k).imdb; tim(true); });
      }
      if (loiTim == null) giai("Dùng tên tiếng Anh thì dễ ra nhất. Lướt chỉ gửi tên phim và số tập, và chỉ khi bạn bấm Tìm.");
      return;
    }
    LinearLayout ten = new LinearLayout(c);
    ten.setGravity(Gravity.CENTER_VERTICAL);
    ten.setPadding(0, dp(6), 0, dp(2));
    TextView tt = Ve.chu(c, (phim.isEmpty() ? y.ten + (y.nam > 0 ? " (" + y.nam + ")" : "") : tenPhim(phim.get(phimDang))) + (bo ? " · Phần " + y.mua + " · Tập " + y.tap : ""), 14.5f, Ve.CHU, 1);
    ten.addView(tt, new LinearLayout.LayoutParams(0, -2, 1));
    TextView doi = Ve.chu(c, "Đổi phim", 13.5f, Ve.NHAN, 1);
    doi.setGravity(Gravity.CENTER);
    doi.setPadding(dp(12), 0, dp(12), 0);
    doi.setBackground(Ve.bam(0, 12 * d()));
    doi.setOnClickListener(x -> { ban = null; cuon.post(() -> hien(TIM_PD)); });
    ten.addView(doi, new LinearLayout.LayoutParams(-2, dp(40)));
    themVao(ten, null);
    int viet = 0;
    for (TimPhuDe.Ban b : ban) if (b.ngon.equals("vi")) viet++;
    int nViet = viet, nAnh = ban.size() - viet;
    hang(null, null, new String[] {"Tiếng Việt (" + nViet + ")", "Tiếng Anh (" + nAnh + ")"}, xemAnh ? 1 : 0, k -> { xemAnh = k == 1; cuon.post(() -> hien(TIM_PD)); });
    if ((xemAnh ? nAnh : nViet) == 0) { giai(xemAnh ? "Chưa có phụ đề tiếng Anh cho phim này." : nAnh > 0 ? "Chưa có phụ đề tiếng Việt cho phim này, nhưng có tiếng Anh." : "Chưa có phụ đề cho phim này. Kiểm tra lại tên phim, phần và tập."); return; }
    dongKhoi();
    int dem = 0;
    for (TimPhuDe.Ban b : ban) if (b.ngon.equals("en") == xemAnh && dem++ < 40) dongBan(b);
  }

  private static String tenPhim(TimPhuDe.Phim p) { return p.ten + (p.nam.isEmpty() ? "" : " (" + p.nam + ")"); }

  private void doiY() { y.imdb = null; ban = null; phim = List.of(); loiTim = null; cuon.post(() -> hien(TIM_PD)); }

  /** Ô nhập một dòng, chạm để sửa. */
  private void oNhap(String ten, String v, boolean so, Truot.Tra tra) {
    LinearLayout wrap = new LinearLayout(c);
    wrap.setOrientation(LinearLayout.VERTICAL);
    wrap.setPadding(0, dp(8), 0, dp(8));
    TextView n = Ve.chu(c, ten, 12f, Ve.MO, 0);
    n.setPadding(0, 0, 0, dp(6));
    wrap.addView(n);
    TextView t = Ve.chu(c, v, 15.5f, Ve.CHU, 1);
    t.setPadding(dp(12), dp(10), dp(12), dp(10));
    t.setBackground(Ve.bamKhoi(Ve.MAT2, Ve.VIEN, 12 * d(), d()));
    t.setOnClickListener(x -> Truot.hoi(c, ten, null, v, so, s -> { if (!s.isBlank()) tra.co(s); }));
    wrap.addView(t);
    themVao(wrap, null);
  }

  private interface So { void lay(int v); }

  /** Số với nút bớt và thêm; chạm vào số để gõ. */
  private View dem(String ten, int v, int min, So s) {
    LinearLayout h = new LinearLayout(c);
    h.setGravity(Gravity.CENTER_VERTICAL);
    h.addView(Ve.chu(c, ten, 14.5f, Ve.CHU, 1));
    Chon doi = k -> { if (k < min || k > 9999) return; s.lay(k); cuon.post(() -> hien(TIM_PD)); };
    for (int i = -1; i <= 1; i++) {
      TextView t = Ve.chu(c, i < 0 ? "−" : i > 0 ? "+" : "" + v, i == 0 ? 15.5f : 19, Ve.CHU, 1);
      t.setGravity(Gravity.CENTER);
      int ii = i;
      if (i != 0) t.setBackground(Ve.bamKhoi(Ve.MAT2, Ve.VIEN, dp(10), d()));
      t.setContentDescription(i < 0 ? "Bớt " + ten : i > 0 ? "Thêm " + ten : ten + " " + v);
      t.setOnClickListener(x -> {
        if (ii != 0) { doi.lay(v + ii); return; }
        Truot.hoi(c, ten, null, "" + v, true, g -> { try { doi.lay((int) Float.parseFloat(g)); } catch (NumberFormatException e) { android.widget.Toast.makeText(c, "Chưa phải là một con số", android.widget.Toast.LENGTH_SHORT).show(); } });
      });
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(38), dp(38));
      if (i < 0) p.leftMargin = dp(8);
      h.addView(t, p);
    }
    return h;
  }

  private void tim(boolean coMa) {
    dangTim = true;
    loiTim = null;
    if (muc == TIM_PD) hien(TIM_PD);
    TimPhuDe.Y hoi = y;
    Muc m = yCua;
    int luot = ++luotTim;
    float fps = a.khungGiay();
    new Thread(() -> {
      List<TimPhuDe.Phim> p = null;
      List<TimPhuDe.Ban> b = null;
      String loi = null;
      try {
        if (!coMa) {
          p = TimPhuDe.phim(hoi);
          if (p.isEmpty()) loi = "Không thấy phim nào tên “" + hoi.ten + "”. Thử tên tiếng Anh, hoặc đổi giữa phim lẻ và phim bộ.";
        }
        String ma = coMa ? hoi.imdb : p.isEmpty() ? null : p.get(0).imdb;
        boolean bo = hoi.tap > 0;
        if (!coMa && ma != null && !bo && p.get(0).bo) loi = "“" + p.get(0).ten + "” là phim bộ. Chọn Phim bộ rồi nhập phần và tập.";
        else if (ma != null) b = TimPhuDe.ban(ma, hoi.mua, hoi.tap, hoi.ban, fps);
        if (b != null) hoi.imdb = ma;
      } catch (java.io.IOException e) { android.util.Log.w("Tua", "tim phu de: " + e.getMessage()); loi = "Không gọi được máy chủ phụ đề. Kiểm tra mạng rồi thử lại."; }
      List<TimPhuDe.Phim> pp = p;
      List<TimPhuDe.Ban> bb = b;
      String l = loi;
      c.runOnUiThread(() -> {
        if (luot != luotTim || m != yCua) return;
        dangTim = false;
        loiTim = l;
        ban = bb;
        if (!coMa) { phimDang = 0; phim = new ArrayList<>(); if (pp != null) for (TimPhuDe.Phim x : pp) if (x.bo == hoi.tap > 0) phim.add(x); }
        if (bb != null) { xemAnh = !bb.isEmpty() && bb.get(0).ngon.equals("en"); }
        if (muc == TIM_PD) hien(TIM_PD);
      });
    }).start();
  }

  private void dongBan(TimPhuDe.Ban b) {
    float density = d();
    LinearLayout h = new LinearLayout(c);
    h.setOrientation(LinearLayout.VERTICAL);
    h.setPadding(dp(14), dp(12), dp(14), dp(12));
    boolean dang = b.url.equals(banDang);
    h.setBackground(dang ? Ve.bamKhoi(Ve.mo(Ve.NHAN, 0x1F), Ve.mo(Ve.NHAN, 0x66), 14 * density, density) : Ve.bam(Khoi.kieu == Khoi.KINH ? 0x1AFFFFFF : a != null ? Ve.mo(Ve.MAT2, 0x99) : Ve.MAT, 14 * density));
    TextView t = Ve.chu(c, b.ten.replace('.', ' ').replace('_', ' ').trim(), 14, dang ? Ve.NHAN : Ve.CHU, 1);
    t.setMaxLines(2);
    t.setEllipsize(android.text.TextUtils.TruncateAt.END);
    h.addView(t);
    String phu = dang ? "Đang dùng" : b.khop ? "Khớp bản phim của bạn" : b.lechFps ? "Khác tốc độ khung, có thể trôi dần" : null;
    TextView g = Ve.chu(c, phu == null ? "" : phu, 12.5f, dang || b.khop ? Ve.NHAN : Ve.MO, 0);
    g.setPadding(0, dp(3), 0, 0);
    g.setVisibility(phu == null ? View.GONE : View.VISIBLE);
    h.addView(g);
    h.setOnClickListener(x -> {
      g.setVisibility(View.VISIBLE);
      g.setText("Đang tải…");
      Muc m = yCua;
      new Thread(() -> {
        byte[] n = null;
        try { n = TimPhuDe.tai(b.url); } catch (java.io.IOException e) { android.util.Log.w("Tua", "tai phu de: " + e.getMessage()); }
        byte[] nn = n;
        c.runOnUiThread(() -> {
          if (m != a.dang()) return;
          if (nn == null) { g.setText("Chưa tải được, chạm để thử lại"); return; }
          a.ganPhuDe(nn, (b.ngon.equals("vi") ? "Việt · " : "Anh · ") + (b.ten.length() > 28 ? b.ten.substring(0, 28) + "…" : b.ten), b.ngon, loi -> {
            if (loi != null) { g.setText(loi); return; }
            banDang = b.url;
            if (muc == TIM_PD) hien(TIM_PD);
          });
        });
      }).start();
    });
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.topMargin = dp(8);
    l.addView(h, p);
  }

  static final int CHON_PHONG = 31;

  private void moPhong() {
    try {
      c.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
          .putExtra(Intent.EXTRA_MIME_TYPES, new String[] {"font/*", "application/x-font-ttf", "application/x-font-otf", "application/vnd.ms-opentype", "application/font-sfnt", "application/octet-stream"}), CHON_PHONG);
    } catch (android.content.ActivityNotFoundException e) { android.widget.Toast.makeText(c, "Máy này không có trình chọn tệp", android.widget.Toast.LENGTH_LONG).show(); }
  }

  /** Kết quả chọn tệp phông; null là người dùng bỏ qua. */
  void phongToi(android.net.Uri u) {
    if (u != null) {
      if (Ve.nhanPhong(c, u)) dat.datSo("pdPhong", 5);
      else android.widget.Toast.makeText(c, "Tệp này không phải phông chữ TTF hoặc OTF", android.widget.Toast.LENGTH_LONG).show();
    }
    vePhuDe();
    if (muc == KIEU_PD) hien(KIEU_PD);
  }

  private void phongChu() {
    boolean co = Ve.phongRieng(c) != null;
    List<String> ten = new ArrayList<>(List.of(Ve.TEN_PHONG));
    if (co) ten.add("Tệp của bạn");
    TextView[] v = hang("Phông chữ", null, ten.toArray(new String[0]), Math.min(dat.phongPd(), co ? 5 : 4), k -> { dat.datSo("pdPhong", k); vePhuDe(); });
    for (int k = 0; k < v.length; k++) v[k].setTypeface(Ve.phongPd(c, k, false));
    nut(co ? "Đổi tệp phông của bạn" : "Dùng tệp phông của bạn (TTF, OTF)", false, this::moPhong);
  }

  static final int CHON_BO = 33;

  static PhongRieng phongRieng(android.content.Context c) { return new PhongRieng(new java.io.File(c.getFilesDir(), "phongrieng")); }

  /** Phông riêng cho .ass: bộ Việt hoá, phông của nhóm dịch... */
  private void boPhong() {
    int n = phongRieng(c).so();
    Runnable them = () -> {
      try {
        c.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true), CHON_BO);
      } catch (android.content.ActivityNotFoundException e) { android.widget.Toast.makeText(c, "Máy này không có trình chọn tệp", android.widget.Toast.LENGTH_LONG).show(); }
    };
    if (n == 0) nut("Thêm phông cho .ass", false, them);
    else haiNut("Thêm phông", them, "Xoá " + n + " phông", () -> new android.app.AlertDialog.Builder(c).setMessage("Xoá " + n + " phông đã thêm khỏi Lướt?")
        .setNegativeButton("Giữ lại", null).setPositiveButton("Xoá", (x, y) -> { phongRieng(c).xoa(); xongPhong(null); }).show());
    giai(n == 0 ? "Cho phông Việt hoá như UTM, UVN, SVN. Chọn tệp ZIP, TTF hoặc OTF" : "Đang có " + n + " phông của bạn, được dùng trước Google Fonts");
  }

  private void xongPhong(String bao) {
    if (bao != null) android.widget.Toast.makeText(c, bao, android.widget.Toast.LENGTH_LONG).show();
    if (a != null) a.loiLai();
    if (muc == KIEU_PD) hien(KIEU_PD);
  }

  void boPhongToi(Intent i) {
    if (i == null) return;
    List<android.net.Uri> ds = new ArrayList<>();
    if (i.getClipData() != null) for (int k = 0; k < i.getClipData().getItemCount(); k++) ds.add(i.getClipData().getItemAt(k).getUri());
    else if (i.getData() != null) ds.add(i.getData());
    PhongRieng kho = phongRieng(c);
    android.widget.Toast.makeText(c, "Đang thêm phông…", android.widget.Toast.LENGTH_SHORT).show();
    new Thread(() -> {
      int n = 0;
      boolean loi = false;
      for (android.net.Uri u : ds) try (java.io.InputStream in = c.getContentResolver().openInputStream(u)) { if (in != null) n += kho.them(in); }
      catch (java.io.IOException | RuntimeException e) { loi = true; android.util.Log.w("Tua", "them phong: " + e); }
      String s = n > 0 ? "Đã nhận " + n + " phông" + (loi ? ", có tệp đọc lỗi" : "") : "Không thấy phông TTF hoặc OTF nào";
      c.runOnUiThread(() -> { if (!c.isDestroyed()) xongPhong(s); });
    }).start();
  }

  private void kieuPhuDe() {
    if (a == null) giai("Mở một video rồi vào Cài đặt, Khác, Kiểu chữ & song ngữ để vừa chỉnh vừa xem thử.");
    moKhoi("Phụ đề .ass");
    hang("Phụ đề có kiểu riêng (.ass)", "Nguyên bản: đúng phông, màu, vị trí mà người làm phụ đề đặt", new String[] {"Nguyên bản", "Kiểu của Lướt"}, dat.assGoc() ? 0 : 1,
        k -> { dat.datSo("assKieu", k); if (a != null) a.loiLai(); });
    congTac("Tự tải phông thiếu", "Cho phụ đề .ass, từ Google Fonts. Chỉ gửi tên phông", dat.taiPhong(), b -> { dat.datBat("taiPhong", b); if (a != null) a.loiLai(); });
    boPhong();

    moKhoi("Kiểu chữ chính");
    Runnable ve = this::vePhuDe;
    phongChu();
    truot("Cỡ chữ", null, "", Dat.moc(8, 1, 60), dat.le("pdCo", 20), 20, v -> { dat.datLe("pdCo", v); ve.run(); });
    truot("Độ cao", "Tính từ mép dưới màn hình", "%", Dat.moc(0, 1, 95), dat.le("pdCao", 6), 6, v -> { dat.datLe("pdCao", v); ve.run(); });
    mauSac("Màu chữ", "pdMau", 0);
    truot("Độ dày viền", null, "", Dat.moc(0, .25f, 8), dat.le("pdVien", 2), 2, v -> { dat.datLe("pdVien", v); ve.run(); });
    mauSac("Màu viền", "pdMauVien", 5);
    truot("Nền đen sau chữ", null, "%", Dat.moc(0, 5, 100), dat.le("pdNen", 0), 0, v -> { dat.datLe("pdNen", v); ve.run(); });
    congTac("Chữ đậm", null, dat.bat("pdDam", true), b -> { dat.datBat("pdDam", b); ve.run(); });
    congTac("Đổ bóng", null, dat.bat("pdBong", true), b -> { dat.datBat("pdBong", b); ve.run(); });

    moKhoi("Phụ đề song ngữ");
    congTac("Hiện song ngữ", null, dat.pdSong(), b -> {
      if (a != null) a.datSongNgu(b); else dat.datBat("pdSong", b);
      vePhuDe();
      cuon.post(() -> hien(KIEU_PD));
    });
    hang("Bố cục song ngữ", null, Dat.TEN_SONG, dat.pdSongBoCuc(), k -> {
      dat.datSo("pdSongBoCuc", k);
      vePhuDe();
      cuon.post(() -> hien(KIEU_PD));
    });
    truot("Cỡ chữ phụ đề phụ", "Theo tỷ lệ phụ đề chính", "%", Dat.moc(50, 5, 130), dat.pdCoPhu(), 85, v -> { dat.datLe("pdCoPhu", v); vePhuDe(); });
    mauSac("Màu chữ phụ đề phụ", "pdMauPhu", 1);
    if (dat.pdSongBoCuc() == Dat.SONG_TREN_DUOI || dat.pdSongBoCuc() == Dat.SONG_CHINH_TREN) {
      truot("Độ cao phụ đề trên", "Tính từ mép trên màn hình", "%", Dat.moc(0, 1, 50), dat.pdCaoTren(), 6, v -> { dat.datLe("pdCaoTren", v); vePhuDe(); });
    }
    if (dat.pdSongBoCuc() == Dat.SONG_TU_CHON && a != null) {
      nut("Kéo thả đặt vị trí phụ đề", false, a::moSuaPhuDe);
    }
  }

  private void chonLuong(String ten, int loai, boolean coTat) {
    List<String> nhan = new ArrayList<>();
    List<TrackSelectionOverride> ds = new ArrayList<>();
    int dang = coTat ? 0 : -1;
    if (coTat) { nhan.add("Tắt"); ds.add(null); }
    String fallback = loai == C.TRACK_TYPE_AUDIO ? "Tiếng" : "Phụ đề";
    for (Tracks.Group g : a.may.getCurrentTracks().getGroups()) {
      if (g.getType() != loai) continue;
      for (int k = 0; k < g.length; k++) {
        if (!g.isTrackSupported(k)) continue;
        Format f = g.getTrackFormat(k);
        if (g.isTrackSelected(k)) dang = ds.size();
        ds.add(new TrackSelectionOverride(g.getMediaTrackGroup(), k));
        // Nhiều tệp ghi ngôn ngữ là "und" (chưa rõ): đánh số thay vì để trống.
        String tl = f.language == null || f.language.equals("und") ? "" : Locale.forLanguageTag(f.language).getDisplayLanguage();
        nhan.add(f.label != null && !f.label.isBlank() ? f.label : !tl.isEmpty() ? tl : fallback + " " + (nhan.size() + (coTat ? 0 : 1)));
      }
    }
    if (nhan.size() <= (coTat ? 1 : 0)) {
      hang(ten, "Video này không có " + fallback.toLowerCase(Locale.ROOT), new String[0], -1, k -> {});
      return;
    }
    hang(ten, null, nhan.toArray(new String[0]), dang, k -> {
      TrackSelectionOverride o = ds.get(k);
      var b = a.may.getTrackSelectionParameters().buildUpon().setTrackTypeDisabled(loai, o == null);
      if (o != null) b.setOverrideForType(o);
      if (coTat && o != null) a.nhoPhuDe(o.mediaTrackGroup.id);
      a.may.setTrackSelectionParameters(b.build());
    });
  }

  // ---------- Thông tin ----------

  private TextView dong(String ten, String v) {
    LinearLayout h = new LinearLayout(c);
    h.setPadding(0, dp(8), 0, dp(8));
    h.addView(Truot.chu(c, ten, 13.5f, Ve.MO, false), new LinearLayout.LayoutParams(dp(116), -2));
    TextView t = Truot.chu(c, v, 13.5f, Ve.CHU, false);
    t.setTextIsSelectable(true);
    h.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    themVao(h, null);
    return t;
  }

  private static String mbps(double b) {
    return b <= 0 ? null : b >= 1e6 ? String.format(Locale.ROOT, "%.2f Mbps", b / 1e6) : Math.round(b / 1e3) + " kbps";
  }

  static String codec(Format f) {
    String m = String.valueOf(f.sampleMimeType);
    String t = m.endsWith("avc") ? "H.264" : m.endsWith("hevc") ? "HEVC (H.265)" : m.endsWith("av01") ? "AV1" : m.endsWith("vp9") ? "VP9"
        : m.endsWith("mp4a-latm") ? "AAC" : m.endsWith("eac3") ? "E-AC-3" : m.contains("eac3") ? "E-AC-3 Atmos" : m.endsWith("ac3") ? "AC-3" : m.endsWith("true-hd") ? "TrueHD" : m.contains("dts") ? "DTS"
        : m.substring(m.indexOf('/') + 1).toUpperCase(Locale.ROOT);
    return f.codecs == null ? t : t + " · " + f.codecs;
  }

  private void thongTin() {
    Muc mm = a.dang();
    Uri u = mm.uri;
    long dai = a.may.getDuration();
    moKhoi("Tệp");
    String ten = mm.id != null || !mm.ten.equals(u.getLastPathSegment()) ? mm.ten : null;
    TextView vTen = dong("Tên", mm.ten);
    boolean http = String.valueOf(u.getScheme()).startsWith("http");
    boolean jelly = http && String.valueOf(u.getPath()).toLowerCase(Locale.ROOT).contains("/videos/");
    // Không hiện phần sau dấu ? vì có thể chứa mã đăng nhập.
    TextView vCho = dong("Vị trí", mm.duongDan != null ? mm.duongDan : http ? (jelly ? "Máy chủ Jellyfin, " : "") + u.getHost() + (u.getPort() > 0 ? ":" + u.getPort() : "")
        + (jelly ? "" : u.getPath()) : String.valueOf(u.getPath()));
    TextView vCo = dong("Dung lượng", "Đang đọc…");
    dong("Thời lượng", dai == C.TIME_UNSET ? "Chưa rõ" : PhatActivity.gioChu(dai));
    TextView vBr = dong("Bitrate trung bình", "Đang đọc…"), vDang = dong("Định dạng", "Đang đọc…");

    TextView[] vFps = new TextView[2];
    float[] fpsGhi = new float[1];
    for (Tracks.Group g : a.may.getCurrentTracks().getGroups()) for (int k = 0; k < g.length; k++) {
      if (!g.isTrackSelected(k)) continue;
      Format f = g.getTrackFormat(k);
      if (g.getType() == C.TRACK_TYPE_VIDEO) {
        moKhoi("Hình");
        dong("Codec", codec(f));
        dong("Độ phân giải", f.width + " × " + f.height);
        vFps[0] = dong("Khung hình", "Đang đo…");
        vFps[1] = dong("Bitrate hiện tại", "Đang đo…");
        fpsGhi[0] = f.frameRate;
        if (mbps(f.bitrate) != null) dong("Bitrate trung bình", mbps(f.bitrate));
        ColorInfo c = f.colorInfo;
        if (c != null) {
          if (c.lumaBitdepth > 0) dong("Độ sâu màu", c.lumaBitdepth + " bit");
          dong("Dải sáng", c.colorTransfer == C.COLOR_TRANSFER_ST2084 ? "HDR (PQ)" : c.colorTransfer == C.COLOR_TRANSFER_HLG ? "HDR (HLG)" : "SDR");
        }
      } else if (g.getType() == C.TRACK_TYPE_AUDIO) {
        moKhoi("Tiếng");
        dong("Codec", codec(f));
        dong("Kênh", f.channelCount == 1 ? "1 (mono)" : f.channelCount == 2 ? "2 (stereo)" : f.channelCount == 6 ? "5.1" : f.channelCount == 8 ? "7.1" : "" + f.channelCount);
        dong("Tần số", f.sampleRate + " Hz");
        if (mbps(f.bitrate) != null) dong("Bitrate", mbps(f.bitrate));
        if (f.language != null && !f.language.equals("und")) dong("Ngôn ngữ", Locale.forLanguageTag(f.language).getDisplayLanguage());
      }
    }
    moKhoi("Chip của máy giải mã được");
    String[][] loai = {{"AC-3", "audio/ac3"}, {"E-AC-3", "audio/eac3"}, {"E-AC-3 Atmos", "audio/eac3-joc"}, {"DTS", "audio/vnd.dts"}, {"DTS-HD", "audio/vnd.dts.hd"}, {"TrueHD", "audio/true-hd"}};
    for (String[] x : loai) dong(x[0], mayCo(x[1]));
    moKhoi("Đang phát");
    dong("Giải mã hình", a.tenGiaiMa);
    dong("Giải mã tiếng", a.tenGiaiMaTieng.startsWith("ffmpeg") ? "FFmpeg có sẵn trong Lướt" : a.tenGiaiMaTieng);
    TextView vDem = dong("Đã tải sẵn", ""), vRot = dong("Khung bị bỏ", "");
    if (a.demKeo.co()) dong("Lần kéo cuối", a.demKeo.moiGiay() + " hình/giây, chậm nhất " + a.demKeo.chamNhat() + " ms");
    if (a.soTha != null) dong("Lần thả tay cuối", "hình đầu cách " + Math.abs(a.soTha[5]) + " ms phim, khựng nhất " + a.soTha[2] + " ms");
    if (a.soGiu != null) dong("Lần giữ cuối", a.soGiu[1] + " hình/giây, khựng nhất " + a.soGiu[2] + " ms");
    if (a.soThaGiu >= 0) dong("Thả tay sau khi giữ", "khựng nhất " + a.soThaGiu + " ms");
    if (a.sink != null) dong("Độ trễ của loa", a.sink.treLoaMs() + " ms");
    TextView vHz = dong("Màn hình", "");
    if (a.tanSo != null) dong("Mức quét có sẵn", a.tanSo.ds());
    nhipTin = new Runnable() {
      @Override public void run() {
        vDem.setText(String.format(Locale.ROOT, "%.1f giây", a.may.getTotalBufferedDuration() / 1000f));
        vRot.setText("" + a.rotKhung);
        vHz.setText(Math.round(c.getDisplay().getRefreshRate()) + " Hz");
        if (vFps[0] != null) {
          float[] do_ = a.nhat.doKhung();
          String ghi = fpsGhi[0] > 0 ? soFps(fpsGhi[0]) + " fps" : null;
          vFps[0].setText(do_ == null ? ghi != null ? ghi : "Đang đo…" : do_[1] > 0 ? (ghi != null && Math.abs(fpsGhi[0] - do_[0]) < do_[0] * .003f ? ghi : soFps(do_[0]) + " fps") : "Thay đổi, đang " + Math.round(do_[0]) + " fps");
          if (do_ != null && a.caoVideo() > do_[0] * 1.03f) vFps[0].append(", cao nhất " + soFps(a.caoVideo()));
          String b = mbps(a.nhat.bitrate());
          vFps[1].setText(b != null ? b : "Đang đo…");
        }
        cuon.postDelayed(this, 500);
      }
    };
    nhipTin.run();

    new Thread(() -> {
      String[] kq = docTep(c.getApplicationContext(), u, http);
      c.runOnUiThread(() -> {
        long co = kq[0] == null ? -1 : Long.parseLong(kq[0]);
        vCo.setText(co <= 0 ? "Không đọc được" : co >= 1e9 ? String.format(Locale.ROOT, "%.2f GB", co / 1e9) : String.format(Locale.ROOT, "%.1f MB", co / 1e6));
        String br = co > 0 && dai > 0 ? mbps(co * 8000.0 / dai) : null;
        vBr.setText(br != null ? br : "Không rõ");
        vDang.setText(kq[1] != null ? kq[1] : "Không rõ");
        if (kq[2] != null && ten == null) vTen.setText(kq[2]);
        if (kq[3] != null) vCho.setText(kq[3]);
      });
    }).start();
  }

  private static String soFps(float f) { return String.format(Locale.ROOT, "%.3f", f).replaceAll("\\.?0+$", ""); }

  private static String mayCo(String mime) {
    try {
      var d = androidx.media3.exoplayer.mediacodec.MediaCodecUtil.getDecoderInfos(mime, false, false);
      return d.isEmpty() ? "Không, Lướt dùng FFmpeg" : "Có · " + d.get(0).name;
    } catch (androidx.media3.exoplayer.mediacodec.MediaCodecUtil.DecoderQueryException e) { return "Không rõ"; }
  }

  /** Trả về {dung lượng, kiểu tệp, tên, đường dẫn}. */
  private static String[] docTep(Context c, Uri u, boolean http) {
    String[] r = new String[4];
    try {
      if (http) {
        HttpURLConnection h = (HttpURLConnection) new URL(u.toString()).openConnection();
        h.setRequestMethod("HEAD");
        h.setConnectTimeout(5000);
        h.setReadTimeout(5000);
        long n = h.getContentLengthLong();
        if (h.getResponseCode() < 400 && n > 0) r[0] = "" + n;
        r[1] = h.getContentType();
        h.disconnect();
      } else {
        r[1] = c.getContentResolver().getType(u);
        if ("file".equals(u.getScheme()) && u.getPath() != null) { long n = new java.io.File(u.getPath()).length(); if (n > 0) r[0] = "" + n; }
        try (Cursor q = c.getContentResolver().query(u, null, null, null, null)) {
          if (q != null && q.moveToFirst()) {
            int k = q.getColumnIndex(OpenableColumns.SIZE);
            if (k >= 0 && !q.isNull(k)) r[0] = "" + q.getLong(k);
            k = q.getColumnIndex(OpenableColumns.DISPLAY_NAME);
            if (k >= 0) r[2] = q.getString(k);
            k = q.getColumnIndex("_data");
            if (k >= 0) r[3] = q.getString(k);
          }
        }
        // Trình chọn tệp của Android cho dạng "primary:Movies/a.mp4".
        String id = String.valueOf(u.getLastPathSegment());
        if (r[3] == null && id.startsWith("primary:")) r[3] = "Bộ nhớ trong/" + id.substring(8);
      }
    } catch (Exception e) { android.util.Log.w("Tua", "doc tep: " + e.getClass().getSimpleName()); }
    return r;
  }
}
