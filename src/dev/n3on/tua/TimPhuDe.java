package dev.n3on.tua;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Tìm phụ đề trên mạng: tên phim -> mã IMDb (danh mục Cinemeta) -> phụ đề của OpenSubtitles qua cổng mở của Stremio.
 * Không cần tài khoản. Chỉ gửi tên phim đang tìm, mã IMDb và số tập; chỉ chạy khi người dùng bấm.
 */
final class TimPhuDe {
  /** Điều đoán được từ tên tệp. tap = 0 là phim lẻ. */
  static final class Y {
    String ten = "", imdb;
    int nam, mua, tap;
    /** Tên bản phim, để chọn phụ đề khớp bản. */
    String ban = "";
  }
  static final class Phim { String imdb, ten, nam; boolean bo; }
  static final class Ban { String url, ngon, ten; float fps; int diem; boolean khop, lechFps; }

  private static final Pattern DUOI = Pattern.compile("\\.(mp4|m4v|mkv|webm|mov|avi|ts|m2ts|flv|wmv|mpg|mpeg|rmvb)$", Pattern.CASE_INSENSITIVE);
  private static final Pattern[] TAP = {
      Pattern.compile("\\bs(\\d{1,2}) ?[-.]? ?ep?(\\d{1,4})", Pattern.CASE_INSENSITIVE), Pattern.compile("\\b(\\d{1,2})x(\\d{2,3})\\b"),
      Pattern.compile("\\b(?:season|phần|mùa) ?(\\d{1,2})\\b.{0,20}?\\b(?:episode|ep|tập) ?(\\d{1,4})\\b", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE),
      Pattern.compile("\\bs(\\d{1,2}) - (\\d{1,4})\\b", Pattern.CASE_INSENSITIVE)};
  private static final Pattern MOT = Pattern.compile("(?: - |· ?|\\b)(?:episode|ep|tập|tap) ?(\\d{1,4})\\b| - (\\d{1,4})(?:v\\d)?(?= |$)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
  private static final Pattern NAM = Pattern.compile("\\b(19[2-9]\\d|20\\d\\d)\\b");
  private static final Pattern THE = Pattern.compile("\\b(2160p|1440p|1080[pi]|720p|576p|480p|4k|uhd|blu-?ray|bd-?rip|br-?rip|bdremux|remux|web-?dl|web-?rip|web|hdtv|dvd-?rip|dvd|hd-?rip|hdcam|x26[45]|h ?26[45]|hevc|avc|av1|10bit|hdr|aac|ddp?|dts|nf|amzn|dsnp|atvp|proper|repack|vietsub|thuyết minh|lồng tiếng|multi)\\b", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

  static Y doan(String s) {
    Y y = new Y();
    s = DUOI.matcher(s).replaceFirst("");
    y.ban = s;
    String t = s.replaceAll("[._]+", " ").replaceFirst("^(?:\\[[^\\]]*\\] ?)+", "").replaceAll(" +", " ").trim();
    int het = t.length();
    for (Pattern p : TAP) {
      Matcher m = p.matcher(t);
      if (!m.find()) continue;
      y.mua = Integer.parseInt(m.group(1));
      y.tap = Integer.parseInt(m.group(2));
      het = m.start();
      break;
    }
    if (y.tap == 0) {
      Matcher m = MOT.matcher(t);
      if (m.find() && m.start() > 0) {
        int n = Integer.parseInt(m.group(1) != null ? m.group(1) : m.group(2));
        if (n > 0 && (m.group(1) != null || n < 1900)) { y.mua = 1; y.tap = n; het = m.start(); }
      }
    }
    Matcher m = THE.matcher(t);
    if (m.find() && m.start() > 0) het = Math.min(het, m.start());
    int toiDa = java.time.Year.now().getValue() + 1, cho = -1;
    m = NAM.matcher(t);
    while (m.find()) if (m.start() > 0 && Integer.parseInt(m.group()) <= toiDa && (m.start() < het || y.nam == 0 && y.tap == 0)) { y.nam = Integer.parseInt(m.group()); cho = m.start(); }
    if (cho > 0) het = Math.min(het, cho);
    y.ten = t.substring(0, het).replaceAll("[\\s\\-–·(\\[{,:]+$", "").trim();
    if (y.ten.isEmpty()) y.ten = t;
    return y;
  }

  private static String tron(String s) { return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim(); }

  /** Các phim trùng tên, khả năng cao nhất đứng đầu. */
  static List<Phim> phim(Y y) throws IOException {
    Map<String, Phim> r = new LinkedHashMap<>();
    for (String loai : y.tap > 0 ? new String[] {"series"} : new String[] {"movie", "series"}) {
      try {
        JSONArray a = new JSONObject(chu("https://v3-cinemeta.strem.io/catalog/" + loai + "/top/search=" + URLEncoder.encode(y.ten, "UTF-8").replace("+", "%20") + ".json")).optJSONArray("metas");
        for (int i = 0; a != null && i < a.length(); i++) {
          JSONObject o = a.getJSONObject(i);
          Phim p = new Phim();
          p.imdb = o.optString("imdb_id", o.optString("id"));
          p.ten = o.optString("name");
          p.nam = o.optString("releaseInfo");
          p.bo = loai.equals("series");
          if (p.imdb.matches("tt\\d+")) r.putIfAbsent(p.imdb, p);
        }
      } catch (JSONException e) { throw new IOException(e); }
    }
    List<Phim> l = new ArrayList<>(r.values());
    String ten = tron(y.ten);
    l.sort((a, b) -> hop(b, ten, y.nam) - hop(a, ten, y.nam));
    return l.size() > 8 ? new ArrayList<>(l.subList(0, 8)) : l;
  }

  private static int hop(Phim p, String ten, int nam) {
    int n = 0;
    if (nam > 0 && p.nam.startsWith("" + nam)) n += 4; else if (nam > 0 && (p.nam.startsWith("" + (nam - 1)) || p.nam.startsWith("" + (nam + 1)))) n += 2;
    if (tron(p.ten).equals(ten)) n += 3;
    return n;
  }

  static List<Ban> ban(String imdb, int mua, int tap, String tenBan, float fps) throws IOException {
    List<Ban> r = new ArrayList<>();
    try {
      JSONArray a = new JSONObject(chu("https://opensubtitles-v3.strem.io/subtitles/" + (tap > 0 ? "series/" + imdb + ":" + mua + ":" + tap : "movie/" + imdb) + ".json")).optJSONArray("subtitles");
      for (int i = 0; a != null && i < a.length(); i++) {
        JSONObject o = a.getJSONObject(i);
        String l = o.optString("lang"), n = o.optString("subtitleFileName", "");
        Ban b = new Ban();
        b.ngon = l.startsWith("vi") ? "vi" : l.startsWith("en") ? "en" : null;
        b.url = o.optString("url");
        if (b.ngon == null || !b.url.startsWith("https://") || n.toLowerCase(Locale.ROOT).matches(".*\\.(sub|idx|smi|sup|txt|dlsubc)")) continue;
        b.ten = n.isEmpty() ? o.optString("movieReleaseName", "Phụ đề " + (i + 1)) : n.replaceFirst("\\.(srt|ass|ssa|vtt)$", "");
        b.fps = o.optInt("fpsMilli") / 1000f;
        cham(b, tenBan, fps);
        r.add(b);
      }
    } catch (JSONException e) { throw new IOException(e); }
    r.sort((x, z) -> x.ngon.equals(z.ngon) ? z.diem - x.diem : x.ngon.equals("vi") ? -1 : 1); // sắp xếp ổn định: ngang điểm thì giữ thứ tự của nguồn
    return r;
  }

  private static final String[][] NGUON = {{"bluray", "blu", "bdrip", "brrip", "bdremux", "bd"}, {"web", "webdl", "webrip", "nf", "amzn", "dsnp", "atvp", "hmax", "netflix"}, {"hdtv", "tv"}, {"dvd", "dvdrip"}, {"cam", "hdcam", "ts", "tc", "telesync"}};

  private static int nguon(Set<String> s) {
    for (int i = NGUON.length - 1; i >= 0; i--) for (String k : NGUON[i]) if (s.contains(k)) return i;
    return -1;
  }

  /** Cùng nhóm phát hành hoặc cùng nguồn (BluRay, WEB) thì lời thoại dễ khớp giờ hơn; khác tốc độ khung thì trôi dần. */
  static void cham(Ban b, String tenBan, float fps) {
    Set<String> p = tu(tenBan), q = tu(b.ten);
    int np = nguon(p), nq = nguon(q);
    java.util.regex.Matcher m = Pattern.compile("-([A-Za-z0-9]{2,15})(?:\\[[^\\]]*\\])?$").matcher(DUOI.matcher(tenBan).replaceFirst(""));
    boolean nhom = m.find() && !THE.matcher(m.group(1)).matches() && q.contains(m.group(1).toLowerCase(Locale.ROOT));
    b.khop = nhom && (np < 0 || nq < 0 || np == nq);
    b.lechFps = b.fps > 0 && fps > 0 && Math.abs(b.fps / fps - 1) > .005f;
    b.diem = (nhom ? 6 : 0) + (np >= 0 && np == nq ? 4 : np >= 0 && nq >= 0 ? -2 : 0) - (nq == 4 && np != 4 ? 4 : 0) - (b.lechFps ? 5 : 0);
    for (String s : new String[] {"extended", "directors", "unrated", "remastered", "imax"}) if (p.contains(s) != q.contains(s)) b.diem -= 1;
  }

  private static Set<String> tu(String s) { return new HashSet<>(Arrays.asList(s.toLowerCase(Locale.ROOT).replace("web-dl", "web").split("[^\\p{L}\\p{N}]+"))); }

  private static String chu(String u) throws IOException { return new String(tai(u), StandardCharsets.UTF_8); }

  static byte[] tai(String u) throws IOException {
    HttpURLConnection h = (HttpURLConnection) new URL(u).openConnection();
    try {
      h.setConnectTimeout(8000);
      h.setReadTimeout(20_000);
      h.setRequestProperty("User-Agent", "Mozilla/5.0");
      if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
      try (InputStream in = h.getInputStream()) { return in.readNBytes(8 << 20); }
    } finally { h.disconnect(); }
  }
}
