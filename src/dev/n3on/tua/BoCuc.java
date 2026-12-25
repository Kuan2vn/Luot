package dev.n3on.tua;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Vị trí và kiểu của thẻ báo và nút tua. Lưu được thành nhiều hồ sơ. */
final class BoCuc {
  static final int NUT_AN = 0, NUT_DUOI = 1, NUT_GIUA = 2, NUT_TRAI = 3, NUT_PHAI = 4, NUT_TU_DAT = 5;
  static final int THE_TREN = 0, THE_TRAI = 1, THE_PHAI = 2, THE_TU_DAT = 3;

  int nut = NUT_GIUA, the = THE_TREN;
  boolean gon, luon;
  float coThe = 15, coNut = 46, moNut = 55;
  /** Tâm theo tỷ lệ màn hình: [dọc 0 / ngang 1][nút lùi, nút tới, thẻ][x, y]; -1 là chưa đặt. */
  float[][][] cho = {{{-1, -1}, {-1, -1}, {-1, -1}}, {{-1, -1}, {-1, -1}, {-1, -1}}};

  String viet() {
    try {
      JSONObject o = new JSONObject().put("nut", nut).put("the", the).put("gon", gon).put("luon", luon)
          .put("coThe", coThe).put("coNut", coNut).put("moNut", moNut);
      JSONArray a = new JSONArray();
      for (float[][] h : cho) for (float[] v : h) a.put(v[0]).put(v[1]);
      return o.put("cho", a).toString();
    } catch (JSONException e) { throw new IllegalStateException(e); }
  }

  static BoCuc doc(String s) {
    BoCuc b = new BoCuc();
    if (s == null) return b;
    try {
      JSONObject o = new JSONObject(s);
      b.nut = o.optInt("nut", b.nut);
      b.the = o.optInt("the", b.the);
      b.gon = o.optBoolean("gon");
      b.luon = o.optBoolean("luon");
      b.coThe = (float) o.optDouble("coThe", b.coThe);
      b.coNut = (float) o.optDouble("coNut", b.coNut);
      b.moNut = (float) o.optDouble("moNut", b.moNut);
      JSONArray a = o.optJSONArray("cho");
      if (a != null && a.length() == 12)
        for (int i = 0; i < 12; i++) b.cho[i / 6][i / 2 % 3][i % 2] = (float) a.getDouble(i);
    } catch (JSONException e) { return new BoCuc(); }
    return b;
  }

  // ----- Hồ sơ -----

  static JSONArray dsHoSo(Dat d) {
    try { return new JSONArray(d.p.getString("hoso", "[]")); } catch (JSONException e) { return new JSONArray(); }
  }

  static void luuHoSo(Dat d, String ten, BoCuc b) {
    JSONArray cu = dsHoSo(d), moi = new JSONArray();
    boolean co = false;
    try {
      for (int i = 0; i < cu.length(); i++) {
        JSONObject o = cu.getJSONObject(i);
        if (o.getString("ten").equals(ten)) { o.put("bc", b.viet()); co = true; }
        moi.put(o);
      }
      if (!co) moi.put(new JSONObject().put("ten", ten).put("bc", b.viet()));
    } catch (JSONException e) { return; }
    d.p.edit().putString("hoso", moi.toString()).putString("hosoDang", ten).apply();
  }

  static void xoaHoSo(Dat d, String ten) {
    JSONArray cu = dsHoSo(d), moi = new JSONArray();
    for (int i = 0; i < cu.length(); i++) {
      JSONObject o = cu.optJSONObject(i);
      if (o != null && !ten.equals(o.optString("ten"))) moi.put(o);
    }
    d.p.edit().putString("hoso", moi.toString()).remove("hosoDang").apply();
  }
}
