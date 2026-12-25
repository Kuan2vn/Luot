package dev.n3on.tua;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Vị trí mọi thứ trên màn hình phát, tính bằng dp, chỉ là phép tính thuần nên thử được trên máy tính với mọi cỡ màn hình.
 * Luôn tính lại từ kích thước hiện tại, nên xoay màn hình không để lại vị trí cũ.
 */
final class BoTri {
  static final float HANG = 36, TREN = 48, THANH = 30, NHANH = 40, NUT = 44;

  // Đầu vào
  float w, h, trai, tren, phai, duoi; // kích thước và phần bị camera chiếm
  float le;                           // lề đen mỗi bên hình
  float leDoc;                        // lề đen trên và dưới hình
  int nut, the;                       // như trong BoCuc
  float coNut = 46;
  float theW, theH;                   // cỡ thẻ báo sau khi đo chữ
  boolean hien;                       // các nút đang hiện
  boolean tin = true;                 // có giờ và pin ở thanh trên
  boolean duoiThanh;                  // nút phát và chuyển video nằm dưới thanh tua thay vì giữa màn
  boolean nhieu;                      // danh sách có nhiều video, cần nút trước và kế
  boolean tablet;                     // màn hình máy tính bảng (sw >= 600dp)
  float dayTren, dinhDuoi;            // vùng trống giữa thanh trên và cụm dưới
  boolean xoayGd = true;              // có nút xoay riêng giao diện
  boolean khoi;                       // các nút nằm trong khối, cần hở mép màn hình thêm một chút
  float[] choLui = {-1, -1}, choToi = {-1, -1}, choThe = {-1, -1};

  /** Kết quả: tên -> {trái, trên, phải, dưới}. */
  final Map<String, float[]> o = new LinkedHashMap<>();

  private void dat(String ten, float x, float y, float rong, float cao) { o.put(ten, new float[] {x, y, x + rong, y + cao}); }
  private void tam(String ten, float cx, float cy, float rong, float cao) { dat(ten, cx - rong / 2, cy - cao / 2, rong, cao); }

  boolean ngang() { return w > h; }

  /** Phần lề đen dùng được, trừ chỗ camera. */
  float leDung(boolean benTrai) { return le - (benTrai ? trai : phai); }

  /** Tâm x cho một vật rộng rong đặt ở lề. Lề hẹp hơn vật thì đặt sát mép, chồng lên hình một chút. */
  private float xLe(boolean benTrai, float rong) {
    float co = benTrai ? trai : phai;
    float x = leDung(benTrai) >= rong + 6 ? co + leDung(benTrai) / 2 : co + rong / 2 + 8;
    return benTrai ? x : w - x;
  }

  private static float kep(float v, float a, float b) { return b < a ? (a + b) / 2 : Math.max(a, Math.min(b, v)); }

  BoTri tinh() {
    o.clear();
    boolean ng = ngang();
    boolean tab = tablet || Math.min(w, h) >= 600;
    float padX = tab ? 20 : 10;
    float trenH = tab ? 52 : TREN;
    float hangH = tab ? 40 : HANG;
    float thanhH = tab ? 36 : THANH;
    float nhanhH = tab ? 44 : NHANH;
    float nutS = tab ? 48 : NUT;
    float taiW = tab ? 168 : 148;
    float tinW = tab ? 116 : 104;
    float x0 = trai + padX, x1 = w - phai - padX;

    // Hàng trên: quay lại, tên, giờ và pin, danh sách, phụ đề, cài đặt
    float y = ng ? tren + (tab ? 12 : khoi ? 8 : 6) : Math.max(tren + (khoi ? 4 : 0), khoi ? 28 : 26);

    dat("back", x0, y, trenH, trenH);
    dat("tune", x1 - trenH, y, trenH, trenH);
    dat("cc", x1 - 2 * trenH, y, trenH, trenH);
    dat("ds", x1 - 3 * trenH, y, trenH, trenH);
    float tenDen = x1 - 3 * trenH - 8;
    if (ng) {
      if (tin) { dat("tin", tenDen - tinW, y, tinW, trenH); tenDen -= tinW + 8; }
    } else if (tin) dat("tin", x1 - tinW - 4, Math.max(2, y - 22), tinW, 20); // cầm dọc: nằm ngang tầm camera, như thanh trạng thái
    dat("ten", x0 + trenH + 4, y, Math.max(24, tenDen - x0 - trenH - 4), trenH);
    dayTren = y + trenH;

    // Đáy, từ dưới lên: nút nhanh và khoá, thanh tua chạy hết bề ngang, rồi thời gian bên trái, tốc độ, tỷ lệ, xoay bên phải
    float d = h - duoi - (tab ? 14 : ng ? khoi ? 8 : 3 : khoi ? 18 : 16);
    float yQ = d - nhanhH, yC = ng ? yQ : yQ - nutS, yT = (duoiThanh ? yC : yQ) - thanhH, yN = yT - hangH;

    float xQ = x0;
    if (duoiThanh) {
      // Cầm ngang: cụm phát ở đầu hàng nút nhanh. Cầm dọc: một hàng riêng ở giữa, ngay dưới thanh tua.
      String[] cum = nut == BoCuc.NUT_GIUA ? nhieu ? new String[] {"truoc", "lui", "phat", "toi", "ke"} : new String[] {"lui", "phat", "toi"}
          : nhieu ? new String[] {"truoc", "phat", "ke"} : new String[] {"phat"};
      float buoc = ng ? nutS : tab ? 68 : 60, cao = ng ? nhanhH : nutS, x = ng ? x0 : w / 2 - buoc * cum.length / 2;
      for (String t : cum) {
        boolean vong = t.equals("lui") || t.equals("toi"); // nút có số giây vẽ theo cỡ ô
        tam(t, x + buoc / 2, yC + cao / 2, vong ? (tab ? 42 : 40) : buoc, vong ? (tab ? 42 : 40) : cao);
        x += buoc;
      }
      if (ng) xQ = x + 10;
    }
    float gdW = xoayGd ? tab ? 64 : 58 : 0;
    dat("nhanh", xQ, yQ, Math.max(24, x1 - xQ - nutS - gdW - 6), nhanhH);
    if (xoayGd) dat("xoaygd", x1 - nutS - gdW, yQ, gdW, nhanhH);
    dat("khoa", x1 - nutS, yQ, nutS, nhanhH);
    dat("thanh", x0, yT, x1 - x0, thanhH);
    dat("xoay", x1 - nutS, yN, nutS, hangH);
    dat("hinh", x1 - 2 * nutS, yN, nutS, hangH);
    dat("toc", x1 - 3 * nutS, yN, nutS, hangH);
    float taiMax = x1 - 3 * nutS - (nut == BoCuc.NUT_DUOI ? 2 * Math.min(hangH, coNut) + 10 : 4) - (x0 + 2);
    dat("tai", x0 + 2, yN, Math.max(88, Math.min(taiW, taiMax)), hangH); // lùi 2 để chữ thẳng hàng với đầu thanh tua
    if (nut == BoCuc.NUT_DUOI) {
      float co = Math.min(hangH, coNut), y2 = yN + (hangH - co) / 2;
      dat("toi", x1 - 3 * nutS - co - 2, y2, co, co);
      dat("lui", x1 - 3 * nutS - 2 * co - 6, y2, co, co);
    }
    dinhDuoi = yN - (khoi ? 4 : 0);

    // Giữa: trước, lùi, phát, tới, kế
    float cx = w / 2, cy = h / 2, khe = tab ? (ng ? 44 : 26) : (ng ? 32 : 18);
    float coGiua = Math.min(tab ? 64 : 56, coNut);
    if (!duoiThanh) {
      float pSz = tab ? 84 : 72;
      float r = tab ? 30 : 24;
      float nSz = tab ? 64 : 56;
      tam("phat", cx, cy, pSz, pSz);
      if (nut == BoCuc.NUT_GIUA) {
        tam("lui", cx - r - khe - coGiua / 2, cy, coGiua, coGiua);
        tam("toi", cx + r + khe + coGiua / 2, cy, coGiua, coGiua);
        r += khe + coGiua;
      } else khe = tab ? 46 : 36;
      if (nhieu) {
        tam("truoc", cx - r - khe - (tab ? 24 : 20), cy, nSz, nSz);
        tam("ke", cx + r + khe + (tab ? 24 : 20), cy, nSz, nSz);
      }
    }
    float yK = ng ? yN + (hangH - 36) / 2 : duoiThanh ? cy - 18 : cy + (tab ? 48 : 36); // cầm ngang: giữa hàng thời gian, để không đè phụ đề
    dat("khungLui", cx - 48, yK, 44, 36);
    dat("khungToi", cx + 4, yK, 44, 36);

    // Nút tua nổi
    float dinhLui = -1;
    if (nut == BoCuc.NUT_TU_DAT) {
      boolean daDat = choLui[0] >= 0 || choToi[0] >= 0;
      if (daDat) {
        // Khi người dùng đã tự đặt vị trí: dùng cỡ ổn định và chỉ giới hạn theo mép vật lý của màn hình (cho phép kéo ra sát mép màn dài).
        float co = Math.min(coNut, Math.min(w, h) * .42f);
        float[] a = choLui[0] >= 0 ? new float[] {choLui[0] * w, choLui[1] * h} : new float[] {xLe(true, co), cy};
        float[] b = choToi[0] >= 0 ? new float[] {choToi[0] * w, choToi[1] * h} : new float[] {xLe(false, co), cy};
        tam("lui", kep(a[0], co / 2, w - co / 2), kep(a[1], co / 2, h - co / 2), co, co);
        tam("toi", kep(b[0], co / 2, w - co / 2), kep(b[1], co / 2, h - co / 2), co, co);
      } else {
        boolean cungBen = the == BoCuc.THE_TRAI || the == BoCuc.THE_PHAI;
        float dinh = dayTren + (cungBen ? theH + 10 : 0);
        if (!ng) dinh = Math.max(cy + 40, h - leDoc < dinhDuoi - 2 * coNut - 22 ? h - leDoc : 0);
        float co = Math.min(coNut, (dinhDuoi - dinh - 22) / 2);
        float giua = kep(ng ? cy : dinh + co + 8, dinh + co + 8, dinhDuoi - co - 8);
        tam("lui", kep(xLe(true, co), trai + co / 2, w - phai - co / 2), kep(giua, co / 2, h - co / 2), co, co);
        tam("toi", kep(xLe(false, co), trai + co / 2, w - phai - co / 2), kep(giua, co / 2, h - co / 2), co, co);
      }
      dinhLui = Math.min(o.get("lui")[1], o.get("toi")[1]);
    } else if (nut >= BoCuc.NUT_TRAI) {
      boolean bt = nut == BoCuc.NUT_TRAI;
      boolean cungBen = the == (bt ? BoCuc.THE_TRAI : BoCuc.THE_PHAI);
      float dinh = dayTren + (cungBen ? theH + 10 : 0);
      if (!ng) dinh = Math.max(cy + 40, h - leDoc < dinhDuoi - 2 * coNut - 22 ? h - leDoc : 0); // cầm dọc: xuống dưới hàng nút giữa, vừa tầm ngón cái
      float co = Math.min(coNut, (dinhDuoi - dinh - 22) / 2);
      float xn = xLe(bt, co), giua = kep(ng ? cy : dinh + co + 8, dinh + co + 8, dinhDuoi - co - 8);
      float[] a = {xn, giua + co / 2 + 3}, b = {xn, giua - co / 2 - 3};
      tam("lui", kep(a[0], trai + co / 2, w - phai - co / 2), kep(a[1], co / 2, h - co / 2), co, co);
      tam("toi", kep(b[0], trai + co / 2, w - phai - co / 2), kep(b[1], co / 2, h - co / 2), co, co);
      dinhLui = Math.min(o.get("lui")[1], o.get("toi")[1]);
    }

    // Thẻ báo
    float tx = cx, ty = (hien ? dayTren + 8 : Math.max(tren, ng ? 14 : 26)) + theH / 2;
    if (the == BoCuc.THE_TU_DAT && choThe[0] >= 0) {
      tx = choThe[0] * w; ty = choThe[1] * h;
      tam("the", kep(tx, theW / 2 + 4, w - theW / 2 - 4), kep(ty, theH / 2 + 4, h - theH / 2 - 4), theW, theH);
    } else {
      if (the == BoCuc.THE_TRAI || the == BoCuc.THE_PHAI) {
        boolean bt = the == BoCuc.THE_TRAI;
        tx = xLe(bt, theW);
        boolean cungBen = nut == (bt ? BoCuc.NUT_TRAI : BoCuc.NUT_PHAI) || nut == BoCuc.NUT_TU_DAT;
        float day = cungBen ? dinhLui - 6 : h * .45f;
        ty = kep(h * .3f, dayTren + 4 + theH / 2, day - theH / 2);
      }
      tam("the", kep(tx, trai + theW / 2 + 4, w - phai - theW / 2 - 4), kep(ty, theH / 2 + 4, h - theH / 2 - 4), theW, theH);
    }

    // Thanh trượt độ sáng và âm lượng
    float slW = 44; // vạch chỉ rộng 4, phần còn lại là chỗ cho số và biểu tượng
    float cao = Math.min(tab ? 220 : 172, dinhDuoi - dayTren - 24), gy = (dayTren + dinhDuoi) / 2;
    tam("sang", xLe(false, slW), gy, slW, cao); // vuốt bên trái thì thanh hiện bên phải, không bị tay che
    tam("am", xLe(true, slW), gy, slW, cao);
    return this;
  }

  /** Bề ngang tối đa của thẻ báo: ở lề thì phải nằm gọn trong lề đen. */
  float theToiDa() {
    if (the == BoCuc.THE_TRAI || the == BoCuc.THE_PHAI) {
      float l = leDung(the == BoCuc.THE_TRAI);
      if (l >= 48) return l - 8;
      return w * .3f;
    }
    return w * .7f;
  }

  /** Cỡ hình trên màn hình. kieu: 0 vừa khung, 1 lấp đầy, 2 kéo giãn, 3 cỡ gốc (gw x gh), còn lại theo tỷ lệ t. */
  static float[] hinh(float w, float h, float tile, int kieu, float t, float phong, float gw, float gh) {
    float q = kieu == 2 ? w / h : t > 0 ? t : tile;
    boolean theoRong = (w / h > q) == (kieu == 1);
    float hw = theoRong ? w : h * q, hh = theoRong ? w / q : h;
    if (kieu == 3 && gw > 0) { hw = gw; hh = gh; }
    return new float[] {hw * phong, hh * phong};
  }
}
