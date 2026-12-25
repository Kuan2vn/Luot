package dev.n3on.tua;

import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Nối với Jellyfin. Đăng nhập bằng Kết nối nhanh (Quick Connect): Tua xin một mã, người dùng duyệt mã đó
 * trong Jellyfin. Tua không bao giờ thấy mật khẩu, và có thể bị gỡ quyền trong mục Thiết bị của Jellyfin.
 *
 * Danh sách phát: giao diện Rạp Đêm ghi hàng đợi vào ô nhớ "tua-hang-doi" của tài khoản trên máy chủ,
 * Tua đọc ra rồi ghi lại "tua-nhan" để Jellyfin biết là Tua tự phát tiếp.
 */
final class Jelly {
  interface CoDs { void co(List<Muc> ds, int chiSo); }
  interface Bao { void bao(String loi); }
  interface Ma { void co(String ma); }

  private static final Handler TAY = new Handler(Looper.getMainLooper());
  private static final ExecutorService LUONG = Executors.newSingleThreadExecutor();
  /** Mã đang chờ duyệt và lỗi gần nhất; giữ chung để rời màn hình rồi quay lại vẫn thấy. */
  static String maDang, loiDang;
  private final Dat dat;
  private final Context app;

  Jelly(Context c) {
    app = c.getApplicationContext();
    dat = new Dat(c);
    if (!dat.p.contains("jfMay")) dat.p.edit().putString("jfMay", UUID.randomUUID().toString()).apply();
  }

  String goc() { return dat.p.getString("jfGoc", null); }
  boolean daNoi() { return goc() != null && dat.p.getString("jfKhoa", null) != null; }
  String ten() { return dat.p.getString("jfTen", ""); }
  void ngat() {
    if (daNoi()) LUONG.execute(() -> { try { goi("POST", "/Sessions/Logout", null); } catch (Exception e) { log(e); } xoa(); });
  }
  private void xoa() { dat.p.edit().remove("jfKhoa").remove("jfUser").remove("jfTen").apply(); }

  /** Địa chỉ máy chủ suy ra từ một đường dẫn video của Jellyfin. */
  static String gocTu(Uri u) {
    String s = u.toString();
    int i = s.toLowerCase(Locale.ROOT).indexOf("/videos/");
    return i > 0 ? s.substring(0, i) : null;
  }

  /** Video này có thuộc máy chủ đã nối không. */
  boolean cua(Uri u) {
    String g = gocTu(u);
    return daNoi() && g != null && (goc().equalsIgnoreCase(g) || g.equalsIgnoreCase(dat.p.getString("jfKhac", null)));
  }

  /** App Jellyfin có thể gọi cùng máy chủ bằng địa chỉ khác (tên máy, IP). So mã máy chủ; khoá đăng nhập chỉ gửi tới goc(). */
  private boolean nhanMay(Uri u) {
    if (cua(u)) return true;
    String g = gocTu(u), ma = dat.p.getString("jfMaMay", "");
    if (g == null || ma.isEmpty()) return false;
    try {
      if (!ma.equals(new JSONObject(goi(g, null, "GET", "/System/Info/Public", null)).optString("Id"))) return false;
      dat.p.edit().putString("jfKhac", g).apply();
      return true;
    } catch (Exception e) { log(e); return false; }
  }

  // ---------- Gọi máy chủ ----------

  private static void log(Exception e) { Log.w("Tua", "jellyfin: " + e.getClass().getSimpleName() + " " + e.getMessage()); }

  private static final class LoiMa extends Exception {
    final int ma;
    LoiMa(int ma) { super("HTTP " + ma); this.ma = ma; }
  }

  private String goi(String cach, String duong, JSONObject than) throws Exception {
    return goi(goc(), dat.p.getString("jfKhoa", null), cach, duong, than);
  }

  private String goi(String goc, String khoa, String cach, String duong, JSONObject than) throws Exception {
    HttpURLConnection h = (HttpURLConnection) new URL(goc + duong).openConnection();
    try {
      h.setRequestMethod(cach);
      h.setConnectTimeout(4000);
      h.setReadTimeout(8000);
      h.setRequestProperty("Authorization", "MediaBrowser Client=\"Luot\", Device=\"" + Build.MODEL.replaceAll("[^\\x20-\\x7e]|\"", "")
          + "\", DeviceId=\"" + dat.p.getString("jfMay", "") + "\", Version=\"0.6.1\"" + (khoa != null ? ", Token=\"" + khoa + "\"" : ""));
      if (cach.equals("POST")) {
        h.setDoOutput(true);
        byte[] b = than == null ? new byte[0] : than.toString().getBytes(StandardCharsets.UTF_8);
        if (than != null) h.setRequestProperty("Content-Type", "application/json");
        h.setFixedLengthStreamingMode(b.length);
        h.getOutputStream().write(b);
      }
      int ma = h.getResponseCode();
      if (ma >= 400) throw new LoiMa(ma);
      InputStream in = h.getInputStream();
      ByteArrayOutputStream o = new ByteArrayOutputStream();
      byte[] b = new byte[16384];
      for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n);
      return o.toString("UTF-8");
    } finally { h.disconnect(); }
  }

  // ---------- Đăng nhập bằng mã ----------

  /** Hỏi trong mạng nhà xem máy chủ Jellyfin ở đâu. */
  void timMay(Ma tra) {
    new Thread(() -> {
      String kq = goc();
      if (kq == null) try (DatagramSocket s = new DatagramSocket()) {
        s.setBroadcast(true);
        s.setSoTimeout(1500);
        byte[] q = "Who is JellyfinServer?".getBytes(StandardCharsets.US_ASCII);
        s.send(new DatagramPacket(q, q.length, InetAddress.getByName("255.255.255.255"), 7359));
        DatagramPacket p = new DatagramPacket(new byte[2048], 2048);
        s.receive(p);
        kq = new JSONObject(new String(p.getData(), 0, p.getLength(), StandardCharsets.UTF_8)).optString("Address", null);
      } catch (Exception e) { log(e); }
      String k = kq;
      TAY.post(() -> tra.co(k));
    }).start();
  }

  private static volatile int phien;
  void huyNoi() { phien++; maDang = null; }

  void noi(String diaChi, Ma coMa, Bao xong) {
    int luot = ++phien;
    loiDang = maDang = null;
    String s = diaChi.trim().replaceAll("/+$", "");
    if (!s.startsWith("http")) s = "http://" + s;
    if (Uri.parse(s).getPort() < 0 && s.startsWith("http://")) s += ":8096";
    String goc = s;
    new Thread(() -> {
      String loi = null;
      try {
        JSONObject o = new JSONObject(goi(goc, null, "POST", "/QuickConnect/Initiate", null));
        String bi = o.getString("Secret"), ma = o.getString("Code");
        TAY.post(() -> { if (luot == phien) { maDang = ma; coMa.co(ma); } });
        boolean duyet = false;
        for (int i = 0; i < 150 && luot == phien && !duyet; i++) {
          Thread.sleep(2000);
          // Máy có thể mất mạng thoáng qua khi người dùng sang Jellyfin duyệt mã.
          try { duyet = new JSONObject(goi(goc, null, "GET", "/QuickConnect/Connect?secret=" + Uri.encode(bi), null)).optBoolean("Authenticated"); }
          catch (java.io.IOException e) { log(e); }
        }
        if (luot != phien) return;
        if (!duyet) loi = "Mã đã hết hạn, hãy thử lại";
        else {
          JSONObject r = new JSONObject(goi(goc, null, "POST", "/Users/AuthenticateWithQuickConnect", new JSONObject().put("Secret", bi)));
          JSONObject u = r.getJSONObject("User");
          dat.p.edit().putString("jfGoc", goc).putString("jfKhoa", r.getString("AccessToken"))
              .putString("jfMaMay", r.optString("ServerId")).putString("jfUser", u.getString("Id")).putString("jfTen", u.optString("Name")).apply();
        }
      } catch (LoiMa e) {
        loi = e.ma == 401 ? "Máy chủ đang tắt Kết nối nhanh" : e.ma == 404 ? "Mã đã hết hạn, hãy thử lại" : "Máy chủ báo lỗi " + e.ma;
      } catch (Exception e) { log(e); loi = "Không gọi được máy chủ. Kiểm tra lại địa chỉ và Wi-Fi"; }
      String l = loi;
      TAY.post(() -> {
        if (luot != phien) return;
        maDang = null;
        loiDang = l;
        android.widget.Toast.makeText(app, l == null ? "Lướt đã nối với Jellyfin" : l, android.widget.Toast.LENGTH_LONG).show();
        xong.bao(l);
      });
    }).start();
  }

  // ---------- Danh sách phát ----------

  private String oNho(String ten) {
    return "/DisplayPreferences/" + ten + "?client=tua&userId=" + dat.p.getString("jfUser", "");
  }

  /** Lấy hàng đợi Jellyfin vừa gửi cho video id. luc: thời điểm Tua được mở, để bỏ qua hàng đợi cũ. */
  void hangDoi(Uri u, String id, long luc, CoDs tra) {
    if (daNoi()) LUONG.execute(() -> {
      if (!nhanMay(u)) return;
      try {
        for (int lan = 0; lan < 6; lan++) {
          JSONObject c = new JSONObject(goi("GET", oNho("tua-hang-doi"), null)).optJSONObject("CustomPrefs");
          if (c != null && c.optString("bai").equals(id) && Long.parseLong(c.optString("luc", "0")) > luc - 20_000) {
            String[] ids = c.optString("ids").split(",");
            int i = Integer.parseInt(c.optString("i", "0"));
            JSONObject n = new JSONObject(goi("GET", oNho("tua-nhan"), null));
            n.put("CustomPrefs", new JSONObject().put("luc", c.optString("luc")));
            goi("POST", oNho("tua-nhan"), n);
            List<Muc> ds = chiTiet(ids);
            int cho = -1;
            for (int k = 0; k < ds.size(); k++)
              if (ds.get(k).id.equals(id) && (cho < 0 || Math.abs(k - i) < Math.abs(cho - i))) cho = k;
            int cc = cho;
            if (cc >= 0) TAY.post(() -> tra.co(ds, cc));
            return;
          }
          Thread.sleep(500);
        }
        // Mở một video lẻ: vẫn lấy thông tin của chính nó.
        List<Muc> ds = chiTiet(new String[] {id});
        if (ds.size() == 1) TAY.post(() -> tra.co(ds, 0));
      } catch (LoiMa e) { log(e); if (e.ma == 401) xoa(); } catch (Exception e) { log(e); }
    });
  }

  private List<Muc> chiTiet(String[] ids) throws Exception {
    Map<String, Muc> co = new HashMap<>();
    for (int d = 0; d < ids.length; d += 80) {
      StringBuilder b = new StringBuilder();
      for (int k = d; k < Math.min(ids.length, d + 80); k++) b.append(k > d ? "," : "").append(ids[k]);
      JSONArray a = new JSONObject(goi("GET", "/Items?userId=" + dat.p.getString("jfUser", "") + "&Fields=Path,MediaStreams,MediaSources,DateCreated&EnableImages=false&Ids=" + b, null)).getJSONArray("Items");
      for (int k = 0; k < a.length(); k++) {
        JSONObject o = a.getJSONObject(k);
        String id = o.getString("Id").replace("-", "").toLowerCase(Locale.ROOT);
        Muc m = new Muc(Uri.parse(goc() + "/Videos/" + id + "/stream?static=true&mediaSourceId=" + id), tenDep(o));
        m.id = id;
        m.duongDan = o.isNull("Path") ? null : o.optString("Path", null);
        m.daiMs = o.optLong("RunTimeTicks") / 10_000;
        JSONArray ng0 = o.optJSONArray("MediaSources");
        if (ng0 != null && ng0.length() > 0) m.co = ng0.getJSONObject(0).optLong("Size", -1);
        try { m.tao = java.time.OffsetDateTime.parse(o.optString("DateCreated")).toInstant().toEpochMilli(); }
        catch (java.time.format.DateTimeParseException e) { m.tao = 0; }
        JSONArray kem = ng0 != null && ng0.length() > 0 ? ng0.getJSONObject(0).optJSONArray("MediaAttachments") : null;
        for (int j = 0; kem != null && j < kem.length(); j++)
          if (TrichLoi.laPhong(kem.getJSONObject(j).optString("FileName"), kem.getJSONObject(j).optString("MimeType") + kem.getJSONObject(j).optString("Codec"))) m.dinhKem.add(kem.getJSONObject(j).optInt("Index"));
        JSONObject ud = o.optJSONObject("UserData");
        if (ud != null) m.viTriMs = ud.optLong("PlaybackPositionTicks") / 10_000;
        JSONArray st = o.optJSONArray("MediaStreams");
        m.pdTrong = new ArrayList<>();
        for (int j = 0; st != null && j < st.length(); j++) {
          JSONObject x = st.getJSONObject(j);
          if ("Subtitle".equals(x.optString("Type")) && !x.optBoolean("IsExternal")) m.pdTrong.add(x.optInt("Index"));
          if (!"Subtitle".equals(x.optString("Type")) || !x.optBoolean("IsExternal") || !x.optBoolean("IsTextSubtitleStream")) continue;
          String ng = x.isNull("Language") ? null : x.optString("Language", null);
          boolean ass = x.optString("Codec").matches("(?i)ass|ssa"); // .ass phải lấy nguyên bản, đổi sang VTT là mất kiểu
          m.phuDe.add(new MediaItem.SubtitleConfiguration.Builder(Uri.parse(goc() + "/Videos/" + id + "/" + id + "/Subtitles/" + x.optInt("Index") + "/0/Stream." + (ass ? "ass" : "vtt")))
              .setMimeType(ass ? MimeTypes.TEXT_SSA : MimeTypes.TEXT_VTT).setLanguage(ng).setLabel(x.optString("DisplayTitle", "Phụ đề"))
              .setSelectionFlags(x.optBoolean("IsDefault") ? C.SELECTION_FLAG_DEFAULT : 0).build());
        }
        co.put(id, m);
      }
    }
    List<Muc> ds = new ArrayList<>();
    for (String id : ids) if (co.containsKey(id)) ds.add(co.get(id));
    return ds;
  }

  interface CoY { void co(TimPhuDe.Y y); }

  /** Hỏi Jellyfin xem video này là phim gì, để tìm phụ đề. null nếu không hỏi được. */
  void laPhimGi(Muc m, CoY tra) {
    LUONG.execute(() -> {
      TimPhuDe.Y y = null;
      try {
        if (m.id != null && daNoi() && nhanMay(m.uri)) {
          JSONObject o = mot(m.id);
          y = new TimPhuDe.Y();
          y.nam = o.optInt("ProductionYear");
          y.ten = o.isNull("OriginalTitle") ? o.optString("Name") : o.optString("OriginalTitle", o.optString("Name"));
          String duong = o.optString("Path");
          y.ban = duong.substring(Math.max(duong.lastIndexOf('/'), duong.lastIndexOf('\\')) + 1);
          if ("Episode".equals(o.optString("Type"))) {
            y.mua = o.optInt("ParentIndexNumber", 1);
            y.tap = o.optInt("IndexNumber", 1);
            y.ten = o.optString("SeriesName");
            y.nam = 0;
            if (!o.isNull("SeriesId")) o = mot(o.getString("SeriesId"));
          }
          JSONObject ma = o.optJSONObject("ProviderIds");
          if (ma != null) for (java.util.Iterator<String> i = ma.keys(); i.hasNext(); ) { String k = i.next(); if (k.equalsIgnoreCase("imdb") && ma.optString(k).matches("tt\\d+")) y.imdb = ma.optString(k); }
        }
      } catch (Exception e) { log(e); }
      TimPhuDe.Y kq = y;
      TAY.post(() -> tra.co(kq));
    });
  }

  private JSONObject mot(String id) throws Exception {
    return new JSONObject(goi("GET", "/Items?userId=" + dat.p.getString("jfUser", "") + "&Fields=ProviderIds,OriginalTitle,Path&EnableImages=false&Ids=" + id, null)).getJSONArray("Items").getJSONObject(0);
  }

  private static String tenDep(JSONObject o) {
    String t = o.optString("Name");
    if (!"Episode".equals(o.optString("Type"))) return t;
    return o.optString("SeriesName") + " · Tập " + o.optInt("IndexNumber") + (t.isEmpty() ? "" : " · " + t);
  }

  // ---------- Báo tiến độ ----------

  /** kieu: "" bắt đầu, "/Progress" đang xem, "/Stopped" dừng. */
  void bao(String kieu, Muc m, long viTriMs, boolean dung) {
    if (m.id == null || !cua(m.uri)) return;
    LUONG.execute(() -> {
      try {
        goi("POST", "/Sessions/Playing" + kieu, new JSONObject().put("ItemId", m.id).put("MediaSourceId", m.id)
            .put("PositionTicks", viTriMs * 10_000).put("IsPaused", dung).put("CanSeek", true).put("PlayMethod", "DirectPlay"));
      } catch (Exception e) { log(e); }
    });
  }
}
