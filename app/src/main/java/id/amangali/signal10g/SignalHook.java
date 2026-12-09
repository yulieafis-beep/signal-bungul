package id.amangali.signal10g;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.TrafficStats;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/* JADX INFO: loaded from: classes.dex */
public class SignalHook implements IXposedHookLoadPackage {
    public static final String ACTION_UPDATE_CONFIG = "id.amangali.signalbungul.ACTION_UPDATE_CONFIG";
    public static final String KEY_COLOR = "custom_signal_color";
    public static final String KEY_HIDE_VOLTE = "hide_volte_icon";
    public static final String KEY_LABEL = "custom_signal_text";
    public static final String KEY_NET_ENABLE = "net_speed_enable";
    public static final String KEY_NET_HIDE_IDLE = "net_speed_hide_idle";
    public static final String KEY_NET_MODE = "net_speed_mode";
    public static final String KEY_NET_SIZE = "net_speed_size";
    public static final String KEY_NET_UNIT = "net_speed_unit";
    public static final String KEY_SIZE = "custom_signal_size";
    public static final String KEY_STYLE = "custom_signal_style";
    public static final String PKG_NAME = "id.amangali.signalbungul";
    public static final String PREFS_NAME = "signal_prefs";
    private static boolean receiverRegistered = false;
    private static Handler speedHandler;
    private static XSharedPreferences xPrefs;
    private static final List<WeakReference<ImageView>> trackedSignalImages = new ArrayList();
    private static final List<WeakReference<TextView>> trackedSignalTexts = new ArrayList();
    private static final List<WeakReference<ImageView>> trackedVolteImages = new ArrayList();
    private static final List<WeakReference<TextView>> trackedNetSpeedViews = new ArrayList();
    private static WeakReference<TextView> clockViewRef = null;
    private static long lastRxBytes = -1;
    private static long lastTxBytes = -1;
    private static long lastTimestamp = 0;

    private static void ensurePrefs() {
        if (xPrefs == null) {
            XSharedPreferences xSharedPreferences = new XSharedPreferences(PKG_NAME, PREFS_NAME);
        if (!xSharedPreferences.getFile().canRead()) {
            java.io.File directFile = new java.io.File("/data/data/" + PKG_NAME + "/shared_prefs/" + PREFS_NAME + ".xml");
            if (directFile.exists()) {
                xSharedPreferences = new XSharedPreferences(directFile);
            }
        }
        xSharedPreferences.makeWorldReadable();
        xSharedPreferences.reload();
            xPrefs = xSharedPreferences;
            xSharedPreferences.makeWorldReadable();
        }
        xPrefs.reload();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String getCustomLabel() {
        try {
            ensurePrefs();
            String string = xPrefs.getString(KEY_LABEL, "10G");
            return (string == null || string.trim().isEmpty()) ? "10G" : string.trim();
        } catch (Throwable unused) {
            return "10G";
        }
    }

    private static float getCustomSizeScale() {
        try {
            ensurePrefs();
            return Math.max(50, Math.min(160, xPrefs.getInt(KEY_SIZE, 105))) / 100.0f;
        } catch (Throwable unused) {
            return 1.05f;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int getCustomColor() {
        try {
            ensurePrefs();
            String string = xPrefs.getString(KEY_COLOR, "#FFFFFF");
            if (string != null && !string.trim().isEmpty()) {
                return Color.parseColor(string.trim().startsWith("#") ? string.trim() : "#" + string.trim());
            }
        } catch (Throwable unused) {
        }
        return -1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Typeface getCustomTypeface() {
        try {
            ensurePrefs();
            int i = 0;
            int i2 = xPrefs.getInt(KEY_STYLE, 0);
            if (i2 != 1) {
                i = i2 == 2 ? 3 : 1;
            }
            return Typeface.create("sans-serif-condensed", i);
        } catch (Throwable unused) {
            return Typeface.create("sans-serif-condensed", 1);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isHideVolte() {
        try {
            ensurePrefs();
            return xPrefs.getBoolean(KEY_HIDE_VOLTE, false);
        } catch (Throwable unused) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isNetSpeedEnabled() {
        try {
            ensurePrefs();
            return xPrefs.getBoolean(KEY_NET_ENABLE, true);
        } catch (Throwable unused) {
            return true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int getNetSpeedMode() {
        try {
            ensurePrefs();
            return xPrefs.getInt(KEY_NET_MODE, 1);
        } catch (Throwable unused) {
            return 1;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int getNetSpeedUnit() {
        try {
            ensurePrefs();
            return xPrefs.getInt(KEY_NET_UNIT, 0);
        } catch (Throwable unused) {
            return 0;
        }
    }

    private static float getNetSpeedTextSizeSp() {
        try {
            ensurePrefs();
            return Math.max(7, Math.min(18, xPrefs.getInt(KEY_NET_SIZE, getNetSpeedMode() == 0 ? 12 : 9)));
        } catch (Throwable unused) {
            return 9.0f;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isNetSpeedHideIdle() {
        try {
            ensurePrefs();
            return xPrefs.getBoolean(KEY_NET_HIDE_IDLE, false);
        } catch (Throwable unused) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Drawable createCustomSignalDrawable(int i, int i2) {
        final String customLabel = getCustomLabel();
        float customSizeScale = getCustomSizeScale();
        final int customColor = getCustomColor();
        final Typeface customTypeface = getCustomTypeface();
        if (i2 <= 0) {
            i2 = 42;
        }
        final int i3 = i2;
        final float f = i3 * 0.78f * customSizeScale;
        Paint paint = new Paint(1);
        paint.setTypeface(customTypeface);
        paint.setTextSize(f);
        if (i <= 0) {
            i = 64;
        }
        final int iMax = Math.max(i, ((int) Math.ceil(paint.measureText(customLabel))) + 10);
        return new Drawable() { // from class: id.amangali.signalbungul.SignalHook.1
            private final Paint paint = new Paint(1);

            @Override // android.graphics.drawable.Drawable
            public int getOpacity() {
                return -3;
            }

            @Override // android.graphics.drawable.Drawable
            public void draw(Canvas canvas) {
                this.paint.setColor(customColor);
                this.paint.setTypeface(customTypeface);
                this.paint.setTextAlign(Paint.Align.CENTER);
                this.paint.setTextSize(f);
                Paint.FontMetrics fontMetrics = this.paint.getFontMetrics();
                canvas.drawText(customLabel, iMax / 2.0f, (i3 / 2.0f) - ((fontMetrics.ascent + fontMetrics.descent) / 2.0f), this.paint);
            }

            @Override // android.graphics.drawable.Drawable
            public void setAlpha(int i4) {
                this.paint.setAlpha(i4);
            }

            @Override // android.graphics.drawable.Drawable
            public void setColorFilter(ColorFilter colorFilter) {
                if (customColor == -1) {
                    this.paint.setColorFilter(colorFilter);
                }
            }

            @Override // android.graphics.drawable.Drawable
            public int getIntrinsicWidth() {
                return iMax;
            }

            @Override // android.graphics.drawable.Drawable
            public int getIntrinsicHeight() {
                return i3;
            }
        };
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isVolteIconName(String str) {
        if (str == null) {
            return false;
        }
        String lowerCase = str.toLowerCase();
        return lowerCase.contains("volte") || lowerCase.contains("vowifi") || lowerCase.contains("ims") || lowerCase.contains("hd_voice");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isTargetMobileIconName(String str) {
        if (str == null || isVolteIconName(str)) {
            return false;
        }
        String lowerCase = str.toLowerCase();
        if (lowerCase.contains("4g") || lowerCase.contains("lte")) {
            return lowerCase.contains("mobiledata") || lowerCase.contains("signal") || lowerCase.contains("ic_");
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static <T> void trackView(List<WeakReference<T>> list, T t) {
        Iterator<WeakReference<T>> it = list.iterator();
        while (it.hasNext()) {
            if (it.next().get() == t) {
                return;
            }
        }
        list.add(new WeakReference<>(t));
    }

    private static void applyNetSpeedLayoutStyle(TextView textView) {
        int netSpeedMode = getNetSpeedMode();
        float netSpeedTextSizeSp = getNetSpeedTextSizeSp();
        textView.setSingleLine(netSpeedMode == 0);
        textView.setMaxLines(netSpeedMode != 0 ? 2 : 1);
        textView.setLineSpacing(0.0f, netSpeedMode == 0 ? 1.0f : 0.85f);
        if (netSpeedMode != 0 && netSpeedTextSizeSp > 11.0f) {
            netSpeedTextSizeSp = 9.0f;
        }
        textView.setTextSize(2, netSpeedTextSizeSp);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void refreshAllLiveViews() {
        ensurePrefs();
        String customLabel = getCustomLabel();
        int customColor = getCustomColor();
        Typeface customTypeface = getCustomTypeface();
        boolean zIsHideVolte = isHideVolte();
        boolean zIsNetSpeedEnabled = isNetSpeedEnabled();
        Iterator<WeakReference<ImageView>> it = trackedSignalImages.iterator();
        while (it.hasNext()) {
            ImageView imageView = it.next().get();
            if (imageView == null) {
                it.remove();
            } else {
                imageView.setImageDrawable(createCustomSignalDrawable(68, 42));
                imageView.invalidate();
            }
        }
        Iterator<WeakReference<TextView>> it2 = trackedSignalTexts.iterator();
        while (it2.hasNext()) {
            TextView textView = it2.next().get();
            if (textView == null) {
                it2.remove();
            } else {
                textView.setText(customLabel);
                textView.setTextColor(customColor);
                textView.setTypeface(customTypeface);
                textView.invalidate();
            }
        }
        Iterator<WeakReference<ImageView>> it3 = trackedVolteImages.iterator();
        while (true) {
            if (!it3.hasNext()) {
                break;
            }
            ImageView imageView2 = it3.next().get();
            if (imageView2 == null) {
                it3.remove();
            } else {
                imageView2.setVisibility(zIsHideVolte ? 8 : 0);
            }
        }
        Iterator<WeakReference<TextView>> it4 = trackedNetSpeedViews.iterator();
        while (it4.hasNext()) {
            TextView textView2 = it4.next().get();
            if (textView2 == null) {
                it4.remove();
            } else {
                applyNetSpeedLayoutStyle(textView2);
                textView2.setVisibility(zIsNetSpeedEnabled ? 0 : 8);
                WeakReference<TextView> weakReference = clockViewRef;
                if (weakReference != null && weakReference.get() != null) {
                    textView2.setTextColor(clockViewRef.get().getCurrentTextColor());
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void registerLiveReceiver(Context context) {
        if (receiverRegistered || context == null) {
            return;
        }
        try {
            if (context.getApplicationContext() != null) {
                context = context.getApplicationContext();
            }
            IntentFilter intentFilter = new IntentFilter(ACTION_UPDATE_CONFIG);
            AnonymousClass2 anonymousClass2 = new AnonymousClass2();
            if (Build.VERSION.SDK_INT >= 33) {
                XposedHelpers.callMethod(context, "registerReceiver", new Object[]{anonymousClass2, intentFilter, 2});
            } else {
                context.registerReceiver(anonymousClass2, intentFilter);
            }
            receiverRegistered = true;
        } catch (Throwable unused) {
        }
    }

    /* JADX INFO: renamed from: id.amangali.signalbungul.SignalHook$2, reason: invalid class name */
    static class AnonymousClass2 extends BroadcastReceiver {
        AnonymousClass2() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: id.amangali.signalbungul.SignalHook$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    SignalHook.refreshAllLiveViews();
                }
            });
        }
    }

    private static boolean isValidLeftClock(TextView textView) {
        if (textView == null) {
            return false;
        }
        for (WeakReference<TextView> weakReference : trackedNetSpeedViews) {
            if (weakReference.get() != null && weakReference.get().isAttachedToWindow()) {
                return false;
            }
        }
        for (View view = textView; view != null; view = (View) view.getParent()) {
            int id2 = view.getId();
            if (id2 != -1) {
                try {
                    String lowerCase = view.getResources().getResourceEntryName(id2).toLowerCase();
                    if (lowerCase.contains("qs_") || lowerCase.contains("header") || lowerCase.contains("system_icons") || lowerCase.contains("end_side")) {
                        return false;
                    }
                } catch (Throwable unused) {
                }
            }
            if (!(view.getParent() instanceof View)) {
                break;
            }
        }
        int[] iArr = new int[2];
        textView.getLocationOnScreen(iArr);
        int i = iArr[0];
        return i >= 0 && i < textView.getResources().getDisplayMetrics().widthPixels / 2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void setupNetSpeedView(final TextView textView) {
        if (textView == null) {
            return;
        }
        registerLiveReceiver(textView.getContext());
        textView.post(new Runnable() { // from class: id.amangali.signalbungul.SignalHook$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                SignalHook.lambda$setupNetSpeedView$0(textView);
            }
        });
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r1v11 */
    /* JADX WARN: Type inference failed for: r1v6, types: [android.view.ViewGroup] */
    /* JADX WARN: Type inference failed for: r1v7 */
    /* JADX WARN: Type inference failed for: r2v0 */
    /* JADX WARN: Type inference failed for: r2v1, types: [android.view.View] */
    /* JADX WARN: Type inference failed for: r2v5 */
    static /* synthetic */ void lambda$setupNetSpeedView$0(TextView textView) {
        try {
            if (isValidLeftClock(textView)) {
                clockViewRef = new WeakReference<>(textView);
                View r2 = textView;
                ViewGroup r1 = textView.getParent() instanceof ViewGroup ? (ViewGroup) textView.getParent() : null;
                while (r1 != null && !(r1 instanceof LinearLayout) && (r1.getParent() instanceof ViewGroup)) {
                    r2 = r1;
                    r1 = (ViewGroup) r1.getParent();
                }
                if (r1 != null && r1.findViewWithTag("fisbot69_netspeed") == null) {
                    TextView textView2 = new TextView(textView.getContext());
                    textView2.setTag("fisbot69_netspeed");
                    textView2.setText("0\nkB/s");
                    textView2.setTextColor(textView.getCurrentTextColor());
                    textView2.setTypeface(Typeface.create("sans-serif-condensed", 1));
                    textView2.setGravity(17);
                    int i = 0;
                    textView2.setIncludeFontPadding(false);
                    textView2.setPadding(16, 0, 10, 0);
                    applyNetSpeedLayoutStyle(textView2);
                    if (!isNetSpeedEnabled()) {
                        i = 8;
                    }
                    textView2.setVisibility(i);
                    int iIndexOfChild = r1.indexOfChild(r2);
                    LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -1);
                    layoutParams.gravity = 16;
                    r1.addView(textView2, iIndexOfChild >= 0 ? iIndexOfChild + 1 : r1.getChildCount(), layoutParams);
                    trackView(trackedNetSpeedViews, textView2);
                    startSpeedMonitor();
                }
            }
        } catch (Throwable unused) {
        }
    }

    private static void startSpeedMonitor() {
        if (speedHandler != null) {
            return;
        }
        speedHandler = new Handler(Looper.getMainLooper());
        lastRxBytes = TrafficStats.getTotalRxBytes();
        lastTxBytes = TrafficStats.getTotalTxBytes();
        lastTimestamp = System.currentTimeMillis();
        speedHandler.postDelayed(new Runnable() { // from class: id.amangali.signalbungul.SignalHook.3
            @Override // java.lang.Runnable
            public void run() {
                try {
                    boolean zIsNetSpeedEnabled = SignalHook.isNetSpeedEnabled();
                    boolean zIsNetSpeedHideIdle = SignalHook.isNetSpeedHideIdle();
                    int netSpeedMode = SignalHook.getNetSpeedMode();
                    int netSpeedUnit = SignalHook.getNetSpeedUnit();
                    long jCurrentTimeMillis = System.currentTimeMillis();
                    long totalRxBytes = TrafficStats.getTotalRxBytes();
                    long totalTxBytes = TrafficStats.getTotalTxBytes();
                    long jMax = Math.max(200L, jCurrentTimeMillis - SignalHook.lastTimestamp);
                    long jMax2 = (Math.max(0L, totalRxBytes - SignalHook.lastRxBytes) * 1000) / jMax;
                    long jMax3 = (Math.max(0L, totalTxBytes - SignalHook.lastTxBytes) * 1000) / jMax;
                    long j = jMax2 + jMax3;
                    SignalHook.lastRxBytes = totalRxBytes;
                    SignalHook.lastTxBytes = totalTxBytes;
                    SignalHook.lastTimestamp = jCurrentTimeMillis;
                    String infinitySpeed = SignalHook.formatInfinitySpeed(jMax2, jMax3, j, netSpeedMode, netSpeedUnit);
                    int currentTextColor = (SignalHook.clockViewRef == null || SignalHook.clockViewRef.get() == null) ? -1 : ((TextView) SignalHook.clockViewRef.get()).getCurrentTextColor();
                    Iterator it = SignalHook.trackedNetSpeedViews.iterator();
                    while (it.hasNext()) {
                        TextView textView = (TextView) ((WeakReference) it.next()).get();
                        if (textView == null) {
                            it.remove();
                        } else if (!zIsNetSpeedEnabled || (j == 0 && zIsNetSpeedHideIdle)) {
                            textView.setVisibility(8);
                        } else {
                            textView.setVisibility(0);
                            textView.setText(infinitySpeed);
                            textView.setTextColor(currentTextColor);
                        }
                    }
                } catch (Throwable unused) {
                }
                SignalHook.speedHandler.postDelayed(this, 1000L);
            }
        }, 1000L);
    }

    private static String[] splitValueAndUnit(long j, int i) {
        if (i != 1) {
            if (j < 1024) {
                return new String[]{String.valueOf(j), "B/s"};
            }
            if (j < 1048576) {
                double d = j / 1024.0d;
                String[] strArr = new String[2];
                strArr[0] = String.format(Locale.US, d < 100.0d ? "%.1f" : "%.0f", Double.valueOf(d));
                strArr[1] = "kB/s";
                return strArr;
            }
            return new String[]{String.format(Locale.US, "%.1f", Double.valueOf(j / 1048576.0d)), "MB/s"};
        }
        long j2 = j * 8;
        if (j2 < 1000) {
            return new String[]{String.valueOf(j2), "bps"};
        }
        if (j2 < 1000000) {
            double d2 = j2 / 1000.0d;
            String[] strArr2 = new String[2];
            strArr2[0] = String.format(Locale.US, d2 < 100.0d ? "%.1f" : "%.0f", Double.valueOf(d2));
            strArr2[1] = "kbps";
            return strArr2;
        }
        return new String[]{String.format(Locale.US, "%.1f", Double.valueOf(j2 / 1000000.0d)), "Mbps"};
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String formatInfinitySpeed(long j, long j2, long j3, int i, int i2) {
        StringBuilder sb;
        StringBuilder sbAppend;
        String str;
        if (i == 2) {
            String[] strArrSplitValueAndUnit = splitValueAndUnit(j2, i2);
            String[] strArrSplitValueAndUnit2 = splitValueAndUnit(j, i2);
            return "↑" + strArrSplitValueAndUnit[0] + " " + strArrSplitValueAndUnit[1] + "\n↓" + strArrSplitValueAndUnit2[0] + " " + strArrSplitValueAndUnit2[1];
        }
        String[] strArrSplitValueAndUnit3 = splitValueAndUnit(j3, i2);
        if (i != 1) {
            sb = new StringBuilder();
            sbAppend = sb.append(strArrSplitValueAndUnit3[0]).append(" ");
            str = strArrSplitValueAndUnit3[1];
        } else {
            sb = new StringBuilder();
            sbAppend = sb.append(strArrSplitValueAndUnit3[0]).append("\n");
            str = strArrSplitValueAndUnit3[1];
        }
        return sbAppend.append(str).toString();
    }

    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam loadPackageParam) {
        if ("com.android.systemui".equals(loadPackageParam.packageName)) {
            try {
                XposedHelpers.findAndHookMethod("com.android.systemui.statusbar.policy.UserInfoControllerImpl$3", loadPackageParam.classLoader, "doInBackground", new Object[]{Object[].class, new XC_MethodHook() { // from class: id.amangali.signalbungul.SignalHook.4
                    protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                        try {
                            Context context = (Context) XposedHelpers.getObjectField(XposedHelpers.getSurroundingThis(methodHookParam.thisObject), "mContext");
                            if (context == null || context.checkPermission("android.permission.READ_CONTACTS", Process.myPid(), Process.myUid()) == 0) {
                                return;
                            }
                            methodHookParam.setResult((Object) null);
                        } catch (Throwable unused) {
                        }
                    }
                }});
            } catch (Throwable unused) {
            }
            try {
                XposedHelpers.findAndHookMethod(XposedHelpers.findClass("com.android.systemui.statusbar.policy.Clock", loadPackageParam.classLoader), "onAttachedToWindow", new Object[]{new XC_MethodHook() { // from class: id.amangali.signalbungul.SignalHook.5
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                        try {
                            TextView textView = (TextView) methodHookParam.thisObject;
                            if (textView.getId() == -1 || !"clock".equals(textView.getResources().getResourceEntryName(textView.getId()))) {
                                return;
                            }
                            SignalHook.setupNetSpeedView(textView);
                        } catch (Throwable unused2) {
                        }
                    }
                }});
            } catch (Throwable unused2) {
            }
            try {
                XposedHelpers.findAndHookMethod(Resources.class, "getDrawable", new Object[]{Integer.TYPE, Resources.Theme.class, new XC_MethodHook() { // from class: id.amangali.signalbungul.SignalHook.6
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                        try {
                            int iIntValue = ((Integer) methodHookParam.args[0]).intValue();
                            if (iIntValue != 0 && SignalHook.isTargetMobileIconName(((Resources) methodHookParam.thisObject).getResourceEntryName(iIntValue))) {
                                Drawable drawable = (Drawable) methodHookParam.getResult();
                                methodHookParam.setResult(SignalHook.createCustomSignalDrawable(drawable != null ? drawable.getIntrinsicWidth() : 64, drawable != null ? drawable.getIntrinsicHeight() : 42));
                            }
                        } catch (Throwable unused3) {
                        }
                    }
                }});
            } catch (Throwable unused3) {
            }
            try {
                XposedHelpers.findAndHookMethod(ImageView.class, "setImageResource", new Object[]{Integer.TYPE, new XC_MethodHook() { // from class: id.amangali.signalbungul.SignalHook.7
                    protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                        try {
                            ImageView imageView = (ImageView) methodHookParam.thisObject;
                            SignalHook.registerLiveReceiver(imageView.getContext());
                            int iIntValue = ((Integer) methodHookParam.args[0]).intValue();
                            if (iIntValue == 0) {
                                return;
                            }
                            String resourceEntryName = imageView.getResources().getResourceEntryName(iIntValue);
                            if (SignalHook.isVolteIconName(resourceEntryName)) {
                                SignalHook.trackView(SignalHook.trackedVolteImages, imageView);
                                if (SignalHook.isHideVolte()) {
                                    imageView.setVisibility(8);
                                    return;
                                }
                                return;
                            }
                            if (SignalHook.isTargetMobileIconName(resourceEntryName)) {
                                SignalHook.trackView(SignalHook.trackedSignalImages, imageView);
                                imageView.setImageDrawable(SignalHook.createCustomSignalDrawable(68, 42));
                                methodHookParam.setResult((Object) null);
                            }
                        } catch (Throwable unused4) {
                        }
                    }
                }});
            } catch (Throwable unused4) {
            }
            try {
                XposedHelpers.findAndHookMethod(TextView.class, "setText", new Object[]{CharSequence.class, TextView.BufferType.class, Boolean.TYPE, Integer.TYPE, new XC_MethodHook() { // from class: id.amangali.signalbungul.SignalHook.8
                    protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                        try {
                            CharSequence charSequence = (CharSequence) methodHookParam.args[0];
                            if (charSequence != null) {
                                String strTrim = charSequence.toString().trim();
                                if (strTrim.equals("4G") || strTrim.equals("4G+") || strTrim.equals("LTE") || strTrim.equals("LTE+")) {
                                    TextView textView = (TextView) methodHookParam.thisObject;
                                    SignalHook.registerLiveReceiver(textView.getContext());
                                    SignalHook.trackView(SignalHook.trackedSignalTexts, textView);
                                    methodHookParam.args[0] = SignalHook.getCustomLabel();
                                    textView.setTextColor(SignalHook.getCustomColor());
                                    textView.setTypeface(SignalHook.getCustomTypeface());
                                }
                            }
                        } catch (Throwable unused5) {
                        }
                    }
                }});
            } catch (Throwable unused5) {
            }
        }
    }

    private static String readLivePref(de.robv.android.xposed.XSharedPreferences xPrefs, String key, String defVal) {
        try {
            if (xPrefs != null) {
                xPrefs.reload();
                String v = xPrefs.getString(key, null);
                if (v != null && !v.isEmpty()) return v;
            }
        } catch (Throwable ignored) {}
        try {
            java.io.File f = new java.io.File("/data/local/tmp/signal_bungul_live.properties");
            if (f.exists() && f.canRead()) {
                java.util.Properties p = new java.util.Properties();
                try (java.io.FileInputStream fis = new java.io.FileInputStream(f)) {
                    p.load(fis);
                    String v = p.getProperty(key);
                    if (v != null && !v.isEmpty()) return v;
                }
            }
        } catch (Throwable ignored) {}
        return defVal;
    }

    private static int readLiveInt(de.robv.android.xposed.XSharedPreferences xPrefs, String key, int defVal) {
        try {
            if (xPrefs != null) {
                xPrefs.reload();
                if (xPrefs.contains(key)) return xPrefs.getInt(key, defVal);
            }
        } catch (Throwable ignored) {}
        try {
            java.io.File f = new java.io.File("/data/local/tmp/signal_bungul_live.properties");
            if (f.exists() && f.canRead()) {
                java.util.Properties p = new java.util.Properties();
                try (java.io.FileInputStream fis = new java.io.FileInputStream(f)) {
                    p.load(fis);
                    String v = p.getProperty(key);
                    if (v != null && !v.isEmpty()) return Integer.parseInt(v.trim());
                }
            }
        } catch (Throwable ignored) {}
        return defVal;
    }
}
