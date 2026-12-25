package dev.n3on.tua;
import androidx.media3.common.*;
import androidx.media3.exoplayer.audio.AudioSink;
import java.lang.reflect.*;
import java.util.*;
/** Kéo tua rồi thả: hình chạy ngay từ khung đang thấy, tiếng vào sau, đúng chỗ, không mất đoạn. Dùng loa mô phỏng của ThuGiuSink. */
public class ThuNhay {
  public static void main(String[] z) throws Exception {
    int dem = 0, hong = 0; double lechMax = 0, imMax = 0;
    for (long tre : new long[] {0, 40_000, 90_000, 200_000}) for (double lech : new double[] {1, .999, 1.001}) for (float toc : new float[] {1, .5f, 2})
      for (int kieu : new int[] {0, 1, 2}) for (long xa : new long[] {0, 15_000, 130_000, 400_000, 5_000_000, -3_000_000}) for (int nghi : new int[] {0, 300, 4000}) for (int them : new int[] {0, 25_000}) {
        ThuGiuSink.Loa loa = new ThuGiuSink.Loa(tre, lech); ThuGiuSink.cho = null; ThuGiuSink.pts = 20_010_354; ThuGiuSink.loi = null;
        GiuSink s = new GiuSink((AudioSink) Proxy.newProxyInstance(ThuNhay.class.getClassLoader(), new Class<?>[] {AudioSink.class}, loa), () -> ThuGiuSink.t);
        s.nhat = new NhatHinh();
        s.configure(new Format.Builder().setSampleMimeType("audio/raw").setPcmEncoding(C.ENCODING_PCM_16BIT).setChannelCount(2).setSampleRate(48000).build(), 0, null);
        s.setPlaybackParameters(new PlaybackParameters(toc)); s.play();
        Random r = new Random(5); String loi = null;
        for (int ms = 0; ms < 2000; ) { int b = 5 + r.nextInt(8); ThuGiuSink.t += b * 1_000_000L; ms += b; ThuGiuSink.nap(s, Long.MAX_VALUE); s.getCurrentPositionUs(false); }
        for (int lan = 0; lan <= kieu; lan++) { // kieu: so lan keo noi tiep nhau
          long tu = s.getCurrentPositionUs(false); s.pause();
          long den = tu + xa; boolean giu = xa >= 0 && den < ThuGiuSink.pts && s.conTieng(den);
          if (xa >= 0 && den < ThuGiuSink.pts && lan == 0 && xa <= 130_000 && !giu) loi = "khong giu duoc tieng gan";
          if (!s.nhay(den, giu)) loi = "khong nhay duoc";
          if (!giu) { ThuGiuSink.cho = null; ThuGiuSink.pts = Math.max(0, (den - 20_010_354) / 21_333 * 21_333 + 20_010_354); }
          s.nhat.hinh(den + them, 0, 0); // khung dau tien tu cho moi
          for (int ms = 0; ms < nghi; ms += 10) { ThuGiuSink.t += 10_000_000L; ThuGiuSink.nap(s, Long.MAX_VALUE); if (s.getCurrentPositionUs(false) != den) loi = "dung ma chay"; if (!s.hasPendingData()) loi = "khong san sang"; }
          s.play();
          long dau = s.getCurrentPositionUs(false), t0 = ThuGiuSink.t, truoc = dau; if (Math.abs(dau - den - them) > 1) loi = "bat dau lech " + (dau - den - them);
          double im = 0;
          int dai = lan == kieu ? 6000 : 700;
          for (int ms = 0; ms < dai; ) {
            int b = 5 + r.nextInt(8); ThuGiuSink.t += b * 1_000_000L; ms += b; ThuGiuSink.nap(s, Long.MAX_VALUE);
            long v = s.getCurrentPositionUs(false); lechMax = Math.max(lechMax, Math.abs(v - truoc - b * 1000 * toc) / Math.max(1, toc)); truoc = v;
            if (Math.abs(v - truoc) > 8000) loi = "nhay hinh"; if (!s.hasPendingData()) loi = "het tieng"; if (!loa.keu()) im += b;
          }
          imMax = Math.max(imMax, im - tre / 1000.0);
          if (lan == kieu && Math.abs(loa.vt() - truoc) > 6000) loi = "tieng lech hinh " + (loa.vt() - truoc) / 1000.0 + " ms";
        }
        dem++;
        if (ThuGiuSink.loi != null) loi = ThuGiuSink.loi;
        if (loi != null && hong++ < 12) System.out.printf("HONG tre %d lech %.3f x%.1f lan %d xa %d nghi %d them %d: %s%n", tre / 1000, lech, toc, kieu + 1, xa / 1000, nghi, them, loi);
      }
    System.out.printf("KEO THA: %d truong hop, hong %d, hinh lech nhieu nhat %.1f ms, tieng vao sau do tre cua loa nhieu nhat %.0f ms%n", dem, hong, lechMax / 1000, imMax);
  }
}
