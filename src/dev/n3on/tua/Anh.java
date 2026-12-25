package dev.n3on.tua;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Lưu ảnh chụp khung hình: vào thư viện ảnh, hoặc chỉ giữ riêng trong Tua. */
final class Anh {
  static File thuMuc(Context c) {
    File f = new File(c.getFilesDir(), "anh");
    f.mkdirs();
    return f;
  }

  static void luu(Context c, Bitmap b, boolean rieng) throws IOException {
    String ten = "Luot_" + new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.ROOT).format(new Date()) + ".jpg";
    if (rieng) {
      try (OutputStream o = new FileOutputStream(new File(thuMuc(c), ten))) { b.compress(Bitmap.CompressFormat.JPEG, 95, o); }
      return;
    }
    try (OutputStream o = raThuVien(c, ten)) { b.compress(Bitmap.CompressFormat.JPEG, 95, o); }
  }

  private static OutputStream raThuVien(Context c, String ten) throws IOException {
    ContentValues v = new ContentValues();
    v.put(MediaStore.Images.Media.DISPLAY_NAME, ten);
    v.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
    v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Luot");
    Uri u = c.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
    if (u == null) throw new IOException("khong tao duoc anh");
    return c.getContentResolver().openOutputStream(u);
  }

  static void dua(Context c, File f) throws IOException {
    try (InputStream i = new FileInputStream(f); OutputStream o = raThuVien(c, f.getName())) { android.os.FileUtils.copy(i, o); }
  }
}
