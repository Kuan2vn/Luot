package dev.n3on.tua;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.text.Layout;
import android.text.SpannableString;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.View;
import androidx.media3.common.text.Cue;
import java.util.ArrayList;
import java.util.List;

/** Vẽ phụ đề (đơn hoặc song ngữ) theo kiểu và vị trí người dùng chọn. */
final class PhuDeView extends View {
  static final int[] MAU = {0xFFFFFFFF, 0xFFFFE45C, 0xFF7CE7FF, 0xFFA6F28F, 0xFFFFB3C7, 0xFF000000};
  private final TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
  private final Paint pNen = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Dat dat;
  private List<Cue> cues = List.of();
  private List<Cue> cuesPhu = List.of();
  private boolean mau, nhuong;
  private float nang, phai, nangTren;

  PhuDeView(Context c, Dat dat) {
    super(c);
    this.dat = dat;
    setLayerType(LAYER_TYPE_HARDWARE, null);
  }

  void dat(List<Cue> c) { cues = new ArrayList<>(c); invalidate(); }

  void datPhu(List<Cue> c) { cuesPhu = new ArrayList<>(c); invalidate(); }

  /** AssView đang vẽ thay thì thôi vẽ phần phụ đề chính. */
  void datNhuong(boolean b) { nhuong = b; invalidate(); }

  /** Đang mở mục phụ đề mà cảnh này không có lời thoại thì hiện câu mẫu để thấy thay đổi. */
  void datMau(boolean m) { mau = m; invalidate(); }

  /** Nhường chỗ cho thanh điều khiển và bảng cài đặt. */
  void datNang(float px, float phai) { datNang(px, phai, 0); }

  void datNang(float px, float phai, float tren) {
    if (px != nang || phai != this.phai || tren != nangTren) {
      nang = px;
      this.phai = phai;
      nangTren = tren;
      invalidate();
    }
  }

  private static CharSequence boMau(CharSequence s) {
    SpannableString r = new SpannableString(s);
    for (ForegroundColorSpan x : r.getSpans(0, r.length(), ForegroundColorSpan.class)) r.removeSpan(x);
    return r;
  }

  @Override protected void onDraw(Canvas c) {
    boolean song = dat.pdSong();
    if (nhuong && !song) return;
    int W = Math.max(1, getWidth() - (int) phai), H = Math.max(1, getHeight());
    float d = getResources().getDisplayMetrics().density;
    float swDp = Math.min(W, H) / d;
    float tabScale = 1f + Math.max(0f, Math.min(0.38f, (swDp - 440f) / 620f));
    int maxRong = Math.max(1, (int) Math.min(W * .86f, Math.max(H * 1.45f, W * .64f)));
    float xCenterLeft = (W - maxRong) / 2f;

    float day = H - Math.max(nang, H * dat.le("pdCao", 6) / 100f);
    float dinh = Math.max(nangTren, H * dat.pdCaoTren() / 100f);
    String mauChinh = mau && !nhuong ? (song ? "Đây là phụ đề chính\nđể bạn xem thử kiểu chữ" : "Đây là phụ đề mẫu\nđể bạn xem thử kiểu chữ") : null;
    String mauPhu = mau && song ? "This is the secondary subtitle" : null;

    if (!song) {
      if (!nhuong) veBlock(c, cues, mauChinh, false, xCenterLeft, maxRong, day, -1, H, d, tabScale);
      return;
    }

    int kieu = dat.pdSongBoCuc();
    switch (kieu) {
      case Dat.SONG_CHONG: {
        float nextDay = day;
        if (!nhuong) nextDay = veBlock(c, cues, mauChinh, false, xCenterLeft, maxRong, day, -1, H, d, tabScale);
        veBlock(c, cuesPhu, mauPhu, true, xCenterLeft, maxRong, nextDay - 2 * d, -1, H, d, tabScale);
        break;
      }
      case Dat.SONG_CHINH_TREN: {
        veBlock(c, cuesPhu, mauPhu, true, xCenterLeft, maxRong, day, -1, H, d, tabScale);
        if (!nhuong) veBlock(c, cues, mauChinh, false, xCenterLeft, maxRong, dinh, 1, H, d, tabScale);
        break;
      }
      case Dat.SONG_TRAI_PHAI: {
        int colW = Math.max(1, (int) (W * .44f));
        if (!nhuong) veBlock(c, cues, mauChinh, false, W * .03f, colW, day, -1, H, d, tabScale);
        veBlock(c, cuesPhu, mauPhu, true, W * .53f, colW, day, -1, H, d, tabScale);
        break;
      }
      case Dat.SONG_TU_CHON: {
        int rTu = Math.max(1, (int) (W * .84f));
        if (!nhuong) {
          float x1 = Math.max(0, Math.min(W - rTu, dat.pdTuX1() * W - rTu / 2f));
          veBlock(c, cues, mauChinh, false, x1, rTu, dat.pdTuY1() * H, 0, H, d, tabScale);
        }
        float x2 = Math.max(0, Math.min(W - rTu, dat.pdTuX2() * W - rTu / 2f));
        veBlock(c, cuesPhu, mauPhu, true, x2, rTu, dat.pdTuY2() * H, 0, H, d, tabScale);
        break;
      }
      case Dat.SONG_TREN_DUOI:
      default: {
        if (!nhuong) veBlock(c, cues, mauChinh, false, xCenterLeft, maxRong, day, -1, H, d, tabScale);
        veBlock(c, cuesPhu, mauPhu, true, xCenterLeft, maxRong, dinh, 1, H, d, tabScale);
        break;
      }
    }
  }

  /**
   * neo: -1 neo đáy (mọc lên), 1 neo đỉnh (mọc xuống), 0 căn giữa dọc.
   * Trả về cạnh tiếp theo (dùng cho bố cục chồng ở dưới).
   */
  private float veBlock(Canvas c, List<Cue> ds, String mauText, boolean laPhu, float xLeft, int rong, float anchorY, int neo, int H, float d, float tabScale) {
    List<CharSequence> texts = new ArrayList<>();
    List<Cue> bmps = new ArrayList<>();
    for (Cue q : ds) {
      if (q.bitmap != null) bmps.add(q);
      else if (q.text != null && q.text.length() > 0) texts.add(boMau(q.text));
    }
    if (texts.isEmpty() && bmps.isEmpty()) {
      if (mauText == null) return anchorY;
      texts.add(mauText);
    }

    float baseSp = dat.le("pdCo", 20) * tabScale * (laPhu ? dat.pdCoPhu() / 100f : 1f);
    p.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, baseSp, getResources().getDisplayMetrics()));
    p.setTypeface(Ve.phongPd(getContext(), dat.phongPd(), dat.bat("pdDam", true)));
    int mauChu = MAU[(laPhu ? dat.pdMauPhu() : dat.so("pdMau", 0)) % MAU.length];
    float vien = dat.le("pdVien", 2);
    float nen = dat.le("pdNen", 0);
    boolean bong = dat.bat("pdBong", true);

    List<StaticLayout> layouts = new ArrayList<>();
    float totalH = 0;
    for (CharSequence s : texts) {
      StaticLayout l = StaticLayout.Builder.obtain(s, 0, s.length(), p, rong)
          .setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(false).setLineSpacing(0, 1.08f).build();
      layouts.add(l);
      totalH += l.getHeight();
    }
    for (Cue q : bmps) {
      float bw = q.size == Cue.DIMEN_UNSET ? Math.min(rong, rong * .8f) : Math.min(rong, q.size * rong);
      totalH += bw * q.bitmap.getHeight() / Math.max(1, q.bitmap.getWidth());
    }
    int nItems = layouts.size() + bmps.size();
    if (nItems > 1) totalH += (nItems - 1) * 4 * d;

    float curY;
    if (neo == -1) curY = anchorY - totalH;
    else if (neo == 1) curY = anchorY;
    else curY = Math.max(8 * d, Math.min(H - totalH - 8 * d, anchorY - totalH / 2f));

    for (Cue q : bmps) {
      float bw = q.size == Cue.DIMEN_UNSET ? Math.min(rong, rong * .8f) : Math.min(rong, q.size * rong);
      float bh = bw * q.bitmap.getHeight() / Math.max(1, q.bitmap.getWidth());
      c.drawBitmap(q.bitmap, new Rect(0, 0, q.bitmap.getWidth(), q.bitmap.getHeight()),
          new RectF(xLeft + (rong - bw) / 2f, curY, xLeft + (rong + bw) / 2f, curY + bh), null);
      curY += bh + 4 * d;
    }

    for (StaticLayout l : layouts) {
      c.save();
      c.translate(xLeft, curY);
      if (nen > 0) {
        pNen.setColor(((int) (nen * 2.55f) << 24));
        for (int i = 0; i < l.getLineCount(); i++) {
          if (l.getLineWidth(i) > 0) {
            c.drawRoundRect(l.getLineLeft(i) - 8 * d, l.getLineTop(i) - (i == 0 ? 3 * d : 0),
                l.getLineRight(i) + 8 * d, l.getLineBottom(i) + (i == l.getLineCount() - 1 ? 3 * d : 0), 5 * d, 5 * d, pNen);
          }
        }
      }
      if (vien > 0) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(vien * 2 * d);
        p.setColor(MAU[dat.so("pdMauVien", 5) % MAU.length]);
        l.draw(c);
      }
      p.setStyle(Paint.Style.FILL);
      p.setColor(mauChu);
      if (bong) p.setShadowLayer(3 * d, 0, d, 0xB3000000);
      l.draw(c);
      p.clearShadowLayer();
      c.restore();
      curY += l.getHeight() + 4 * d;
    }

    return neo == -1 ? anchorY - totalH - 4 * d : neo == 1 ? anchorY + totalH + 4 * d : anchorY;
  }
}
