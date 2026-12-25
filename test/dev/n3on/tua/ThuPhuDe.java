package dev.n3on.tua;

import java.io.File;
import java.nio.file.Files;
import java.util.*;

/** Thử đọc .ass, tìm phông (có mạng) và đoán tên phim. java dev.n3on.tua.ThuPhuDe <thư mục tạm trống> <res/font> */
public final class ThuPhuDe {
  static int loi;
  static void bang(String ten, Object a, Object b) { if (!Objects.equals(a, b)) { loi++; System.out.println("LOI " + ten + ": " + a + " khac " + b); } }

  static String uu(byte[] b) {
    StringBuilder s = new StringBuilder();
    int cot = 0;
    for (int i = 0; i < b.length; i += 3) {
      int n = Math.min(3, b.length - i), v = 0;
      for (int k = 0; k < 3; k++) v = v << 8 | (k < n ? b[i + k] & 255 : 0);
      for (int k = 0; k <= n; k++) { s.append((char) ((v >> 18 - 6 * k & 63) + 33)); if (++cot % 80 == 0) s.append('\n'); }
    }
    return s.toString();
  }

  public static void main(String[] a) throws Exception {
    File font = new File(a[1]);
    List<byte[]> san = new ArrayList<>();
    for (String s : new String[] {"chu.ttf", "chu_dam.ttf"}) san.add(Files.readAllBytes(new File(font, s).toPath()));
    PhongTep p = PhongTep.doc(san.get(0));
    System.out.println("phong cua app: " + p.ho + " " + p.ten + " co dau: " + p.co('ữ') + ", chu Nhat: " + p.co('日'));
    String dau = "[Script Info]\nPlayResX: 1920\nPlayResY: 1080\n\n[V4+ Styles]\nFormat: Name, Fontname, Fontsize, PrimaryColour, Bold, Italic\n"
        + "Style: Default,Arial,60,&H00FFFFFF,0,0\nStyle: Bien,@Open Sans Semibold,60,&H00FFFFFF,0,-1\nStyle: Thua,Khong Dung Toi,60,&H0,0,0\n\n";
    String cau = "[Events]\nFormat: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\n"
        + "Dialogue: 0,0:00:01.00,0:00:03.00,Default,,0,0,0,,Chữ thường, có phẩy {\\fnBangers\\b1}Đậm{\\fn} và {\\fnPhong La Khong Co}ngữ\n"
        + "Comment: 0,0:00:01.00,0:00:03.00,Thua,,0,0,0,,{\\fnCung Khong Dung}x\nDialogue: 0,0:00:01.00,0:00:03.00,Bien,,0,0,0,,日本 Tokyo\n";
    AssDoc d = new AssDoc(dau + "[Fonts]\nfontname: x_0.ttf\n" + uu(san.get(0)) + "\n\n" + cau);
    bang("phong dinh trong tep", d.phong.size(), 1);
    bang("giai ma dung", Arrays.equals(d.phong.get(0), san.get(0)), true);
    bang("ten phong", new ArrayList<>(d.dung.keySet()), List.of("arial", "bangers", "phong la khong co", "open sans semibold"));
    bang("dam nghieng", d.dam + "," + d.nghieng, "true,true");
    File tr = new File(a[0], "rieng");
    PhongRieng rieng = new PhongRieng(tr);
    rieng.xoa();
    KhoPhong k = new KhoPhong(new File(a[0]), san, rieng);
    KhoPhong.Bo b = k.tim(d, List.of(), false);
    bang("chua co mang thi bao thieu", b.thieu, true);
    long t = System.nanoTime();
    b = k.tim(d, List.of(), true);
    System.out.println("tai phong " + (System.nanoTime() - t) / 1_000_000 + " ms, " + b.phong.size() + " tep, doi " + b.doi + ", thieu " + b.thieu);
    t = System.nanoTime();
    KhoPhong.Bo b2 = k.tim(d, List.of(), false);
    System.out.println("lan sau, khong mang: " + (System.nanoTime() - t) / 1_000_000 + " ms");
    bang("lan sau giong lan dau", b2.doi + "" + b2.phong.size() + b2.thieu, b.doi + "" + b.phong.size() + "false");
    String v = new String(d.viet(b.doi), "UTF-8");
    for (String s : v.split("\n")) if (s.startsWith("Style") || s.startsWith("Dialogue")) System.out.println("  " + s);
    bang("khong con muc phong", v.contains("[Fonts]"), false);
    // Đủ phông đính kèm thì không đụng gì
    AssDoc e = new AssDoc(dau.replace("Arial", p.ho) + cau.replaceAll("\\\\fn[^\\\\}]*", "").replace("Bien", "Default"));
    KhoPhong.Bo c = k.tim(e, List.of(san.get(0)), false);
    bang("du phong", c.doi.isEmpty() && !c.thieu, true);
    for (String s : new String[] {"Trebuchet MS", "Times New Roman", "Roboto Medium", "Noto Sans", "SVN-Poppins", "Comic Sans MS", "Impact", "MS Gothic", "Verdana", "Be Vietnam Pro", "Gandhi Sans"}) {
      AssDoc x = new AssDoc(dau.replace("Arial", s) + "[Events]\nFormat: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\nDialogue: 0,0:00:01.00,0:00:03.00,Default,,0,0,0,,Những người bạn ở đây ạ\n");
      KhoPhong.Bo y = k.tim(x, List.of(), true);
      System.out.println("  " + s + " -> " + y.doi.getOrDefault(s.toLowerCase(), "dung phong nay") + " (" + y.phong.get(0).length / 1024 + " KB)");
    }
    if (a.length > 2) { // ZIP phông riêng, tên phông cần có trong đó
      long t0 = System.nanoTime();
      int n;
      try (java.io.InputStream in = new java.io.FileInputStream(a[2])) { n = rieng.them(in); }
      System.out.println("phong rieng: " + n + " doc duoc, " + rieng.so() + " luu, " + (System.nanoTime() - t0) / 1_000_000 + " ms");
      int so = rieng.so();
      try (java.io.InputStream in = new java.io.FileInputStream(a[2])) { rieng.them(in); }
      bang("them lai khong trung", rieng.so(), so);
      bang("tep la", rieng.them(new java.io.ByteArrayInputStream("khong phai phong".getBytes())), 0);
      bang("tep rong", rieng.them(new java.io.ByteArrayInputStream(new byte[0])), 0);
      bang("phong le", rieng.them(new java.io.ByteArrayInputStream(san.get(0))), 1);
      AssDoc x = new AssDoc(dau.replace("Arial", a[3]) + "[Events]\nFormat: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\nDialogue: 0,0:00:01.00,0:00:03.00,Default,,0,0,0,,Những người bạn\n");
      t0 = System.nanoTime();
      KhoPhong.Bo y = k.tim(x, List.of(), false);
      System.out.println("tim " + a[3] + ": " + (System.nanoTime() - t0) / 1_000_000 + " ms, " + PhongTep.doc(y.phong.get(0)).ten);
      bang("dung phong rieng, khong can mang", y.doi.isEmpty() && !y.thieu && PhongTep.doc(y.phong.get(0)).ten.contains(a[3].toLowerCase()), true);
      rieng.xoa();
      bang("xoa sach", rieng.so() + "" + rieng.tim(a[3].toLowerCase()).size(), "00");
    }
    bang("ghep mkv", AssDoc.ghep("[Script Info]\n[Events]\nFormat: x", Collections.singletonList(new Object[] {61_230_000L, 3_661_000_000L, "1,Default,,0,0,0,,a, b"})).endsWith("Dialogue: 1,0:01:01.23,1:01:01.00,Default,,0,0,0,,a, b\n"), true);
    bang("ma cu", AssDoc.chu("Vi\u00ea\u0323t".getBytes("windows-1258")).contains("Vi"), true);
    String[][] ten = {
        {"Oppenheimer.2023.1080p.BluRay.x264-AAA.mkv", "Oppenheimer|2023|0|0"}, {"Breaking.Bad.S01E05.720p.WEB-DL.mkv", "Breaking Bad|0|1|5"},
        {"[SubsPlease] Sousou no Frieren - 05 (1080p) [ABCD1234].mkv", "Sousou no Frieren|0|1|5"}, {"Blade Runner 2049 (2017) 2160p.mkv", "Blade Runner 2049|2017|0|0"},
        {"1917.2019.1080p.mp4", "1917|2019|0|0"}, {"2012.1080p.mp4", "2012|0|0|0"}, {"The Office (US) - 3x07 - Branch Closing.avi", "The Office (US)|0|3|7"},
        {"Phim Hay Phần 2 Tập 10.mp4", "Phim Hay|0|2|10"}, {"Arcane · Tập 3 · Ten tap", "Arcane|0|1|3"}, {"Spider-Man - No Way Home 2021.mkv", "Spider-Man - No Way Home|2021|0|0"},
        {"[Judas] Oshi no Ko S2 - 05.mkv", "Oshi no Ko|0|2|5"}, {"Dune Part Two.mkv", "Dune Part Two|0|0|0"}, {"Shogun.2024.S01E02.1080p.WEB.mkv", "Shogun|2024|1|2"}, {"WALL-E.mp4", "WALL-E|0|0|0"}};
    for (String[] x : ten) { TimPhuDe.Y y = TimPhuDe.doan(x[0]); bang(x[0], y.ten + "|" + y.nam + "|" + y.mua + "|" + y.tap, x[1]); }
    TimPhuDe.Ban g = new TimPhuDe.Ban(), w = new TimPhuDe.Ban();
    g.ten = "Oppenheimer.2023.1080p.BluRay.x264-AAA"; w.ten = "Oppenheimer.2023.HDTS.WEB-BBB"; w.fps = 25;
    TimPhuDe.cham(g, ten[0][0], 23.976f); TimPhuDe.cham(w, ten[0][0], 23.976f);
    bang("khop ban", g.khop && !w.khop && w.lechFps && g.diem > w.diem, true);
    System.out.println(loi == 0 ? "DAT" : "HONG " + loi);
  }
}
