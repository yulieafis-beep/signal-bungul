package id.amangali.signal10g;

import android.app.Notification;
import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

public class NotifListenerService extends NotificationListenerService {

    public static NotifListenerService instance;
    public static Runnable onNotifChangedListener;

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        instance = this;
        notifyUI();
    }

    @Override
    public void onListenerDisconnected() {
        super.onListenerDisconnected();
        instance = null;
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        notifyUI();
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        notifyUI();
    }

    private void notifyUI() {
        if (onNotifChangedListener != null) {
            onNotifChangedListener.run();
        }
    }

    public static boolean isPermissionGranted(Context ctx) {
        String pkgName = ctx.getPackageName();
        final String flat = Settings.Secure.getString(ctx.getContentResolver(), "enabled_notification_listeners");
        if (!TextUtils.isEmpty(flat)) {
            final String[] names = flat.split(":");
            for (String name : names) {
                final ComponentName cn = ComponentName.unflattenFromString(name);
                if (cn != null && TextUtils.equals(pkgName, cn.getPackageName())) {
                    return true;
                }
            }
        }
        return false;
    }

    public static List<StatusBarNotification> getCurrentNotifications() {
        List<StatusBarNotification> list = new ArrayList<>();
        if (instance != null) {
            try {
                StatusBarNotification[] active = instance.getActiveNotifications();
                if (active != null) {
                    for (StatusBarNotification sbn : active) {
                        if (sbn != null && sbn.getNotification() != null) {
                            Bundle extras = sbn.getNotification().extras;
                            CharSequence title = extras != null ? extras.getCharSequence(Notification.EXTRA_TITLE) : null;
                            CharSequence text = extras != null ? extras.getCharSequence(Notification.EXTRA_TEXT) : null;
                            if (title != null || text != null) {
                                list.add(sbn);
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return list;
    }
}
