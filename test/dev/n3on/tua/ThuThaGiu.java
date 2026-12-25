package dev.n3on.tua;
import androidx.media3.common.*;
import androidx.media3.exoplayer.audio.AudioSink;
import java.lang.reflect.*;
import java.util.*;
/** Giữ nhanh rồi thả: hình xếp sẵn lên màn hình trước 50 ms như Media3. Đo khoảng đứng hình dài nhất quanh lúc thả, so với một khung ở tốc độ thường. */
public class ThuThaGiu {
  public static void main(String[] z) throws Exception {
    int[] dem2 = new int[2]; double[] thua2 = new double[2], nhay2 = new double[2], lech2 = new double[2], tb = new double[2];
    int dem = 0, hong = 0; double thuaMax = 0, nhayMax = 0, tiengMax = 0;
    for (long tre : new long[] {0, 40_000, 90_000, 200_000}) for (float fps : new float[] {23.976f, 30, 60}) for (float muc : new float[] {1.5f, 2, 4, 6, .5f})
      for (float ve : new float[] {1, 1.5f}) for (boolean tieng : new boolean[] {true, false}) for (int giuMs : new int[] {400, 3000}) for (int chip : new int[] {0, 45, 80}) for (int hat = 0; hat < 3; hat++) {
        if (chip > 0 && chip < fps * Math.max(1, ve) * 1.2) continue; // chip khong du ca toc do thuong
        boolean[] choLui = {true};
        ThuGiuSink.Loa loa = new ThuGiuSink.Loa(tre, 1); ThuGiuSink.cho = null; ThuGiuSink.pts = 1_000_000; ThuGiuSink.loi = null;
        GiuSink s = new GiuSink((AudioSink) Proxy.newProxyInstance(ThuThaGiu.class.getClassLoader(), new Class<?>[] {AudioSink.class}, loa), () -> ThuGiuSink.t);
        s.nhat = new NhatHinh(); s.tieng = tieng;
        s.configure(new Format.Builder().setSampleMimeType("audio/raw").setPcmEncoding(C.ENCODING_PCM_16BIT).setChannelCount(2).setSampleRate(48000).build(), 0, null);
        s.setListener((AudioSink.Listener) Proxy.newProxyInstance(ThuThaGiu.class.getClassLoader(), new Class<?>[] {AudioSink.Listener.class}, (o, m, a) -> { if (m.getName().equals("onPositionDiscontinuity")) choLui[0] = true; return null; }));
        s.setPlaybackParameters(new PlaybackParameters(ve)); s.play(); long chipRanh = ThuGiuSink.t;
        Random r = new Random(hat); double buoc = 1e6 / fps; long k = 0; boolean giu = false, tha = false; float td = ve;
        List<long[]> hinh = new ArrayList<>(); long luc0 = ThuGiuSink.t, lucTha = 0, lui = 0, truoc = -1; int het = 1500 + giuMs + 4000;
        for (int ms = 0; ms < het; ) {
          int b = 6 + r.nextInt(8); ThuGiuSink.t += b * 1_000_000L; ms += b;
          if (!giu && ms >= 1500) { giu = true; s.giu = true; td = muc; s.setPlaybackParameters(new PlaybackParameters(muc)); }
          if (!tha && ms >= 1500 + giuMs) { tha = true; s.giu = false; td = ve; s.setPlaybackParameters(new PlaybackParameters(ve)); lucTha = ThuGiuSink.t; }
          ThuGiuSink.nap(s, Long.MAX_VALUE);
          long v = s.getCurrentPositionUs(false); if (v == AudioSink.CURRENT_POSITION_NOT_SET) continue;
          // nhu MediaCodecAudioRenderer: gio khong lui, tru khi duoc bao
          if (truoc > v) { if (choLui[0]) lui = Math.max(lui, truoc - v); else v = truoc; }
          choLui[0] = false; truoc = v;
          for (;; k++) { // xep moi khung som duoi 50 ms
            double p = 1_000_000 + k * buoc, som = (p - v) / td; if (som > 50_000) break;
            if (chip > 0) { if (chipRanh > ThuGiuSink.t) break; chipRanh = Math.max(chipRanh, ThuGiuSink.t - 40_000_000L) + 1_000_000_000L / chip; }
            if (som < -30_000 && !hinh.isEmpty() && ThuGiuSink.t - hinh.get(hinh.size() - 1)[0] < 30_000_000L) { s.nhat.qua((long) p); continue; }
            long hien = ThuGiuSink.t + Math.max(0, (long) (som * 1000)); if (!hinh.isEmpty()) hien = Math.max(hien, hinh.get(hinh.size() - 1)[0]);
            hinh.add(new long[] {hien, (long) p}); s.nhat.hinh((long) p, hien, 0); s.nhat.qua((long) p);
          }
        }
        double dung = 0, nhay = 0, dungHon = 0;
        for (int i = 1; i < hinh.size(); i++) { long[] x = hinh.get(i - 1), y = hinh.get(i); if (y[0] < lucTha + (chip > 0 ? 25_000_000L : -60_000_000L) || y[0] > lucTha + 1_500_000_000L) continue; dung = Math.max(dung, (y[0] - x[0]) / 1e6); dungHon = Math.max(dungHon, (y[0] - x[0]) / 1e6 - (y[1] - x[1]) / 1e3 / Math.min(ve, muc)); nhay = Math.max(nhay, (y[1] - x[1]) / buoc); }
        double thua = dung - buoc / 1000 / Math.min(ve, muc); thuaMax = Math.max(thuaMax, thua); nhayMax = Math.max(nhayMax, nhay);
        double lech = Math.abs(loa.vt() - truoc) / 1000.0; tiengMax = Math.max(tiengMax, lech); dem++;
        // Chip khong kip thi khung vua giai xong co the da bi bo: tinh phan dung lau hon quang phim giua hai khung.
        if (chip > 0) thua = dungHon;
        boolean h = thua > (chip == 0 ? 12 : 35) || nhay > (chip == 0 ? 1.01 : 5.01) || (chip == 0 && lui > 0) || lech > (chip == 0 ? 8 : 25) || ThuGiuSink.loi != null;
        int l = chip == 0 ? 0 : 1; dem2[l]++; thua2[l] = Math.max(thua2[l], thua); nhay2[l] = Math.max(nhay2[l], nhay); lech2[l] = Math.max(lech2[l], lech); tb[l] += thua;
        if (h && hong++ < 10) System.out.printf("HONG chip %d tre %d %.0f khung x%.1f ve x%.1f tieng %b giu %d: dung %.0f ms (thua %.0f), nhay %.1f khung, lui %d, tieng lech %.1f %s%n", chip, tre / 1000, fps, muc, ve, tieng, giuMs, dung, thua, nhay, lui, lech, ThuGiuSink.loi);
      }
    for (int l = 0; l < 2; l++) System.out.printf("THA GIU, chip %s: %d truong hop, dung thua nhieu nhat %.0f ms (trung binh %.1f), nhay nhieu nhat %.1f khung, tieng lech %.1f ms%n", l == 0 ? "kip" : "khong kip", dem2[l], thua2[l], tb[l] / dem2[l], nhay2[l], lech2[l]);
    System.out.println("THA GIU: " + dem + " truong hop, hong " + hong);
  }
}
