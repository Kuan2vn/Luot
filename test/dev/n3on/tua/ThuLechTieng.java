package dev.n3on.tua;
import androidx.media3.common.*;
import androidx.media3.exoplayer.audio.AudioSink;
import java.lang.reflect.*;
import java.util.*;
/** Sau khi tua, hoặc thả tay sau khi giữ: tiếng lệch hình nhiều nhất bao nhiêu, và lệch quá 45 ms trong bao lâu, tuỳ độ trễ của loa. */
public class ThuLechTieng {
  public static void main(String[] z) throws Exception {
    boolean hong = false;
    for (long[] bao : new long[][] {{0, 0}, {8_000, 0}, {0, 80_000}, {0, -80_000}, {8_000, -150_000}}) for (long tre : bao[0] + Math.abs(bao[1]) == 0 ? new long[] {0, 30_000, 90_000, 200_000, 300_000} : new long[] {90_000, 200_000}) for (int kieu = 0; kieu < 3; kieu++) {
      double[] xau = new double[5], lau = new double[5]; double nhay = 0;
      for (int hat = 0; hat < 20; hat++) {
        ThuGiuSink.Loa loa = new ThuGiuSink.Loa(tre, 1); loa.rung = bao[0]; loa.saiDau = bao[1]; ThuGiuSink.cho = null; ThuGiuSink.pts = 20_010_354; ThuGiuSink.loi = null;
        GiuSink s = new GiuSink((AudioSink) Proxy.newProxyInstance(ThuLechTieng.class.getClassLoader(), new Class<?>[] {AudioSink.class}, loa), () -> ThuGiuSink.t);
        s.configure(new Format.Builder().setSampleMimeType("audio/raw").setPcmEncoding(C.ENCODING_PCM_16BIT).setChannelCount(2).setSampleRate(48000).build(), 0, null);
        s.setPlaybackParameters(new PlaybackParameters(1)); s.play();
        Random r = new Random(hat); chay(s, loa, r, 2000, null, null, 0);
        for (int lan = 0; lan < 5; lan++) {
          if (kieu < 2) {
            s.pause(); long den = s.getCurrentPositionUs(false) + 700_000; ThuGiuSink.cho = null;
            if (!s.nhay(den, false)) throw new Error(); ThuGiuSink.pts = (den - 20_010_354) / 21_333 * 21_333 + 20_010_354;
            if (kieu == 1) for (int i = 0; i < 40; i++) { ThuGiuSink.t += 10_000_000L; ThuGiuSink.nap(s, Long.MAX_VALUE); s.getCurrentPositionUs(false); } // dung tay roi moi tha
            s.play();
          } else {
            s.giu = true; s.setPlaybackParameters(new PlaybackParameters(4)); chay(s, loa, r, 900, null, null, 0);
            s.giu = false; s.setPlaybackParameters(new PlaybackParameters(1));
          }
          nhay = Math.max(nhay, chay(s, loa, r, 9000, xau, lau, lan));
        }
        if (ThuGiuSink.loi != null) { System.out.println("LOI " + ThuGiuSink.loi); hong = true; }
      }
      System.out.printf("bao rung %d sai dau %4d | loa tre %3d ms, %-14s: lech nhieu nhat lan 1..5 =", bao[0] / 1000, bao[1] / 1000, tre / 1000, new String[] {"keo roi tha", "keo, dung, tha", "tha sau x4"}[kieu]);
      for (double x : xau) System.out.printf(" %4.0f", x); System.out.print(" ms | qua 45 ms trong"); for (double x : lau) System.out.printf(" %4.0f", x); System.out.printf(" ms | hinh nhay %.1f ms%n", nhay);
      if (xau[4] > (bao[1] == 0 ? 45 : 60) || nhay > 8 + 2 * bao[0] / 1000) hong = true;
    }
    System.out.println(hong ? "LECH TIENG: HONG" : "LECH TIENG: dat");
  }
  static double chay(GiuSink s, ThuGiuSink.Loa loa, Random r, int dai, double[] xau, double[] lau, int lan) throws Exception {
    double qua = 0, nhay = 0; long truoc = AudioSink.CURRENT_POSITION_NOT_SET; float td = s.getPlaybackParameters().speed;
    for (int ms = 0; ms < dai; ) {
      int b = 5 + r.nextInt(8); ThuGiuSink.t += b * 1_000_000L; ms += b; ThuGiuSink.nap(s, Long.MAX_VALUE); long v = s.getCurrentPositionUs(false);
      if (v == AudioSink.CURRENT_POSITION_NOT_SET) continue;
      if (truoc != AudioSink.CURRENT_POSITION_NOT_SET) nhay = Math.max(nhay, Math.abs(v - truoc - b * 1000 * td) / 1000); truoc = v;
      if (xau != null && loa.keu()) { double l = Math.abs(loa.vt() - v) / 1000.0; xau[lan] = Math.max(xau[lan], l); if (l > 45) qua += b; }
    }
    if (lau != null) lau[lan] = Math.max(lau[lan], qua);
    return nhay;
  }
}
