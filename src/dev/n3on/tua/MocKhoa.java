package dev.n3on.tua;

import android.net.Uri;
import androidx.media3.extractor.DefaultExtractorsFactory;
import androidx.media3.extractor.Extractor;
import androidx.media3.extractor.ExtractorOutput;
import androidx.media3.extractor.ExtractorsFactory;
import androidx.media3.extractor.ForwardingExtractor;
import androidx.media3.extractor.ForwardingExtractorOutput;
import androidx.media3.extractor.SeekMap;
import androidx.media3.extractor.text.SubtitleParser;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Giữ lại bảng khung khoá mà Media3 đọc được từ video, để khi kéo nhanh biết khung nào hiện ra được ngay. */
final class MocKhoa implements ExtractorsFactory {
  private final DefaultExtractorsFactory goc = new DefaultExtractorsFactory();
  private final Map<Uri, SeekMap> bang = new ConcurrentHashMap<>();

  SeekMap cua(Uri u) { SeekMap s = bang.get(u); return s == null || !s.isSeekable() || s.isEstimated() ? null : s; }
  void xoa() { bang.clear(); }

  @SuppressWarnings("deprecation")
  @Override public ExtractorsFactory experimentalSetTextTrackTranscodingEnabled(boolean b) { goc.experimentalSetTextTrackTranscodingEnabled(b); return this; }
  @Override public ExtractorsFactory setSubtitleParserFactory(SubtitleParser.Factory f) { goc.setSubtitleParserFactory(f); return this; }
  @Override public ExtractorsFactory experimentalSetCodecsToParseWithinGopSampleDependencies(int c) { goc.experimentalSetCodecsToParseWithinGopSampleDependencies(c); return this; }
  @Override public Extractor[] createExtractors() { return goc.createExtractors(); }

  @Override public Extractor[] createExtractors(Uri u, Map<String, List<String>> h) {
    Extractor[] e = goc.createExtractors(u, h);
    for (int i = 0; i < e.length; i++) e[i] = new ForwardingExtractor(e[i]) {
      @Override public void init(ExtractorOutput o) {
        super.init(new ForwardingExtractorOutput(o) {
          @Override public void seekMap(SeekMap s) { bang.put(u, s); super.seekMap(s); }
        });
      }
    };
    return e;
  }
}
