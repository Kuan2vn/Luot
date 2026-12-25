package dev.n3on.tua;
import java.io.*; import java.nio.*; import java.nio.file.*; import java.util.*;
/** args: h264|h265 lop, tep annexb, tep ffprobe ghi tung khung (pos,size): in ra chi so cac khung phu. */
public class ThuKhungPhu {
  public static void main(String[] a) throws Exception {
    byte[] d = Files.readAllBytes(Path.of(a[2])); int k = a[0].equals("h264") ? 1 : 2, lop = Integer.parseInt(a[1]), i = 0, phu = 0; StringBuilder s = new StringBuilder();
    for (String l : Files.readAllLines(Path.of(a[3]))) { String[] x = l.split(","); int cu = Integer.parseInt(x[0]), dai = Integer.parseInt(x[1]);
      ByteBuffer b = ByteBuffer.wrap(d, cu, dai); if (KhungPhu.la(b, k, lop)) { phu++; s.append(i).append('\n'); } i++; }
    Files.writeString(Path.of(a[4]), s); System.out.println(a[0] + ": " + phu + " / " + i + " khung phu");
  }
}
