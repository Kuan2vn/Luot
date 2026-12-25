package dev.n3on.tua;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.drawable.Icon;
import android.os.IBinder;

/** Giữ cho tiếng chạy tiếp khi rời màn hình, kèm nút điều khiển trên thanh thông báo. */
public final class NenService extends Service {
  @Override public IBinder onBind(Intent i) { return null; }

  @Override public int onStartCommand(Intent i, int f, int id) {
    PhatActivity a = PhatActivity.hienTai;
    String l = i == null ? null : i.getAction();
    if (a == null) { stopSelf(); return START_NOT_STICKY; }
    if ("phat".equals(l)) a.phatDung();
    else if ("truoc".equals(l)) a.truoc();
    else if ("sau".equals(l)) a.sau();
    else if ("tat".equals(l)) { a.tatNen(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); return START_NOT_STICKY; }
    try { startForeground(1, tao(a), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK); }
    catch (IllegalStateException e) { a.matNen(); stopSelf(); } // Android không cho chạy nền lúc này
    return START_NOT_STICKY;
  }

  private Notification.Action nut(int icon, String ten, String lenh) {
    return new Notification.Action.Builder(Icon.createWithResource(this, icon), ten,
        PendingIntent.getService(this, lenh.hashCode(), new Intent(this, NenService.class).setAction(lenh), PendingIntent.FLAG_IMMUTABLE)).build();
  }

  private Notification tao(PhatActivity a) {
    getSystemService(NotificationManager.class).createNotificationChannel(
        new NotificationChannel("nen", "Phát ở nền", NotificationManager.IMPORTANCE_LOW));
    Notification.Builder b = new Notification.Builder(this, "nen").setSmallIcon(R.drawable.i_play)
        .setContentTitle(a.tenChoThongBao()).setOngoing(true).setVisibility(Notification.VISIBILITY_PRIVATE);
    b.setStyle(new Notification.MediaStyle().setMediaSession(a.phien.getSessionToken()).setShowActionsInCompactView(0, 1, 2))
        .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, VeActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE))
        .addAction(nut(R.drawable.i_prev, "Video trước", "truoc"))
        .addAction(nut(a.may.getPlayWhenReady() ? R.drawable.i_pause : R.drawable.i_play, "Phát / dừng", "phat"))
        .addAction(nut(R.drawable.i_next, "Video kế", "sau")).addAction(nut(R.drawable.i_x, "Tắt", "tat"));
    return b.build();
  }
}
