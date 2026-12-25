package dev.n3on.tua;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tìm đủ phông cho một phụ đề .ass. Thứ tự: phông đính kèm, phông người dùng tự thêm, phông đã tải trước đây, Google Fonts theo đúng tên,
 * rồi phông thay thế có bề ngang chữ gần nhất (Arial thành Arimo...). Chỉ tên phông được gửi đi.
 */
final class KhoPhong {
  static final class Bo {
    final Map<String, String> doi = new HashMap<>();
    final List<byte[]> phong = new ArrayList<>();
    /** Còn phông phải lên mạng mới có. */
    boolean thieu;
  }

  private static final Map<String, String> THAY = new HashMap<>();
  static {
    for (String s : ("arial,helvetica,helvetica neue,arial unicode ms,liberation sans,microsoft sans serif,ms sans serif=Arimo|times new roman,times,liberation serif=Tinos"
        + "|courier new,courier,liberation mono=Cousine|calibri=Carlito|cambria=Caladea|georgia=Gelasio|comic sans ms,comic sans=Comic Neue,Patrick Hand|trebuchet ms=Fira Sans"
        + "|verdana,tahoma,segoe ui,lucida sans unicode,lucida grande=Noto Sans|impact=Anton|arial narrow=Archivo Narrow|franklin gothic medium=Libre Franklin"
        + "|garamond,palatino linotype,book antiqua=EB Garamond|century gothic=Questrial|consolas=Inconsolata|gandhi sans=Noto Sans"
        + "|ms gothic,ms pgothic,ms ui gothic,meiryo,yu gothic,hiragino sans=Noto Sans JP|ms mincho,ms pmincho,yu mincho=Noto Serif JP"
        + "|simsun,simhei,microsoft yahei,dengxian=Noto Sans SC|microsoft jhenghei,pmingliu=Noto Sans TC|malgun gothic,gulim,dotum,batang=Noto Sans KR").split("\\|"))
      for (String k : s.substring(0, s.indexOf('=')).split(",")) THAY.put(k, s.substring(s.indexOf('=') + 1));
  }
  private static final Object[][] DO_DAM = {{"extra ?light|ultra ?light", 200}, {"thin", 100}, {"light", 300}, {"medium", 500}, {"semi ?bold|demi ?bold|demi", 600},
      {"extra ?bold|ultra ?bold", 800}, {"black|heavy", 900}, {"bold", 700}, {"regular|book|roman", 400}};
  private static final Pattern NGUON = Pattern.compile("font-style:\\s*(\\w+);\\s*font-weight:\\s*(\\d+);[^}]*?url\\((https://fonts\\.gstatic\\.com/s/[^)]+)\\)");
  private static final long QUEN = 30L * 24 * 3600 * 1000;

  private final File cho;
  private final List<byte[]> sanCo;
  private final PhongRieng rieng;

  /** sanCo: phông đi kèm app, dùng khi không có mạng. */
  KhoPhong(File cho, List<byte[]> sanCo, PhongRieng rieng) { this.cho = cho; this.sanCo = sanCo; this.rieng = rieng; cho.mkdirs(); }

  Bo tim(AssDoc d, List<byte[]> kem, boolean mang) {
    Bo r = new Bo();
    List<PhongTep> co = new ArrayList<>();
    for (List<byte[]> l : List.of(d.phong, kem)) for (byte[] b : l) { PhongTep p = PhongTep.doc(b); if (p != null) co.add(p); }
    Set<byte[]> lay = new LinkedHashSet<>();
    for (Map.Entry<String, Set<Integer>> e : d.dung.entrySet()) {
      boolean xong = false;
      for (PhongTep p : co) if (p.ten.contains(e.getKey())) { lay.add(p.b); xong = true; }
      if (!xong) for (byte[] b : rieng.tim(e.getKey())) { lay.add(b); xong = true; }
      if (xong) continue;
      List<PhongTep> t = null;
      boolean hetCach = true;
      try { t = timTen(e.getKey(), e.getValue(), d.dam, d.nghieng, mang); } catch (IOException x) { hetCach = false; }
      if (t == null) { if (!mang || !hetCach) r.thieu = true; r.doi.put(e.getKey(), PhongTep.doc(sanCo.get(0)).ho); continue; }
      if (!t.get(0).ten.contains(e.getKey())) r.doi.put(e.getKey(), t.get(0).ho);
      for (PhongTep p : t) lay.add(p.b);
    }
    lay.addAll(sanCo);
    r.phong.addAll(lay);
    return r;
  }

  /** Các họ phông nên thử, kèm độ đậm: {"Open Sans", 600}. */
  static List<Object[]> ungVien(String ten) {
    List<Object[]> r = new ArrayList<>();
    String goc = ten.trim();
    r.add(new Object[] {goc, 400});
    for (Object[] k : DO_DAM) {
      Matcher m = Pattern.compile("[ -]+(?:" + k[0] + ")$").matcher(goc);
      if (m.find() && m.start() > 0) { goc = goc.substring(0, m.start()); r.add(new Object[] {goc, k[1]}); break; }
    }
    String viet = goc.replaceFirst("^(?:svn|utm|uvn|icielvn|iciel|1ftv)[ -]+", ""); // bản Việt hoá thường thêm tên nhóm ở đầu
    if (!viet.equals(goc)) r.add(new Object[] {viet, 400});
    for (String s : THAY.getOrDefault(goc, goc.matches(".*(mono|console|courier).*") ? "Cousine" : goc.matches(".*(serif|times|roman|garamond).*") && !goc.contains("sans") ? "Tinos" : "").split(","))
      if (!s.isEmpty()) r.add(new Object[] {s, 400});
    r.add(new Object[] {"Arimo", 400});
    return r;
  }

  private List<PhongTep> timTen(String ten, Set<Integer> chu, boolean dam, boolean nghieng, boolean mang) throws IOException {
    for (Object[] u : ungVien(ten)) {
      List<PhongTep> t = lay((String) u[0], (Integer) u[1], dam, nghieng, mang);
      if (t == null) return null; // chưa từng hỏi mà không được lên mạng
      if (!t.isEmpty() && duChu(t.get(0), chu)) return t;
    }
    return null;
  }

  /** Phông không có dấu tiếng Việt thì chữ sẽ lẫn hai kiểu, thà dùng phông khác. Chữ Hán, Nhật, Hàn thì máy tự bù được. */
  static boolean duChu(PhongTep p, Set<Integer> chu) {
    for (int c : chu) if (c < 0x2000 && !p.co(c)) return false;
    return true;
  }

  /** Rỗng: Google Fonts không có họ này. null: chưa biết và không được lên mạng. */
  private List<PhongTep> lay(String ho, int dam, boolean canDam, boolean canNghieng, boolean mang) throws IOException {
    String ma = ho.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", "-");
    if (ma.length() > 80 || ho.matches(".*[\\p{Cntrl}/|:&].*")) return List.of();
    File khong = new File(cho, ma + ".khong");
    if (khong.exists() && System.currentTimeMillis() - khong.lastModified() < QUEN) return List.of();
    List<String> can = new ArrayList<>(List.of(dam + ""));
    if (canDam && dam == 400) can.add("700");
    if (canNghieng) for (String s : new ArrayList<>(can)) can.add(s + "i");
    List<PhongTep> r = new ArrayList<>();
    List<String> thieu = new ArrayList<>();
    for (String s : can) {
      File f = new File(cho, ma + "-" + s + ".ttf");
      if (!f.exists()) { thieu.add(s); continue; }
      PhongTep p = f.length() == 0 ? null : PhongTep.doc(Files.readAllBytes(f.toPath())); // 0 byte: họ này không có kiểu đó
      if (p != null) r.add(p);
    }
    if (thieu.isEmpty()) return r;
    if (!mang) return null;
    byte[] css = tai("https://fonts.googleapis.com/css?family=" + URLEncoder.encode(viet(ho), "UTF-8") + ":" + String.join(",", can) + "&subset=vietnamese,latin-ext");
    Map<String, String> duong = new HashMap<>();
    if (css != null) { Matcher m = NGUON.matcher(new String(css, "UTF-8")); while (m.find()) duong.putIfAbsent(m.group(2) + (m.group(1).equals("italic") ? "i" : ""), m.group(3)); }
    if (duong.isEmpty()) { Files.write(khong.toPath(), new byte[0]); return List.of(); }
    if (!duong.containsKey(can.get(0))) duong.put(can.get(0), duong.values().iterator().next());
    r.clear();
    for (String s : can) {
      byte[] b = duong.containsKey(s) ? tai(duong.get(s)) : new byte[0];
      PhongTep p = b == null ? null : PhongTep.doc(b);
      File tam = new File(cho, ma + "-" + s + ".tam" + Thread.currentThread().getId());
      Files.write(tam.toPath(), p == null ? new byte[0] : b);
      tam.renameTo(new File(cho, ma + "-" + s + ".ttf"));
      if (p != null) r.add(p);
    }
    return r;
  }

  /** Google Fonts phân biệt chữ hoa: "open sans" phải thành "Open Sans". */
  private static String viet(String s) {
    if (!s.equals(s.toLowerCase(Locale.ROOT))) return s;
    StringBuilder b = new StringBuilder();
    for (String t : s.split(" +")) if (!t.isEmpty()) b.append(b.length() > 0 ? " " : "").append(t.matches("jp|kr|sc|tc|hk|pt|eb|ibm|dm|ms|vt323") ? t.toUpperCase(Locale.ROOT) : Character.toUpperCase(t.charAt(0)) + t.substring(1));
    return b.toString();
  }

  /** null nếu máy chủ nói không có. */
  private static byte[] tai(String u) throws IOException {
    HttpURLConnection h = (HttpURLConnection) new URL(u).openConnection();
    try {
      h.setConnectTimeout(6000);
      h.setReadTimeout(15_000);
      h.setRequestProperty("User-Agent", "Mozilla/4.0"); // tên này thì được trả về TTF
      int ma = h.getResponseCode();
      if (ma >= 400 && ma < 500 && ma != 408 && ma != 429) return null;
      if (ma != 200) throw new IOException("HTTP " + ma);
      try (InputStream in = h.getInputStream()) {
        byte[] b = in.readNBytes(24 << 20);
        return b;
      }
    } finally { h.disconnect(); }
  }
}
