package dev.n3on.tua;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/** Chạm thông báo: đưa đúng màn hình đang phát (có thể nằm trong tác vụ của Jellyfin) lên trước. */
public final class VeActivity extends Activity {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    PhatActivity a = PhatActivity.hienTai;
    if (a != null) a.startActivity(new Intent(a, PhatActivity.class)
        .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    else startActivity(new Intent(this, MainActivity.class));
    finish();
  }
}
