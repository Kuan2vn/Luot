package dev.n3on.tua;
import androidx.media3.common.*;
import androidx.media3.exoplayer.audio.AudioSink;
import java.lang.reflect.*;
import java.nio.*;
import java.util.*;
/** Mô phỏng loa thật: có bộ đệm 250 ms, trễ khởi động, đồng hồ lệch nhẹ. Kiểm tra vị trí hình không nhảy. */
public class ThuGiuSink {
  static long t = 1_000_000_000L; // nano ao
  static String loi;
  static class Loa implements InvocationHandler {
    long dau = -1, napToi, batDau; final long tre; final double lech; ByteBuffer dangDo; Random r = new Random(3);
    PlaybackParameters pp = PlaybackParameters.DEFAULT;
    Loa(long tre, double lech) { this.tre = tre; this.lech = lech; }
    double x() { return (t - batDau) / 1000.0 - tre; }
    boolean chay = true;
    double nghe; long tNghe; boolean doi; // da nghe toi dau (us); het du lieu thi dung lai cho nhu loa that
    long vt() {
      if (!chay) { tNghe = t; return (long) nghe; }
      double tu = Math.max(tNghe / 1000.0, batDau / 1000.0 + tre), dt = t / 1000.0 - tu;
      tNghe = t;
      if (dt > 0) { double m = nghe + dt * lech * pp.speed; doi = m > napToi; nghe = Math.min(napToi, m); }
      return (long) nghe;
    }
    /** Loa that co the bao sai: rung quanh so dung, hoac lech han trong giay dau (Bluetooth). */
    long rung, saiDau; Random rr = new Random(9);
    long bao() { long v = vt(); if (v <= dau) return v; if (rung > 0) v += (long) ((rr.nextDouble() * 2 - 1) * rung); if (x() < 1_000_000) v += saiDau; return Math.max(dau, v); }
    boolean keu() { if (dau < 0 || !chay) return false; vt(); return x() > 0 && !doi; }
    public Object invoke(Object o, Method m, Object[] a) {
      switch (m.getName()) {
        case "getCurrentPositionUs": return dau < 0 ? AudioSink.CURRENT_POSITION_NOT_SET : bao();
        case "handleBuffer": { ByteBuffer b = (ByteBuffer) a[0]; long p = (Long) a[1];
          if (dangDo != null && dangDo != b) loi = "doi bo dem giua chung";
          if (dau < 0) { dau = napToi = p; batDau = tNghe = t; nghe = p; doi = false; }
          if (dangDo == null) {
            if (Math.abs(p - napToi) > 1500) loi = "tieng dut " + (p - napToi) / 1000 + " ms";
            // noi dung phai dung cho: hai byte dau cua moi khung ghi so thu tu khung
            int khung = b.getShort(b.position()) & 0xffff; long can = Math.round(p * 48 / 1000.0) & 0xffff;
            if (Math.abs(khung - can) > 60 && Math.abs(khung - can) < 65476) loi = "sai noi dung " + khung + " / " + can;
          }
          if (napToi - vt() > 250_000 * pp.speed) return false;
          int n = b.remaining(); boolean phan = n > 400 && napToi - vt() > 125_000 * pp.speed && r.nextInt(3) == 0; if (phan) n = n / 8 * 4;
          napToi += Math.round(n / 4 * 1_000_000.0 / 48000); b.position(b.position() + n); dangDo = phan ? b : null; return !phan; }
        case "pause": if (dau >= 0) vt(); chay = false; return null;
        case "play": if (!chay) { chay = true; batDau = tNghe = t; } return null;
        case "flush": dau = -1; dangDo = null; return null;
        case "hasPendingData": return dau >= 0 && napToi > vt();
        case "getPlaybackParameters": return pp;
        case "setPlaybackParameters": if (dau >= 0) loi = "doi toc do khi loa con tieng"; pp = (PlaybackParameters) a[0]; return null;
        case "isEnded": return dau < 0 || napToi <= vt();
        default: return m.getReturnType() == boolean.class ? false : null;
      }
    }
  }
  static ByteBuffer cho; static long pts; static long khungDau; static final long HET_US = 60_000_000;
  static void nap1(AudioSink s) throws Exception {
    if (cho == null) { cho = ByteBuffer.allocate(4096).order(ByteOrder.nativeOrder()); long g = Math.round(pts * 48 / 1000.0); for (int i = 0; i < 1024; i++) cho.putShort(i * 4, (short) (g + i)); }
    if (!s.handleBuffer(cho, pts, 1)) return;
    pts += 21_333; cho = null;
  }
  static void nap(AudioSink s, long het) throws Exception {
    for (int k = 0; k < 400; k++) {
      if (pts >= het) { s.playToEndOfStream(); return; }
      if (cho == null) { cho = ByteBuffer.allocate(4096).order(ByteOrder.nativeOrder()); long g = Math.round(pts * 48 / 1000.0); for (int i = 0; i < 1024; i++) cho.putShort(i * 4, (short) (g + i)); }
      if (!s.handleBuffer(cho, pts, 1)) return;
      if (cho.hasRemaining()) loi = "tra bo dem con du";
      pts += 21_333; cho = null;
    }
  }
  public static void main(String[] z) throws Exception {
    int hong = 0, dem = 0;
    for (float[] m : new float[][] {Dat.moc(.25f, .05f, 2, .1f, 4, .25f, 6), Dat.moc(1, 1, 10, 5, 60, 10, 300, 30, 1200, 60, 3600, 300, 7200), Dat.moc(-60, 5, -10, .5f, -3, .1f, 3, .5f, 10, 5, 60)}) {
      for (int i = 1; i < m.length; i++) if (m[i] <= m[i - 1]) throw new Error("moc sai " + m[i]);
      System.out.println(m.length + " moc: " + m[0] + " .. " + m[m.length - 1]);
    }
    for (long p : new long[] {2, 30, 120, 163, 240}) System.out.println("video " + p + " phut -> keo " + Dat.keoGoiY(p * 60_000) + " giay");
    double imMax = 0, treTiengMax = 0;
    for (boolean tieng : new boolean[] {true, false}) for (boolean hetPhim : new boolean[] {false, true})
    for (long tre : new long[] {0, 40_000, 90_000, 200_000}) for (double lech : new double[] {1, .999, 1.001})
      for (float muc : new float[] {.25f, .5f, 1.5f, 4, 6}) for (int giuMs : new int[] {120, 700, 3000}) for (int doi : new int[] {0, 1, 8}) {
        Loa loa = new Loa(tre, lech); cho = null; pts = 1_000_000; loi = null;
        GiuSink s = new GiuSink((AudioSink) Proxy.newProxyInstance(ThuGiuSink.class.getClassLoader(), new Class<?>[] {AudioSink.class}, loa), () -> t);
        s.tieng = tieng;
        s.configure(new Format.Builder().setSampleMimeType("audio/raw").setPcmEncoding(C.ENCODING_PCM_16BIT).setChannelCount(2).setSampleRate(48000).build(), 0, null);
        s.play();
        // Het phim: nguon tieng can ngay truoc luc bam giu, phan con lai chi nam trong loa va trong bang.
        long het = hetPhim ? 3_150_000 : Long.MAX_VALUE;
        long truoc = -1, lechCuoi = 0; double xau = 0, im = 0, td = 1; boolean treo = false, xong = false, daGiu = false, daTha = false;
        int tong = 2000 + giuMs + 6000, ms = 0, daDoi = 0; Random r = new Random(7);
        while (ms < tong && !xong) {
          int b = 5 + r.nextInt(8); t += b * 1_000_000L; ms += b;
          if (!daGiu && ms >= 2000) { long a = s.getCurrentPositionUs(false); s.giu = true; s.setPlaybackParameters(new PlaybackParameters(muc)); daGiu = true; truoc = s.getCurrentPositionUs(false); xau = Math.max(xau, Math.abs(truoc - a)); td = muc; nap(s, het); continue; }
          if (daGiu && !daTha && daDoi < doi && ms >= 2000 + giuMs / 3 + daDoi * 25) { td = 3 + daDoi * .25; s.setPlaybackParameters(new PlaybackParameters((float) td)); daDoi++; truoc = s.getCurrentPositionUs(false); nap(s, het); continue; }
          if (!daTha && ms >= 2000 + giuMs) { long a = s.getCurrentPositionUs(false); s.giu = false; s.setPlaybackParameters(new PlaybackParameters(1)); daTha = true; long c = s.getCurrentPositionUs(false); if (c != AudioSink.CURRENT_POSITION_NOT_SET && a != AudioSink.CURRENT_POSITION_NOT_SET) xau = Math.max(xau, Math.abs(c - a)); truoc = c; td = 1; nap(s, het); continue; }
          nap(s, het);
          if (pts >= het && s.isEnded()) { xong = true; if (s.getCurrentPositionUs(true) != AudioSink.CURRENT_POSITION_NOT_SET && tieng && s.getCurrentPositionUs(true) < het - 400_000 * Math.max(1, td)) loi = "ket thuc som " + (het - s.getCurrentPositionUs(true)) / 1000; break; }
          long v = s.getCurrentPositionUs(false);
          if (daGiu && truoc >= 0 && !hetPhim) { double e = Math.abs((v - truoc) - b * 1000 * td) / Math.max(1, td); if (e > 8000 && xau <= 8000) System.out.println("  lech tai ms " + ms + " doi " + daDoi + " tha " + daTha + " buoc " + b + " di " + (v - truoc) / 1000.0 + " truoc " + (pts - v) / 1000); xau = Math.max(xau, e); }
          if (daGiu && !s.hasPendingData() && !hetPhim) treo = true;
          if (daGiu && !loa.keu()) im += b;
          truoc = v; if (loa.dau >= 0) lechCuoi = loa.vt() - v;
        }
        dem++;
        if (tieng && !hetPhim) {
          // Im lang cho phep: luc bat dau va luc tha, moi lan do tre cua loa + mo loa; doi toc do them 120 ms.
          double du = im - 2 * tre / 1000.0 - (doi > 0 ? tre / 1000.0 + doi * 25 + 120 : 0); imMax = Math.max(imMax, du);
          if (du > 90) loi = "im them " + du + " ms";
        }
        if (hetPhim && !xong) loi = "khong ket thuc";
        if (xau > 8000 || treo || loi != null || !hetPhim && Math.abs(lechCuoi) > 5000) { if (hong++ < 15) System.out.printf("HONG tieng %b het %b tre %d lech %.3f x%.2f giu %d doi %d: sai %.1f ms treo %b loa-hinh %.1f ms %s%n", tieng, hetPhim, tre / 1000, lech, muc, giuMs, doi, xau / 1000, treo, lechCuoi / 1e3, loi); }
        max = Math.max(max, xau);
      }
    // May giai ma cham: moi vong 45 ms chi giai ma duoc 5 goi (2,4 lan toc do that).
    for (long tre : new long[] {0, 90_000, 200_000}) for (float muc : new float[] {4, 6}) for (int doi : new int[] {0, 4}) {
      Loa loa = new Loa(tre, 1); cho = null; pts = 1_000_000; loi = null;
      GiuSink s = new GiuSink((AudioSink) Proxy.newProxyInstance(ThuGiuSink.class.getClassLoader(), new Class<?>[] {AudioSink.class}, loa), () -> t);
      s.configure(new Format.Builder().setSampleMimeType("audio/raw").setPcmEncoding(C.ENCODING_PCM_16BIT).setChannelCount(2).setSampleRate(48000).build(), 0, null);
      s.play();
      int ms = 0, daDoi = 0; long truoc = 0, dau = 0, imCuoi = 0, imTha = 0; double nguoc = 0; boolean g = false, tha = false;
      while (ms < 12000) {
        for (int k = 0; k < 9; k++) { // nghe thu 5 ms mot lan giua hai vong phat
          t += 5_000_000L; ms += 5;
          if (ms > 5000 && ms < 8000 && !loa.keu()) imCuoi += 5;
          if (ms > 9000 && !loa.keu()) imTha += 5;
        }
        if (!g && ms >= 2000) { s.giu = true; s.setPlaybackParameters(new PlaybackParameters(muc)); g = true; }
        if (g && daDoi < doi && ms >= 3000 + daDoi * 45) s.setPlaybackParameters(new PlaybackParameters(muc - .25f * ++daDoi));
        if (!tha && ms >= 8000) { s.giu = false; s.setPlaybackParameters(new PlaybackParameters(1)); tha = true; }
        for (int k = 0; k < 5; k++) { long p0 = pts; nap1(s); if (pts == p0) break; }
        long v = s.getCurrentPositionUs(false);
        if (v < truoc) nguoc = Math.max(nguoc, truoc - v);
        truoc = v; if (dau == 0 && ms >= 5000) dau = v;
        if (ms >= 7950 && ms < 7995) System.out.printf("may cham: tre %d x%.0f doi %d: chay that x%.2f, im khi giu %d ms/3 s, ", tre / 1000, muc, doi, (v - dau) / 1000.0 / (ms - 5000), imCuoi);
      }
      dem++;
      boolean h = nguoc > 0 || loi != null || imCuoi > 3000 * (1 - 2.3 / muc) + 200 || imTha > 0; if (h) hong++;
      System.out.printf("im sau khi tha %d ms %s%s%n", imTha, h ? "HONG " : "", loi == null ? "" : loi);
    }
    System.out.printf("%d truong hop, hong %d, hinh lech nhieu nhat %.1f ms, tieng im them nhieu nhat %.0f ms%n", dem, hong, max / 1000, imMax);
  }
  static double max;
}
