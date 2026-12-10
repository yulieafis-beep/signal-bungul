package id.amangali.signal10g;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Notification;
import android.app.PendingIntent;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.LocationManager;
import android.media.AudioManager;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import android.text.InputType;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TouchWizShadeHelper {

    public static final int REQ_PICK_BANNER = 9101;
    public static final int REQ_PICK_PP = 9102;
    private static final String PREFS_FB = "fb_profile_card_prefs";

    private final Activity activity;
    private FrameLayout shadeOverlay;
    private LinearLayout shadePanel;
    private View dimView;
    private ImageView ivBanner;
    private ImageView ivProfilePic;
    private LinearLayout notifContainer;
    private View[] pageViews = new View[5];
    private WebView tabWebView;
    private boolean webPageLoaded = false;
    private TextView[] tabButtons = new TextView[5];
    private int currentPage = 0;
    private boolean isOpen = false;
    private int screenWidth;
    private int panelHeight;
    private float startY;

    public TouchWizShadeHelper(Activity activity) {
        this.activity = activity;
    }

    public View wrapWithPullDownShade(View originalContent) {
        DisplayMetrics dm = activity.getResources().getDisplayMetrics();
        screenWidth = dm.widthPixels;
        panelHeight = dm.heightPixels;

        FrameLayout rootWrapper = new FrameLayout(activity);
        rootWrapper.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 1. Konten Utama Aplikasi Asli
        rootWrapper.addView(originalContent);

        // 2. Zona Sentuh Tarik di Bagian Header Atas
        View topPullZone = new View(activity);
        FrameLayout.LayoutParams triggerParams = new FrameLayout.LayoutParams(
                (int) (screenWidth * 0.65f), dp(54));
        triggerParams.gravity = Gravity.TOP | Gravity.START;
        topPullZone.setLayoutParams(triggerParams);
        topPullZone.setOnTouchListener((v, event) -> handlePullTouch(event, true));
        rootWrapper.addView(topPullZone);

        // 3. Overlay Tirai Pull-Down
        shadeOverlay = new FrameLayout(activity);
        shadeOverlay.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        shadeOverlay.setVisibility(View.GONE);

        dimView = new View(activity);
        dimView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        dimView.setBackgroundColor(Color.parseColor("#B3000000"));
        dimView.setAlpha(0f);
        dimView.setOnClickListener(v -> closeShade());
        shadeOverlay.addView(dimView);

        // Panel Utama Tirai
        shadePanel = new LinearLayout(activity);
        shadePanel.setOrientation(LinearLayout.VERTICAL);
        shadePanel.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, panelHeight));
        shadePanel.setTranslationY(-panelHeight);
        shadePanel.setBackgroundColor(Color.parseColor("#1E1E1E"));

        // Bar 3 Tombol Tab Halaman di Bagian Atas (Aman dari Status Bar & Jauh dari Drag Handle)
        LinearLayout tabBar = new LinearLayout(activity);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setBackgroundColor(Color.parseColor("#181A1D"));
        tabBar.setPadding(dp(8), dp(34), dp(8), dp(8));

        String[] tabTitles = {"QS", "FB", "WA", "YT Music", "Web"};
        for (int i = 0; i < 5; i++) {
            final int pageIdx = i;
            TextView btnTab = new TextView(activity);
            btnTab.setText(tabTitles[i]);
            btnTab.setTextSize(10.5f);
            btnTab.setTypeface(Typeface.DEFAULT_BOLD);
            btnTab.setGravity(Gravity.CENTER);
            btnTab.setPadding(dp(2), dp(8), dp(2), dp(8));
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) tp.leftMargin = dp(4);
            btnTab.setLayoutParams(tp);
            btnTab.setOnClickListener(v -> switchPage(pageIdx));
            tabButtons[i] = btnTab;
            tabBar.addView(btnTab);
        }
        updateTabStyles(0);
        shadePanel.addView(tabBar);

        // Wadah 3 Halaman di Bawah Tab Bar
        FrameLayout pageContainer = new FrameLayout(activity);
        pageContainer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        pageViews[0] = buildTouchWizQsPage();
        pageViews[1] = buildFacebookProfilePage();
        pageViews[2] = buildWhatsAppWidgetPage();
        pageViews[3] = buildYtMusicPage();
        pageViews[4] = buildWebPlaceholderPage();

        for (int i = 0; i < 5; i++) {
            if (pageViews[i] != null) {
                pageViews[i].setLayoutParams(new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
                pageViews[i].setVisibility(i == 0 ? View.VISIBLE : View.GONE);
                pageContainer.addView(pageViews[i]);
            }
        }
        shadePanel.addView(pageContainer);

        // Handle Bar Perak Khas Galaxy Young di Bagian Bawah Tirai
        shadePanel.addView(buildTouchWizBottomHandle());

        shadeOverlay.addView(shadePanel);
        rootWrapper.addView(shadeOverlay);

        // Daftarkan pembaruan notifikasi real-time
        NotifListenerService.onNotifChangedListener = () -> {
            if (activity != null && !activity.isFinishing()) {
                activity.runOnUiThread(this::refreshRealtimeNotifications);
            }
        };

        return rootWrapper;
    }

    private void switchPage(int index) {
        currentPage = index;
        for (int i = 0; i < 5; i++) {
            if (pageViews[i] != null) {
                pageViews[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
            }
        }
        updateTabStyles(index);
        if (index == 4 && tabWebView != null && !webPageLoaded) {
            webPageLoaded = true;
            tabWebView.loadUrl("https://jav.guru");
        }
        if (index == 0) {
            refreshRealtimeNotifications();
        }
    }

    private void updateTabStyles(int activeIdx) {
        int[] activeColors = {
                Color.parseColor("#2E7D32"), // Hijau TouchWiz
                Color.parseColor("#1877F2"), // Biru Facebook
                Color.parseColor("#128C7E"), // Hijau WhatsApp
                Color.parseColor("#FF0033"), // Merah YT Music
                Color.parseColor("#3B82F6")  // Biru Web
        };
        for (int i = 0; i < 5; i++) {
            if (tabButtons[i] == null) continue;
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(8));
            if (i == activeIdx) {
                bg.setColor(activeColors[i]);
                tabButtons[i].setTextColor(Color.WHITE);
            } else {
                bg.setColor(Color.parseColor("#2B2E33"));
                tabButtons[i].setTextColor(Color.parseColor("#B0B3B8"));
            }
            tabButtons[i].setBackground(bg);
        }
    }

    // ==================== HALAMAN 1: QUICK SETTINGS & NOTIFIKASI REAL-TIME ====================
    private View buildTouchWizQsPage() {
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        page.setBackgroundColor(Color.parseColor("#8A9096"));

        // Baris 5 Tombol Quick Settings TouchWiz (dengan jarak aman status bar)
        LinearLayout qsRow = new LinearLayout(activity);
        qsRow.setOrientation(LinearLayout.HORIZONTAL);
        qsRow.setBackgroundColor(Color.parseColor("#6A7076"));
        qsRow.setPadding(dp(4), dp(10), dp(4), dp(10));

        qsRow.addView(createTwTile("Wi-Fi", "📶", isWifiEnabled(), v -> {
            try {
                activity.startActivity(new Intent(Settings.Panel.ACTION_WIFI));
            } catch (Exception e) {
                activity.startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));
            }
        }));
        qsRow.addView(createTwTile("Bluetooth", "ᛒ", isBtEnabled(), v ->
                activity.startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS))));
        qsRow.addView(createTwTile("GPS", "🛰️", isGpsEnabled(), v ->
                activity.startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))));
        qsRow.addView(createTwTile("Silent", "🔇", isSilentMode(), this::toggleSilent));
        qsRow.addView(createTwTile("Auto\nrotation", "🔄", isAutoRotate(), v ->
                activity.startActivity(new Intent(Settings.ACTION_DISPLAY_SETTINGS))));

        page.addView(qsRow);

        // Baris Operator / Nama Modul
        LinearLayout carrierBar = new LinearLayout(activity);
        carrierBar.setOrientation(LinearLayout.HORIZONTAL);
        carrierBar.setBackgroundColor(Color.parseColor("#787E84"));
        carrierBar.setPadding(dp(12), dp(8), dp(12), dp(8));
        carrierBar.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvCarrier = new TextView(activity);
        tvCarrier.setText("Signal Bungul • TouchWiz Mode");
        tvCarrier.setTextColor(Color.WHITE);
        tvCarrier.setTextSize(14f);
        tvCarrier.setTypeface(Typeface.DEFAULT_BOLD);
        tvCarrier.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        carrierBar.addView(tvCarrier);

        TextView btnRefreshNotif = new TextView(activity);
        btnRefreshNotif.setText("↻ Segarkan");
        btnRefreshNotif.setTextColor(Color.WHITE);
        btnRefreshNotif.setTextSize(11f);
        btnRefreshNotif.setTypeface(Typeface.DEFAULT_BOLD);
        btnRefreshNotif.setPadding(dp(10), dp(4), dp(10), dp(4));
        GradientDrawable refBg = new GradientDrawable();
        refBg.setColor(Color.parseColor("#54595E"));
        refBg.setCornerRadius(dp(6));
        btnRefreshNotif.setBackground(refBg);
        btnRefreshNotif.setOnClickListener(v -> refreshRealtimeNotifications());
        carrierBar.addView(btnRefreshNotif);

        page.addView(carrierBar);

        // Header Notifications
        TextView tvNotifHeader = new TextView(activity);
        tvNotifHeader.setText("Notifications & Status");
        tvNotifHeader.setTextColor(Color.parseColor("#E0E0E0"));
        tvNotifHeader.setTextSize(12f);
        tvNotifHeader.setTypeface(Typeface.DEFAULT_BOLD);
        tvNotifHeader.setBackgroundColor(Color.parseColor("#5C6166"));
        tvNotifHeader.setPadding(dp(12), dp(5), dp(12), dp(5));
        page.addView(tvNotifHeader);

        // Area Scroll Daftar Notifikasi Real-Time
        ScrollView notifScroll = new ScrollView(activity);
        notifScroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        notifContainer = new LinearLayout(activity);
        notifContainer.setOrientation(LinearLayout.VERTICAL);
        notifContainer.setPadding(dp(10), dp(10), dp(10), dp(10));
        notifScroll.addView(notifContainer);

        page.addView(notifScroll);
        refreshRealtimeNotifications();
        return page;
    }

    private void refreshRealtimeNotifications() {
        if (notifContainer == null) return;
        notifContainer.removeAllViews();

        if (!NotifListenerService.isPermissionGranted(activity)) {
            LinearLayout permBox = new LinearLayout(activity);
            permBox.setOrientation(LinearLayout.VERTICAL);
            permBox.setPadding(dp(14), dp(14), dp(14), dp(14));
            GradientDrawable pBg = new GradientDrawable();
            pBg.setColor(Color.parseColor("#2B2E33"));
            pBg.setCornerRadius(dp(10));
            permBox.setBackground(pBg);

            TextView tvInfo = new TextView(activity);
            tvInfo.setText("Izin Akses Notifikasi belum aktif.\nAktifkan agar notifikasi WA, FB, dan sistem tampil real-time di sini:");
            tvInfo.setTextColor(Color.WHITE);
            tvInfo.setTextSize(13f);
            permBox.addView(tvInfo);

            TextView btnGrant = new TextView(activity);
            btnGrant.setText("Aktifkan Akses Notifikasi ⚙");
            btnGrant.setTextColor(Color.BLACK);
            btnGrant.setTextSize(13f);
            btnGrant.setTypeface(Typeface.DEFAULT_BOLD);
            btnGrant.setGravity(Gravity.CENTER);
            btnGrant.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bp.topMargin = dp(10);
            btnGrant.setLayoutParams(bp);
            GradientDrawable bBg = new GradientDrawable();
            bBg.setColor(Color.parseColor("#FFCA28"));
            bBg.setCornerRadius(dp(8));
            btnGrant.setBackground(bBg);
            btnGrant.setOnClickListener(v -> {
                try {
                    activity.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                } catch (Exception e) {
                    Toast.makeText(activity, "Buka Pengaturan > Akses Notifikasi", Toast.LENGTH_LONG).show();
                }
            });
            permBox.addView(btnGrant);
            notifContainer.addView(permBox);
            return;
        }

        List<StatusBarNotification> list = NotifListenerService.getCurrentNotifications();
        if (list.isEmpty()) {
            TextView tvEmpty = new TextView(activity);
            tvEmpty.setText("Tidak ada notifikasi aktif saat ini.");
            tvEmpty.setTextColor(Color.parseColor("#1E1E1E"));
            tvEmpty.setTextSize(14f);
            tvEmpty.setTypeface(Typeface.DEFAULT_BOLD);
            tvEmpty.setPadding(dp(6), dp(8), dp(6), dp(8));
            notifContainer.addView(tvEmpty);
            return;
        }

        PackageManager pm = activity.getPackageManager();
        SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());

        for (StatusBarNotification sbn : list) {
            Notification n = sbn.getNotification();
            Bundle extras = n.extras;
            CharSequence titleCs = extras != null ? extras.getCharSequence(Notification.EXTRA_TITLE) : null;
            CharSequence textCs = extras != null ? extras.getCharSequence(Notification.EXTRA_TEXT) : null;
            String title = titleCs != null ? titleCs.toString() : "";
            String body = textCs != null ? textCs.toString() : "";

            String appName = sbn.getPackageName();
            try {
                ApplicationInfo ai = pm.getApplicationInfo(appName, 0);
                appName = pm.getApplicationLabel(ai).toString();
            } catch (Exception ignored) {
            }

            LinearLayout item = new LinearLayout(activity);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ip.bottomMargin = dp(8);
            item.setLayoutParams(ip);

            GradientDrawable itemBg = new GradientDrawable();
            itemBg.setColor(Color.parseColor("#F5F6F7"));
            itemBg.setCornerRadius(dp(10));
            item.setBackground(itemBg);

            LinearLayout topRow = new LinearLayout(activity);
            topRow.setOrientation(LinearLayout.HORIZONTAL);

            TextView tvApp = new TextView(activity);
            tvApp.setText(appName);
            tvApp.setTextColor(Color.parseColor("#128C7E"));
            tvApp.setTextSize(11f);
            tvApp.setTypeface(Typeface.DEFAULT_BOLD);
            tvApp.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            topRow.addView(tvApp);

            TextView tvTime = new TextView(activity);
            tvTime.setText(timeFmt.format(new Date(sbn.getPostTime())));
            tvTime.setTextColor(Color.parseColor("#667781"));
            tvTime.setTextSize(11f);
            topRow.addView(tvTime);

            item.addView(topRow);

            if (!TextUtils.isEmpty(title)) {
                TextView tvT = new TextView(activity);
                tvT.setText(title);
                tvT.setTextColor(Color.parseColor("#111B21"));
                tvT.setTextSize(14f);
                tvT.setTypeface(Typeface.DEFAULT_BOLD);
                tvT.setMaxLines(1);
                tvT.setEllipsize(TextUtils.TruncateAt.END);
                item.addView(tvT);
            }

            if (!TextUtils.isEmpty(body)) {
                TextView tvB = new TextView(activity);
                tvB.setText(body);
                tvB.setTextColor(Color.parseColor("#3B4A54"));
                tvB.setTextSize(13f);
                tvB.setMaxLines(2);
                tvB.setEllipsize(TextUtils.TruncateAt.END);
                item.addView(tvB);
            }

            item.setOnClickListener(v -> {
                try {
                    if (n.contentIntent != null) {
                        n.contentIntent.send();
                        closeShade();
                    } else {
                        Intent launch = pm.getLaunchIntentForPackage(sbn.getPackageName());
                        if (launch != null) {
                            activity.startActivity(launch);
                            closeShade();
                        }
                    }
                } catch (PendingIntent.CanceledException ignored) {
                }
            });

            notifContainer.addView(item);
        }
    }

    // ==================== HALAMAN 2: KARTU PROFIL FACEBOOK ====================
    private View buildFacebookProfilePage() {
        SharedPreferences prefs = activity.getSharedPreferences(PREFS_FB, Context.MODE_PRIVATE);

        ScrollView scroll = new ScrollView(activity);
        scroll.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        scroll.setBackgroundColor(Color.WHITE);

        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);

        FrameLayout headerStack = new FrameLayout(activity);
        headerStack.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(235)));

        ivBanner = new ImageView(activity);
        ivBanner.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(180)));
        ivBanner.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ivBanner.setBackgroundColor(Color.parseColor("#1B4F72"));
        loadSavedImage(ivBanner, "fb_banner.png", false);
        ivBanner.setOnClickListener(v -> pickImage(REQ_PICK_BANNER));
        headerStack.addView(ivBanner);

        TextView btnBannerHint = new TextView(activity);
        btnBannerHint.setText("📷 Ganti Sampul");
        btnBannerHint.setTextColor(Color.WHITE);
        btnBannerHint.setTextSize(11f);
        btnBannerHint.setTypeface(Typeface.DEFAULT_BOLD);
        btnBannerHint.setPadding(dp(10), dp(5), dp(10), dp(5));
        GradientDrawable hintBg = new GradientDrawable();
        hintBg.setColor(Color.parseColor("#99000000"));
        hintBg.setCornerRadius(dp(14));
        btnBannerHint.setBackground(hintBg);
        FrameLayout.LayoutParams hintParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintParams.gravity = Gravity.TOP | Gravity.END;
        hintParams.topMargin = dp(12);
        hintParams.rightMargin = dp(12);
        btnBannerHint.setLayoutParams(hintParams);
        btnBannerHint.setOnClickListener(v -> pickImage(REQ_PICK_BANNER));
        headerStack.addView(btnBannerHint);

        ivProfilePic = new ImageView(activity);
        FrameLayout.LayoutParams ppParams = new FrameLayout.LayoutParams(dp(116), dp(116));
        ppParams.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        ivProfilePic.setLayoutParams(ppParams);
        ivProfilePic.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable ppRing = new GradientDrawable();
        ppRing.setShape(GradientDrawable.OVAL);
        ppRing.setColor(Color.parseColor("#D0D3D4"));
        ppRing.setStroke(dp(4), Color.WHITE);
        ivProfilePic.setBackground(ppRing);
        loadSavedImage(ivProfilePic, "fb_pp.png", true);
        ivProfilePic.setOnClickListener(v -> pickImage(REQ_PICK_PP));
        headerStack.addView(ivProfilePic);

        TextView tvBubble = new TextView(activity);
        tvBubble.setText(prefs.getString("fb_mood", "Suasana saat ini..."));
        tvBubble.setTextColor(Color.parseColor("#65676B"));
        tvBubble.setTextSize(11f);
        tvBubble.setPadding(dp(12), dp(6), dp(12), dp(6));
        GradientDrawable bubbleBg = new GradientDrawable();
        bubbleBg.setColor(Color.WHITE);
        bubbleBg.setCornerRadius(dp(16));
        bubbleBg.setStroke(dp(1), Color.parseColor("#E4E6EB"));
        tvBubble.setBackground(bubbleBg);
        FrameLayout.LayoutParams bubbleParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bubbleParams.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        bubbleParams.bottomMargin = dp(104);
        tvBubble.setLayoutParams(bubbleParams);
        headerStack.addView(tvBubble);

        container.addView(headerStack);

        TextView tvName = new TextView(activity);
        tvName.setText(prefs.getString("fb_name", "Sedang Mengetik"));
        tvName.setTextColor(Color.parseColor("#050505"));
        tvName.setTextSize(22f);
        tvName.setTypeface(Typeface.DEFAULT_BOLD);
        tvName.setGravity(Gravity.CENTER);
        tvName.setPadding(dp(16), dp(8), dp(16), dp(2));
        tvName.setOnClickListener(v -> openFacebookApp());
        container.addView(tvName);

        TextView tvFriends = new TextView(activity);
        tvFriends.setText("788 teman  •  Ketuk nama untuk buka Facebook ↗");
        tvFriends.setTextColor(Color.parseColor("#65676B"));
        tvFriends.setTextSize(13f);
        tvFriends.setGravity(Gravity.CENTER);
        tvFriends.setPadding(dp(16), 0, dp(16), dp(12));
        tvFriends.setOnClickListener(v -> openFacebookApp());
        container.addView(tvFriends);

        LinearLayout actionRow = new LinearLayout(activity);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setPadding(dp(16), 0, dp(16), dp(14));

        TextView btnStory = new TextView(activity);
        btnStory.setText("+ Tambahkan ke cerita");
        btnStory.setTextColor(Color.WHITE);
        btnStory.setTextSize(13f);
        btnStory.setTypeface(Typeface.DEFAULT_BOLD);
        btnStory.setGravity(Gravity.CENTER);
        btnStory.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        b1.rightMargin = dp(8);
        btnStory.setLayoutParams(b1);
        GradientDrawable bgBlue = new GradientDrawable();
        bgBlue.setColor(Color.parseColor("#1877F2"));
        bgBlue.setCornerRadius(dp(8));
        btnStory.setBackground(bgBlue);
        btnStory.setOnClickListener(v -> openFacebookApp());
        actionRow.addView(btnStory);

        TextView btnEdit = new TextView(activity);
        btnEdit.setText("✎ Edit profil");
        btnEdit.setTextColor(Color.parseColor("#050505"));
        btnEdit.setTextSize(13f);
        btnEdit.setTypeface(Typeface.DEFAULT_BOLD);
        btnEdit.setGravity(Gravity.CENTER);
        btnEdit.setPadding(dp(10), dp(10), dp(10), dp(10));
        btnEdit.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        GradientDrawable bgGray = new GradientDrawable();
        bgGray.setColor(Color.parseColor("#E4E6EB"));
        bgGray.setCornerRadius(dp(8));
        btnEdit.setBackground(bgGray);
        btnEdit.setOnClickListener(v -> openFacebookApp());
        actionRow.addView(btnEdit);

        container.addView(actionRow);

        LinearLayout infoList = new LinearLayout(activity);
        infoList.setOrientation(LinearLayout.VERTICAL);
        infoList.setPadding(dp(18), dp(4), dp(18), dp(20));

        addFbInfoRow(infoList, "🛡️", "Anda mengunci profil Anda", true);

        TextView tvDetailHeader = new TextView(activity);
        tvDetailHeader.setText("Sekilas");
        tvDetailHeader.setTextColor(Color.parseColor("#050505"));
        tvDetailHeader.setTextSize(16f);
        tvDetailHeader.setTypeface(Typeface.DEFAULT_BOLD);
        tvDetailHeader.setPadding(0, dp(10), 0, dp(8));
        infoList.addView(tvDetailHeader);

        addFbInfoRow(infoList, "📍", "Tinggal di Satui, Kalimantan Selatan, Indonesia", false);
        addFbInfoRow(infoList, "🏠", "Dari Satui, Kalimantan Selatan, Indonesia", false);
        addFbInfoRow(infoList, "💞", "Menikah dengan Yuliana", false);
        addFbInfoRow(infoList, "👥", "7 anggota keluarga", false);
        addFbInfoRow(infoList, "💬", "Berbicara Bahasa Banjar dan Bahasa Indonesia", false);

        container.addView(infoList);
        scroll.addView(container);
        return scroll;
    }

    private void addFbInfoRow(LinearLayout parent, String icon, String text, boolean bold) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(6), 0, dp(6));
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvIcon = new TextView(activity);
        tvIcon.setText(icon);
        tvIcon.setTextSize(15f);
        tvIcon.setPadding(0, 0, dp(10), 0);
        row.addView(tvIcon);

        TextView tvText = new TextView(activity);
        tvText.setText(text);
        tvText.setTextColor(Color.parseColor("#050505"));
        tvText.setTextSize(14f);
        if (bold) tvText.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(tvText);

        parent.addView(row);
    }

    // ==================== HALAMAN 3: WIDGET WHATSAPP INTERAKTIF ====================
    private View buildWhatsAppWidgetPage() {
        SharedPreferences waPrefs = activity.getSharedPreferences("wa_widget_prefs", Context.MODE_PRIVATE);

        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        page.setBackgroundColor(Color.parseColor("#ECE5DD"));

        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setBackgroundColor(Color.parseColor("#075E54"));
        header.setPadding(dp(16), dp(12), dp(16), dp(12));
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvTitle = new TextView(activity);
        tvTitle.setText("WhatsApp Quick Widget");
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(18f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(tvTitle);

        TextView btnOpenApp = new TextView(activity);
        btnOpenApp.setText("Buka WA ↗");
        btnOpenApp.setTextColor(Color.WHITE);
        btnOpenApp.setTextSize(12f);
        btnOpenApp.setTypeface(Typeface.DEFAULT_BOLD);
        btnOpenApp.setPadding(dp(12), dp(6), dp(12), dp(6));
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(Color.parseColor("#128C7E"));
        btnBg.setCornerRadius(dp(16));
        btnOpenApp.setBackground(btnBg);
        btnOpenApp.setOnClickListener(v -> openWhatsAppDirect());
        header.addView(btnOpenApp);
        page.addView(header);

        ScrollView scroll = new ScrollView(activity);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(14), dp(14), dp(14), dp(14));

        TextView lblFav = new TextView(activity);
        lblFav.setText("PINTASAN CHAT CEPAT (Tahan item untuk edit nomor)");
        lblFav.setTextColor(Color.parseColor("#075E54"));
        lblFav.setTextSize(11f);
        lblFav.setTypeface(Typeface.DEFAULT_BOLD);
        lblFav.setPadding(dp(4), 0, 0, dp(8));
        content.addView(lblFav);

        String[] defNames = {"Yuliana ❤️", "Keluarga / Rumah", "Kontak Cepat 3"};
        String[] defNums = {"6281200000001", "6281200000002", "6281200000003"};
        String[] defMsgs = {"Posisi di mana?", "Assalamualaikum", "Halo"};

        for (int i = 0; i < 3; i++) {
            final int idx = i;
            String name = waPrefs.getString("name_" + idx, defNames[idx]);
            String num = waPrefs.getString("num_" + idx, defNums[idx]);
            String preview = waPrefs.getString("msg_" + idx, defMsgs[idx]);

            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setPadding(dp(12), dp(12), dp(12), dp(12));
            card.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cardParams.bottomMargin = dp(8);
            card.setLayoutParams(cardParams);

            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setColor(Color.WHITE);
            cardBg.setCornerRadius(dp(12));
            card.setBackground(cardBg);

            TextView avatar = new TextView(activity);
            avatar.setText(name.length() > 0 ? name.substring(0, 1).toUpperCase() : "W");
            avatar.setTextColor(Color.WHITE);
            avatar.setTextSize(16f);
            avatar.setTypeface(Typeface.DEFAULT_BOLD);
            avatar.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams avParams = new LinearLayout.LayoutParams(dp(42), dp(42));
            avParams.rightMargin = dp(12);
            avatar.setLayoutParams(avParams);
            GradientDrawable avBg = new GradientDrawable();
            avBg.setColor(Color.parseColor("#25D366"));
            avBg.setShape(GradientDrawable.OVAL);
            avatar.setBackground(avBg);
            card.addView(avatar);

            LinearLayout info = new LinearLayout(activity);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvName = new TextView(activity);
            tvName.setText(name);
            tvName.setTextColor(Color.parseColor("#111B21"));
            tvName.setTextSize(15f);
            tvName.setTypeface(Typeface.DEFAULT_BOLD);
            info.addView(tvName);

            TextView tvSub = new TextView(activity);
            tvSub.setText("+" + num + " • " + preview);
            tvSub.setTextColor(Color.parseColor("#667781"));
            tvSub.setTextSize(12f);
            info.addView(tvSub);

            card.addView(info);

            card.setOnClickListener(v -> {
                String targetNum = waPrefs.getString("num_" + idx, defNums[idx]).replaceAll("[^0-9]", "");
                String targetMsg = waPrefs.getString("msg_" + idx, defMsgs[idx]);
                openWhatsAppChat(targetNum, targetMsg);
            });

            card.setOnLongClickListener(v -> {
                AlertDialog.Builder dlg = new AlertDialog.Builder(activity);
                dlg.setTitle("Edit Pintasan WhatsApp #" + (idx + 1));
                LinearLayout box = new LinearLayout(activity);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setPadding(dp(20), dp(10), dp(20), dp(10));

                EditText etName = new EditText(activity);
                etName.setHint("Nama Kontak");
                etName.setText(waPrefs.getString("name_" + idx, defNames[idx]));
                box.addView(etName);

                EditText etNum = new EditText(activity);
                etNum.setHint("Nomor WA (awal 62, cth: 628123456789)");
                etNum.setInputType(InputType.TYPE_CLASS_PHONE);
                etNum.setText(waPrefs.getString("num_" + idx, defNums[idx]));
                box.addView(etNum);

                EditText etMsg = new EditText(activity);
                etMsg.setHint("Pesan Otomatis (opsional)");
                etMsg.setText(waPrefs.getString("msg_" + idx, defMsgs[idx]));
                box.addView(etMsg);

                dlg.setView(box);
                dlg.setPositiveButton("Simpan", (d, w) -> {
                    String n1 = etName.getText().toString().trim();
                    String n2 = etNum.getText().toString().trim().replaceAll("[^0-9]", "");
                    if (n2.startsWith("0")) n2 = "62" + n2.substring(1);
                    String n3 = etMsg.getText().toString().trim();
                    waPrefs.edit().putString("name_" + idx, n1).putString("num_" + idx, n2).putString("msg_" + idx, n3).apply();
                    tvName.setText(n1);
                    avatar.setText(n1.length() > 0 ? n1.substring(0, 1).toUpperCase() : "W");
                    tvSub.setText("+" + n2 + " • " + n3);
                });
                dlg.setNegativeButton("Batal", null);
                dlg.show();
                return true;
            });

            content.addView(card);
        }

        TextView lblDirect = new TextView(activity);
        lblDirect.setText("KIRIM CHAT TANPA SIMPAN NOMOR");
        lblDirect.setTextColor(Color.parseColor("#075E54"));
        lblDirect.setTextSize(11f);
        lblDirect.setTypeface(Typeface.DEFAULT_BOLD);
        lblDirect.setPadding(dp(4), dp(10), 0, dp(8));
        content.addView(lblDirect);

        LinearLayout directBox = new LinearLayout(activity);
        directBox.setOrientation(LinearLayout.VERTICAL);
        directBox.setPadding(dp(12), dp(12), dp(12), dp(12));
        GradientDrawable dirBg = new GradientDrawable();
        dirBg.setColor(Color.WHITE);
        dirBg.setCornerRadius(dp(12));
        directBox.setBackground(dirBg);

        EditText etDirectNum = new EditText(activity);
        etDirectNum.setHint("Nomor tujuan (cth: 0812xxxx atau 62812xxxx)");
        etDirectNum.setInputType(InputType.TYPE_CLASS_PHONE);
        etDirectNum.setTextColor(Color.parseColor("#111B21"));
        directBox.addView(etDirectNum);

        EditText etDirectMsg = new EditText(activity);
        etDirectMsg.setHint("Ketik pesan di sini...");
        etDirectMsg.setTextColor(Color.parseColor("#111B21"));
        directBox.addView(etDirectMsg);

        TextView btnSendDirect = new TextView(activity);
        btnSendDirect.setText("Kirim ke WhatsApp ➤");
        btnSendDirect.setTextColor(Color.WHITE);
        btnSendDirect.setTextSize(14f);
        btnSendDirect.setTypeface(Typeface.DEFAULT_BOLD);
        btnSendDirect.setGravity(Gravity.CENTER);
        btnSendDirect.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams sendParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sendParams.topMargin = dp(8);
        btnSendDirect.setLayoutParams(sendParams);
        GradientDrawable sendBg = new GradientDrawable();
        sendBg.setColor(Color.parseColor("#25D366"));
        sendBg.setCornerRadius(dp(10));
        btnSendDirect.setBackground(sendBg);
        btnSendDirect.setOnClickListener(v -> {
            String raw = etDirectNum.getText().toString().trim().replaceAll("[^0-9]", "");
            if (raw.startsWith("0")) raw = "62" + raw.substring(1);
            if (raw.length() < 8) {
                Toast.makeText(activity, "Masukkan nomor WhatsApp yang valid", Toast.LENGTH_SHORT).show();
                return;
            }
            openWhatsAppChat(raw, etDirectMsg.getText().toString().trim());
        });
        directBox.addView(btnSendDirect);
        content.addView(directBox);

        scroll.addView(content);
        page.addView(scroll);
        return page;
    }

    private void openWhatsAppDirect() {
        PackageManager pm = activity.getPackageManager();
        String[] pkgs = {"com.whatsapp", "com.whatsapp.w4b"};
        for (String pkg : pkgs) {
            Intent launch = pm.getLaunchIntentForPackage(pkg);
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                activity.startActivity(launch);
                return;
            }
        }
        Toast.makeText(activity, "Aplikasi WhatsApp tidak terpasang", Toast.LENGTH_SHORT).show();
    }

    private void openWhatsAppChat(String phone, String message) {
        try {
            String url = "https://api.whatsapp.com/send?phone=" + phone + "&text=" + Uri.encode(message);
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            PackageManager pm = activity.getPackageManager();
            if (pm.getLaunchIntentForPackage("com.whatsapp") != null) {
                intent.setPackage("com.whatsapp");
            } else if (pm.getLaunchIntentForPackage("com.whatsapp.w4b") != null) {
                intent.setPackage("com.whatsapp.w4b");
            }
            activity.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(activity, "Gagal membuka chat WhatsApp", Toast.LENGTH_SHORT).show();
        }
    }

    private void openFacebookApp() {
        PackageManager pm = activity.getPackageManager();
        String[] pkgs = {"com.facebook.katana", "com.facebook.lite"};
        for (String pkg : pkgs) {
            Intent launch = pm.getLaunchIntentForPackage(pkg);
            if (launch != null) {
                activity.startActivity(launch);
                return;
            }
        }
        try {
            activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://m.facebook.com")));
        } catch (Exception e) {
            Toast.makeText(activity, "Facebook tidak ditemukan", Toast.LENGTH_SHORT).show();
        }
    }

    // ==================== HANDLE BAR & GESTUR TARIK ====================
    private View buildTouchWizBottomHandle() {
        LinearLayout handle = new LinearLayout(activity);
        handle.setOrientation(LinearLayout.VERTICAL);
        handle.setGravity(Gravity.CENTER);
        handle.setPadding(0, dp(6), 0, dp(10));

        GradientDrawable grad = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#E0E2E5"), Color.parseColor("#A4A8AE"), Color.parseColor("#6E7278")});
        handle.setBackground(grad);

        TextView grip = new TextView(activity);
        grip.setText("≡");
        grip.setTextColor(Color.parseColor("#2B2D30"));
        grip.setTextSize(16f);
        grip.setTypeface(Typeface.DEFAULT_BOLD);
        grip.setGravity(Gravity.CENTER);
        handle.addView(grip);

        handle.setOnTouchListener((v, event) -> handlePullTouch(event, false));
        return handle;
    }

    private boolean handlePullTouch(MotionEvent event, boolean isOpeningFromTop) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                startY = event.getRawY();
                if (isOpeningFromTop && !isOpen) {
                    shadeOverlay.setVisibility(View.VISIBLE);
                    shadePanel.setTranslationY(-panelHeight);
                    if (currentPage == 0) refreshRealtimeNotifications();
                }
                return true;

            case MotionEvent.ACTION_MOVE:
                float dy = event.getRawY() - startY;
                if (isOpeningFromTop && !isOpen) {
                    float ty = Math.min(0f, Math.max(-panelHeight, -panelHeight + dy));
                    shadePanel.setTranslationY(ty);
                    dimView.setAlpha(Math.max(0f, Math.min(1f, (panelHeight + ty) / panelHeight)));
                } else if (!isOpeningFromTop && isOpen) {
                    float ty = Math.min(0f, Math.max(-panelHeight, dy));
                    shadePanel.setTranslationY(ty);
                    dimView.setAlpha(Math.max(0f, Math.min(1f, (panelHeight + ty) / panelHeight)));
                }
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                float totalDy = event.getRawY() - startY;
                if (isOpeningFromTop && !isOpen) {
                    if (totalDy > dp(45)) openShade();
                    else closeShade();
                } else if (!isOpeningFromTop && isOpen) {
                    if (totalDy < -dp(45)) closeShade();
                    else openShade();
                }
                return true;
        }
        return false;
    }

    public void openShade() {
        isOpen = true;
        shadeOverlay.setVisibility(View.VISIBLE);
        if (currentPage == 0) refreshRealtimeNotifications();
        shadePanel.animate().translationY(0f).setDuration(240)
                .setInterpolator(new DecelerateInterpolator()).start();
        dimView.animate().alpha(1f).setDuration(240).start();
    }

    public void closeShade() {
        isOpen = false;
        shadePanel.animate().translationY(-panelHeight).setDuration(220)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> shadeOverlay.setVisibility(View.GONE)).start();
        dimView.animate().alpha(0f).setDuration(220).start();
    }

    // ==================== PICKER GAMBAR & UTILITAS ====================
    private void pickImage(int reqCode) {
        try {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            activity.startActivityForResult(intent, reqCode);
        } catch (Exception e) {
            Toast.makeText(activity, "Galeri tidak tersedia", Toast.LENGTH_SHORT).show();
        }
    }

    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        if (requestCode == REQ_PICK_BANNER) {
            saveAndApplyImage(data.getData(), "fb_banner.png", ivBanner, false);
        } else if (requestCode == REQ_PICK_PP) {
            saveAndApplyImage(data.getData(), "fb_pp.png", ivProfilePic, true);
        }
    }

    private void saveAndApplyImage(Uri uri, String fileName, ImageView target, boolean circular) {
        try (InputStream is = activity.getContentResolver().openInputStream(uri)) {
            Bitmap bmp = BitmapFactory.decodeStream(is);
            if (bmp == null) return;
            File outFile = new File(activity.getFilesDir(), fileName);
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 95, fos);
            }
            if (target != null) {
                target.setImageBitmap(circular ? getCircleBitmap(bmp) : bmp);
            }
        } catch (Exception e) {
            Toast.makeText(activity, "Gagal memuat gambar", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadSavedImage(ImageView target, String fileName, boolean circular) {
        File file = new File(activity.getFilesDir(), fileName);
        if (file.exists()) {
            Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath());
            if (bmp != null) {
                target.setImageBitmap(circular ? getCircleBitmap(bmp) : bmp);
            }
        }
    }

    private Bitmap getCircleBitmap(Bitmap bitmap) {
        int size = Math.min(bitmap.getWidth(), bitmap.getHeight());
        Bitmap cropped = Bitmap.createBitmap(bitmap, (bitmap.getWidth() - size) / 2, (bitmap.getHeight() - size) / 2, size, size);
        Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        Paint paint = new Paint();
        Rect rect = new Rect(0, 0, size, size);
        paint.setAntiAlias(true);
        canvas.drawARGB(0, 0, 0, 0);
        paint.setColor(Color.WHITE);
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint);
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        canvas.drawBitmap(cropped, rect, rect, paint);
        return output;
    }

    private View createTwTile(String label, String icon, boolean active, View.OnClickListener listener) {
        LinearLayout tile = new LinearLayout(activity);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(dp(2), dp(6), dp(2), dp(6));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(2), 0, dp(2), 0);
        tile.setLayoutParams(lp);

        TextView iconBox = new TextView(activity);
        iconBox.setText(icon);
        iconBox.setTextSize(17f);
        iconBox.setTextColor(Color.WHITE);
        iconBox.setGravity(Gravity.CENTER);
        iconBox.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(36)));
        applyTwGlossyBg(iconBox, active);
        tile.addView(iconBox);

        TextView tvLabel = new TextView(activity);
        tvLabel.setText(label);
        tvLabel.setTextColor(Color.WHITE);
        tvLabel.setTextSize(10f);
        tvLabel.setTypeface(Typeface.DEFAULT_BOLD);
        tvLabel.setGravity(Gravity.CENTER);
        tvLabel.setPadding(0, dp(4), 0, 0);
        tile.addView(tvLabel);

        tile.setTag(iconBox);
        tile.setOnClickListener(listener);
        return tile;
    }

    private void applyTwGlossyBg(View v, boolean active) {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                active ? new int[]{Color.parseColor("#8CE032"), Color.parseColor("#4C9A14")}
                       : new int[]{Color.parseColor("#8E9398"), Color.parseColor("#5C6066")});
        gd.setCornerRadius(dp(6));
        gd.setStroke(dp(1), Color.parseColor("#383C40"));
        v.setBackground(gd);
    }

    private boolean isWifiEnabled() {
        try {
            WifiManager wm = (WifiManager) activity.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            return wm != null && wm.isWifiEnabled();
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isBtEnabled() {
        try {
            BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
            return ba != null && ba.isEnabled();
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isGpsEnabled() {
        try {
            LocationManager lm = (LocationManager) activity.getSystemService(Context.LOCATION_SERVICE);
            return lm != null && lm.isProviderEnabled(LocationManager.GPS_PROVIDER);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isSilentMode() {
        try {
            AudioManager am = (AudioManager) activity.getSystemService(Context.AUDIO_SERVICE);
            return am != null && am.getRingerMode() != AudioManager.RINGER_MODE_NORMAL;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isAutoRotate() {
        try {
            return Settings.System.getInt(activity.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0) == 1;
        } catch (Exception e) {
            return false;
        }
    }

    private void toggleSilent(View tile) {
        try {
            AudioManager am = (AudioManager) activity.getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                boolean nowSilent = am.getRingerMode() == AudioManager.RINGER_MODE_NORMAL;
                am.setRingerMode(nowSilent ? AudioManager.RINGER_MODE_VIBRATE : AudioManager.RINGER_MODE_NORMAL);
                if (tile.getTag() instanceof View) {
                    applyTwGlossyBg((View) tile.getTag(), nowSilent);
                }
            }
        } catch (Exception e) {
            activity.startActivity(new Intent(Settings.ACTION_SOUND_SETTINGS));
        }
    }

    public View createFbPage() { return buildFacebookProfilePage(); }
    public View createWaPage() { return buildWhatsAppWidgetPage(); }
    public View createJavPage() { return buildWebPlaceholderPage(); }

    public View createYtMusicPageWithArtBg() {
        ScrollView sv = new ScrollView(activity);
        sv.setFillViewport(true);
        sv.setBackgroundColor(android.graphics.Color.parseColor("#141210"));

        LinearLayout outer = new LinearLayout(activity);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(dp(14), dp(12), dp(14), dp(24));
        sv.addView(outer);

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(makeA17CardBg("#1C1917", 24f, "#2E2925"));
        card.setPadding(dp(16), dp(16), dp(16), dp(18));
        outer.addView(card, new LinearLayout.LayoutParams(-1, -2));

        // Top Header Row: Title + BUKA APP button
        LinearLayout headerRow = new LinearLayout(activity);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(-1, -2);
        hLp.bottomMargin = dp(16);
        headerRow.setLayoutParams(hLp);

        TextView tvTitle = new TextView(activity);
        tvTitle.setText("YT MUSIC PLAYER");
        tvTitle.setTextColor(android.graphics.Color.parseColor("#F5EFEA"));
        tvTitle.setTextSize(15f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        headerRow.addView(tvTitle);

        android.widget.Button btnOpenYt = new android.widget.Button(activity);
        btnOpenYt.setText("BUKA APP ↗");
        btnOpenYt.setAllCaps(true);
        btnOpenYt.setTextSize(11f);
        btnOpenYt.setTypeface(null, android.graphics.Typeface.BOLD);
        btnOpenYt.setTextColor(android.graphics.Color.WHITE);
        btnOpenYt.setBackground(makeA17CardBg("#E11D48", 16f, "#FB7185"));
        btnOpenYt.setPadding(dp(14), dp(7), dp(14), dp(7));
        btnOpenYt.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    android.content.Intent launch = activity.getPackageManager().getLaunchIntentForPackage("com.google.android.apps.youtube.music");
                    if (launch == null) {
                        launch = activity.getPackageManager().getLaunchIntentForPackage("app.revanced.android.apps.youtube.music");
                    }
                    if (launch != null) {
                        activity.startActivity(launch);
                    } else {
                        activity.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://music.youtube.com")));
                    }
                } catch (Exception ignored) {}
            }
        });
        headerRow.addView(btnOpenYt);
        card.addView(headerRow);

        // Centered Album Art
        final ImageView ivArt = new ImageView(activity);
        ivArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ivArt.setBackground(makeA17CardBg("#262220", 20f, "#3A3430"));
        ivArt.setClipToOutline(true);
        LinearLayout.LayoutParams artLp = new LinearLayout.LayoutParams(dp(176), dp(176));
        artLp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        artLp.bottomMargin = dp(14);
        ivArt.setLayoutParams(artLp);
        card.addView(ivArt);

        // Now Playing Badge
        TextView tvNow = new TextView(activity);
        tvNow.setText("• NOW PLAYING");
        tvNow.setTextColor(android.graphics.Color.parseColor("#FB7185"));
        tvNow.setTextSize(11f);
        tvNow.setTypeface(null, android.graphics.Typeface.BOLD);
        tvNow.setGravity(android.view.Gravity.CENTER);
        LinearLayout.LayoutParams nowLp = new LinearLayout.LayoutParams(-1, -2);
        nowLp.bottomMargin = dp(4);
        tvNow.setLayoutParams(nowLp);
        card.addView(tvNow);

        final TextView tvSong = new TextView(activity);
        tvSong.setTextColor(android.graphics.Color.parseColor("#F8FAFC"));
        tvSong.setTextSize(17f);
        tvSong.setTypeface(null, android.graphics.Typeface.BOLD);
        tvSong.setGravity(android.view.Gravity.CENTER);
        tvSong.setSingleLine(true);
        tvSong.setEllipsize(android.text.TextUtils.TruncateAt.END);
        card.addView(tvSong);

        final TextView tvArtist = new TextView(activity);
        tvArtist.setTextColor(android.graphics.Color.parseColor("#A8A29E"));
        tvArtist.setTextSize(13f);
        tvArtist.setGravity(android.view.Gravity.CENTER);
        tvArtist.setSingleLine(true);
        tvArtist.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams artTxtLp = new LinearLayout.LayoutParams(-1, -2);
        artTxtLp.topMargin = dp(2);
        artTxtLp.bottomMargin = dp(16);
        tvArtist.setLayoutParams(artTxtLp);
        card.addView(tvArtist);

        final Runnable syncMediaMetadata = new Runnable() {
            @Override
            public void run() {
                String title = null;
                String artist = null;
                android.graphics.Bitmap artBmp = null;

                // 1. Coba baca dari Active MediaSession jika tersedia
                try {
                    android.media.session.MediaSessionManager msm =
                        (android.media.session.MediaSessionManager) activity.getSystemService(android.content.Context.MEDIA_SESSION_SERVICE);
                    if (msm != null) {
                        android.content.ComponentName nlCn = new android.content.ComponentName(activity, "id.amangali.signal10g.NotifListenerService");
                        java.util.List<android.media.session.MediaController> controllers = msm.getActiveSessions(nlCn);
                        if (controllers != null && !controllers.isEmpty()) {
                            android.media.session.MediaController activeMc = controllers.get(0);
                            for (android.media.session.MediaController mc : controllers) {
                                String pkg = mc.getPackageName();
                                if (pkg != null && (pkg.contains("youtube") || pkg.contains("music"))) {
                                    activeMc = mc;
                                    break;
                                }
                            }
                            android.media.MediaMetadata meta = activeMc.getMetadata();
                            if (meta != null) {
                                CharSequence t = meta.getText(android.media.MediaMetadata.METADATA_KEY_TITLE);
                                CharSequence a = meta.getText(android.media.MediaMetadata.METADATA_KEY_ARTIST);
                                if (a == null || a.length() == 0) {
                                    a = meta.getText(android.media.MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
                                }
                                artBmp = meta.getBitmap(android.media.MediaMetadata.METADATA_KEY_ALBUM_ART);
                                if (artBmp == null) {
                                    artBmp = meta.getBitmap(android.media.MediaMetadata.METADATA_KEY_ART);
                                }
                                if (t != null && t.length() > 0) title = t.toString();
                                if (a != null && a.length() > 0) artist = a.toString();
                            }
                        }
                    }
                } catch (Exception ignored) {}

                // 2. Fallback ke SharedPreferences yang diupdate oleh listener/service
                android.content.SharedPreferences sp = activity.getSharedPreferences("signal_bungul_prefs", 0);
                if (title == null || title.isEmpty()) {
                    title = sp.getString("yt_track_title", "Antara Benci dan Cinta");
                } else {
                    sp.edit().putString("yt_track_title", title).apply();
                }

                if (artist == null || artist.isEmpty()) {
                    artist = sp.getString("yt_track_artist", "Meyda Rahma");
                } else {
                    sp.edit().putString("yt_track_artist", artist).apply();
                }

                tvSong.setText(title);
                tvArtist.setText(artist);

                if (artBmp != null) {
                    ivArt.setImageBitmap(artBmp);
                    try {
                        java.io.File outFile = new java.io.File(activity.getCacheDir(), "yt_cover_latest.png");
                        java.io.FileOutputStream fos = new java.io.FileOutputStream(outFile);
                        artBmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, fos);
                        fos.flush();
                        fos.close();
                        sp.edit().putString("yt_art_path", outFile.getAbsolutePath()).apply();
                    } catch (Exception ignored) {}
                } else {
                    String artPath = sp.getString("yt_art_path", "");
                    if (artPath != null && !artPath.isEmpty()) {
                        android.graphics.Bitmap cached = android.graphics.BitmapFactory.decodeFile(artPath);
                        if (cached != null) ivArt.setImageBitmap(cached);
                    }
                }
            }
        };

        // Pantau perubahan SharedPreferences agar ketika lagu berganti di latar belakang, UI langsung ikut berubah
        final android.content.SharedPreferences.OnSharedPreferenceChangeListener prefListener =
            new android.content.SharedPreferences.OnSharedPreferenceChangeListener() {
                @Override
                public void onSharedPreferenceChanged(android.content.SharedPreferences sharedPreferences, String key) {
                    if ("yt_track_title".equals(key) || "yt_track_artist".equals(key) || "yt_art_path".equals(key)) {
                        activity.runOnUiThread(syncMediaMetadata);
                    }
                }
            };
        activity.getSharedPreferences("signal_bungul_prefs", 0).registerOnSharedPreferenceChangeListener(prefListener);

        // Polling ringan saat tab aktif agar perpindahan lagu terdeteksi meski callback metadata tidak terpicu
        final android.os.Handler pollHandler = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable pollRunnable = new Runnable() {
            @Override
            public void run() {
                if (sv.getVisibility() == View.VISIBLE && sv.getWindowVisibility() == View.VISIBLE) {
                    syncMediaMetadata.run();
                }
                pollHandler.postDelayed(this, 1500L);
            }
        };
        pollHandler.postDelayed(pollRunnable, 1500L);

        // Equalizer / Visualizer Bar Row (2x Height + Play/Pause Sync)
        final LinearLayout eqBox = new LinearLayout(activity);
        eqBox.setOrientation(LinearLayout.HORIZONTAL);
        eqBox.setGravity(android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL);
        eqBox.setBackground(makeA17CardBg("#151312", 18f, "#292524"));
        eqBox.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams eqLp = new LinearLayout.LayoutParams(-1, dp(104));
        eqLp.bottomMargin = dp(16);
        eqBox.setLayoutParams(eqLp);

        final int[] baseHeights = {24, 52, 36, 64, 22, 46, 58, 42, 22, 38, 54, 44, 24};
        final View[] eqBars = new View[baseHeights.length];
        for (int b = 0; b < baseHeights.length; b++) {
            View bar = new View(activity);
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(0, dp(baseHeights[b]), 1.0f);
            if (b > 0) bLp.leftMargin = dp(5);
            bar.setLayoutParams(bLp);
            bar.setBackground(makeA17CardBg(b % 2 == 0 ? "#E11D48" : "#FB7185", 8f, "#00000000"));
            eqBox.addView(bar);
            eqBars[b] = bar;
        }
        card.addView(eqBox);

        final android.media.AudioManager vizAm =
            (android.media.AudioManager) activity.getSystemService(android.content.Context.AUDIO_SERVICE);

        final android.os.Handler eqHandler = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable eqAnimRunnable = new Runnable() {
            private long tick = 0;
            @Override
            public void run() {
                if (sv.getVisibility() == View.VISIBLE && sv.getWindowVisibility() == View.VISIBLE) {
                    boolean isPlaying = false;
                    try {
                        android.media.session.MediaSessionManager msm =
                            (android.media.session.MediaSessionManager) activity.getSystemService(android.content.Context.MEDIA_SESSION_SERVICE);
                        if (msm != null) {
                            android.content.ComponentName nlCn =
                                new android.content.ComponentName(activity, "id.amangali.signal10g.NotifListenerService");
                            java.util.List<android.media.session.MediaController> controllers = msm.getActiveSessions(nlCn);
                            if (controllers != null) {
                                for (android.media.session.MediaController mc : controllers) {
                                    android.media.session.PlaybackState ps = mc.getPlaybackState();
                                    if (ps != null && ps.getState() == android.media.session.PlaybackState.STATE_PLAYING) {
                                        isPlaying = true;
                                        break;
                                    }
                                }
                            }
                        }
                    } catch (Exception ignored) {}

                    if (!isPlaying && vizAm != null) {
                        try {
                            isPlaying = vizAm.isMusicActive();
                        } catch (Exception ignored) {}
                    }

                    tick++;
                    for (int idx = 0; idx < eqBars.length; idx++) {
                        View vBar = eqBars[idx];
                        if (vBar != null) {
                            int targetPx;
                            if (!isPlaying) {
                                targetPx = dp(10);
                            } else {
                                double wave = Math.sin((tick * 0.52) + (idx * 0.68));
                                double ripple = Math.cos((tick * 0.29) - (idx * 0.44));
                                double factor = 0.55 + 0.45 * ((wave * 0.65) + (ripple * 0.35));
                                int minPx = dp(12);
                                int maxPx = dp(76);
                                targetPx = minPx + (int) ((maxPx - minPx) * Math.max(0.0, Math.min(1.0, factor)));
                            }
                            android.view.ViewGroup.LayoutParams lp = vBar.getLayoutParams();
                            if (lp != null && lp.height != targetPx) {
                                lp.height = targetPx;
                                vBar.setLayoutParams(lp);
                            }
                        }
                    }
                }
                eqHandler.postDelayed(this, 100L);
            }
        };
        eqHandler.postDelayed(eqAnimRunnable, 100L);

        // Transport Controls: PREV | PLAY / PAUSE | NEXT
        LinearLayout ctrlRow = new LinearLayout(activity);
        ctrlRow.setOrientation(LinearLayout.HORIZONTAL);
        ctrlRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(-1, -2);
        cLp.bottomMargin = dp(10);
        ctrlRow.setLayoutParams(cLp);

        android.widget.Button btnPrev = new android.widget.Button(activity);
        btnPrev.setText("⏮ PREV");
        btnPrev.setAllCaps(true);
        btnPrev.setTextSize(11.5f);
        btnPrev.setTypeface(null, android.graphics.Typeface.BOLD);
        btnPrev.setTextColor(android.graphics.Color.parseColor("#E7E5E4"));
        btnPrev.setBackground(makeA17CardBg("#262220", 16f, "#3A3430"));
        btnPrev.setPadding(dp(8), dp(12), dp(8), dp(12));
        btnPrev.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        btnPrev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS);
                pollHandler.postDelayed(syncMediaMetadata, 350L);
                pollHandler.postDelayed(syncMediaMetadata, 1000L);
            }
        });

        android.widget.Button btnPlayPause = new android.widget.Button(activity);
        btnPlayPause.setText("⏯ PLAY / PAUSE");
        btnPlayPause.setAllCaps(true);
        btnPlayPause.setTextSize(11.5f);
        btnPlayPause.setTypeface(null, android.graphics.Typeface.BOLD);
        btnPlayPause.setTextColor(android.graphics.Color.WHITE);
        btnPlayPause.setBackground(makeA17CardBg("#E11D48", 16f, "#FB7185"));
        btnPlayPause.setPadding(dp(8), dp(12), dp(8), dp(12));
        LinearLayout.LayoutParams ppLp = new LinearLayout.LayoutParams(0, -2, 1.25f);
        ppLp.leftMargin = dp(8);
        ppLp.rightMargin = dp(8);
        btnPlayPause.setLayoutParams(ppLp);
        btnPlayPause.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
                pollHandler.postDelayed(syncMediaMetadata, 350L);
            }
        });

        android.widget.Button btnNext = new android.widget.Button(activity);
        btnNext.setText("NEXT ⏭");
        btnNext.setAllCaps(true);
        btnNext.setTextSize(11.5f);
        btnNext.setTypeface(null, android.graphics.Typeface.BOLD);
        btnNext.setTextColor(android.graphics.Color.parseColor("#E7E5E4"));
        btnNext.setBackground(makeA17CardBg("#262220", 16f, "#3A3430"));
        btnNext.setPadding(dp(8), dp(12), dp(8), dp(12));
        btnNext.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        btnNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_NEXT);
                pollHandler.postDelayed(syncMediaMetadata, 350L);
                pollHandler.postDelayed(syncMediaMetadata, 1000L);
            }
        });

        ctrlRow.addView(btnPrev);
        ctrlRow.addView(btnPlayPause);
        ctrlRow.addView(btnNext);
        card.addView(ctrlRow);

        // Refresh Song & Artwork Action
        android.widget.Button btnRefresh = new android.widget.Button(activity);
        btnRefresh.setText("↻ REFRESH LAGU & BACKGROUND ART");
        btnRefresh.setAllCaps(true);
        btnRefresh.setTextSize(11f);
        btnRefresh.setTypeface(null, android.graphics.Typeface.BOLD);
        btnRefresh.setTextColor(android.graphics.Color.parseColor("#D6D3D1"));
        btnRefresh.setBackground(makeA17CardBg("#171413", 14f, "#292524"));
        btnRefresh.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams refLp = new LinearLayout.LayoutParams(-1, -2);
        refLp.bottomMargin = dp(14);
        btnRefresh.setLayoutParams(refLp);
        btnRefresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                syncMediaMetadata.run();
            }
        });
        card.addView(btnRefresh);

        // Music Volume Card
        LinearLayout volCard = new LinearLayout(activity);
        volCard.setOrientation(LinearLayout.VERTICAL);
        volCard.setBackground(makeA17CardBg("#161312", 18f, "#292524"));
        volCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.addView(volCard, new LinearLayout.LayoutParams(-1, -2));

        final android.media.AudioManager am = (android.media.AudioManager) activity.getSystemService(android.content.Context.AUDIO_SERVICE);
        int maxVol = am != null ? Math.max(1, am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)) : 15;
        int curVol = am != null ? am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) : 8;
        int volPct = (curVol * 100) / maxVol;

        final TextView tvVolLbl = new TextView(activity);
        tvVolLbl.setText("VOLUME MUSIK • " + volPct + "%");
        tvVolLbl.setTextColor(android.graphics.Color.parseColor("#E7E5E4"));
        tvVolLbl.setTextSize(11.5f);
        tvVolLbl.setTypeface(null, android.graphics.Typeface.BOLD);
        tvVolLbl.setPadding(0, 0, 0, dp(6));
        volCard.addView(tvVolLbl);

        android.widget.SeekBar seekVol = new android.widget.SeekBar(activity);
        seekVol.setMax(maxVol);
        seekVol.setProgress(curVol);
        seekVol.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(android.widget.SeekBar seekBar, int progress, boolean fromUser) {
                int pct = (progress * 100) / maxVol;
                tvVolLbl.setText("VOLUME MUSIK • " + pct + "%");
                if (fromUser && am != null) {
                    try {
                        am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, progress, 0);
                    } catch (Exception ignored) {}
                }
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(android.widget.SeekBar seekBar) {}
        });
        volCard.addView(seekVol);

        // Playlist / Queue Section inside YT Music Card (Interactive + Shuffle on NEXT)
        LinearLayout plBox = new LinearLayout(activity);
        plBox.setOrientation(LinearLayout.VERTICAL);
        plBox.setBackground(makeA17CardBg("#161312", 18f, "#292524"));
        plBox.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams plLp = new LinearLayout.LayoutParams(-1, -2);
        plLp.topMargin = dp(12);
        plBox.setLayoutParams(plLp);

        LinearLayout plHeader = new LinearLayout(activity);
        plHeader.setOrientation(LinearLayout.HORIZONTAL);
        plHeader.setGravity(android.view.Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams plhLp = new LinearLayout.LayoutParams(-1, -2);
        plhLp.bottomMargin = dp(8);
        plHeader.setLayoutParams(plhLp);

        TextView tvPlTitle = new TextView(activity);
        tvPlTitle.setText("ANTREAN TERPUTAR");
        tvPlTitle.setTextColor(android.graphics.Color.parseColor("#F5EFEA"));
        tvPlTitle.setTextSize(12f);
        tvPlTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvPlTitle.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        plHeader.addView(tvPlTitle);

        final android.content.SharedPreferences plPrefs = activity.getSharedPreferences("signal_bungul_prefs", 0);
        final boolean[] shuffleMode = {plPrefs.getBoolean("yt_shuffle_next", false)};

        final android.widget.Button btnShuffle = new android.widget.Button(activity);
        btnShuffle.setAllCaps(true);
        btnShuffle.setTextSize(10f);
        btnShuffle.setTypeface(null, android.graphics.Typeface.BOLD);
        btnShuffle.setPadding(dp(10), dp(4), dp(10), dp(4));

        final Runnable renderShuffleBtn = new Runnable() {
            @Override
            public void run() {
                if (shuffleMode[0]) {
                    btnShuffle.setText("ACAK: ON");
                    btnShuffle.setTextColor(android.graphics.Color.WHITE);
                    btnShuffle.setBackground(makeA17CardBg("#E11D48", 12f, "#FB7185"));
                } else {
                    btnShuffle.setText("ACAK: OFF");
                    btnShuffle.setTextColor(android.graphics.Color.parseColor("#D6D3D1"));
                    btnShuffle.setBackground(makeA17CardBg("#262220", 12f, "#3A3430"));
                }
            }
        };
        renderShuffleBtn.run();

        btnShuffle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shuffleMode[0] = !shuffleMode[0];
                plPrefs.edit().putBoolean("yt_shuffle_next", shuffleMode[0]).apply();
                renderShuffleBtn.run();
                android.widget.Toast.makeText(activity,
                    shuffleMode[0] ? "Mode acak saat NEXT aktif" : "Mode acak saat NEXT nonaktif",
                    android.widget.Toast.LENGTH_SHORT).show();
            }
        });
        plHeader.addView(btnShuffle);

        android.widget.Button btnLib = new android.widget.Button(activity);
        btnLib.setText("LIBRARY");
        btnLib.setAllCaps(true);
        btnLib.setTextSize(10f);
        btnLib.setTypeface(null, android.graphics.Typeface.BOLD);
        btnLib.setTextColor(android.graphics.Color.parseColor("#FB7185"));
        btnLib.setBackground(makeA17CardBg("#262220", 12f, "#3A3430"));
        btnLib.setPadding(dp(10), dp(4), dp(10), dp(4));
        LinearLayout.LayoutParams libLp = new LinearLayout.LayoutParams(-2, -2);
        libLp.leftMargin = dp(6);
        btnLib.setLayoutParams(libLp);
        btnLib.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    android.content.Intent it = new android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://music.youtube.com/library/playlists"));
                    it.setPackage("com.google.android.apps.youtube.music");
                    activity.startActivity(it);
                } catch (Exception e) {
                    try {
                        activity.startActivity(new android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://music.youtube.com/library/playlists")));
                    } catch (Exception ignored) {}
                }
            }
        });
        plHeader.addView(btnLib);
        plBox.addView(plHeader);

        final LinearLayout plList = new LinearLayout(activity);
        plList.setOrientation(LinearLayout.VERTICAL);
        plBox.addView(plList);

        final java.util.List<String> queueItems = new java.util.ArrayList<>();
        String savedHistory = plPrefs.getString("yt_queue_history", "");
        if (savedHistory != null && !savedHistory.trim().isEmpty()) {
            for (String line : savedHistory.split("\n")) {
                String clean = line.trim();
                if (!clean.isEmpty() && !queueItems.contains(clean)) {
                    queueItems.add(clean);
                }
            }
        }
        String[] seedTracks = {
            "Tumarima • Nina Gasentra",
            "Aku Hanya Tersinggah • Nina Gasentra",
            "KISINAN 2 • Lagu Terputar",
            "Antara Benci dan Cinta • Meyda Rahma"
        };
        for (String st : seedTracks) {
            if (!queueItems.contains(st)) {
                queueItems.add(st);
            }
        }

        final Runnable rebuildQueueView = new Runnable() {
            @Override
            public void run() {
                plList.removeAllViews();
                String curSong = tvSong.getText() != null ? tvSong.getText().toString() : "";
                String curArt = tvArtist.getText() != null ? tvArtist.getText().toString() : "";
                String activeKey = (curSong + " • " + curArt).trim();

                int limit = Math.min(queueItems.size(), 8);
                for (int idx = 0; idx < limit; idx++) {
                    final String itemText = queueItems.get(idx);
                    final boolean isCurrent = !curSong.isEmpty() && itemText.equalsIgnoreCase(activeKey);

                    TextView row = new TextView(activity);
                    row.setText((isCurrent ? "▶ " : (idx + 1) + ". ") + itemText);
                    row.setTextColor(isCurrent
                        ? android.graphics.Color.WHITE
                        : android.graphics.Color.parseColor("#E7E5E4"));
                    row.setTextSize(12f);
                    row.setTypeface(null, isCurrent ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
                    row.setSingleLine(true);
                    row.setEllipsize(android.text.TextUtils.TruncateAt.END);
                    row.setBackground(isCurrent
                        ? makeA17CardBg("#3B151E", 12f, "#E11D48")
                        : makeA17CardBg("#1E1A18", 12f, "#2E2925"));
                    row.setPadding(dp(12), dp(9), dp(12), dp(9));
                    LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(-1, -2);
                    if (idx > 0) rLp.topMargin = dp(6);
                    row.setLayoutParams(rLp);

                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String[] parts = itemText.split(" • ", 2);
                            String chosenTitle = parts[0].trim();
                            String chosenArtist = parts.length > 1 ? parts[1].trim() : "";
                            tvSong.setText(chosenTitle);
                            if (!chosenArtist.isEmpty()) {
                                tvArtist.setText(chosenArtist);
                            }
                            plPrefs.edit()
                                .putString("yt_track_title", chosenTitle)
                                .putString("yt_track_artist", chosenArtist)
                                .apply();
                            sendMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
                            android.widget.Toast.makeText(activity,
                                "Dipilih: " + chosenTitle + " (kontrol lewat player aktif)",
                                android.widget.Toast.LENGTH_SHORT).show();
                        }
                    });
                    plList.addView(row);
                }
            }
        };

        // Bungkus ulang tombol NEXT agar saat ACAK: ON memilih lagu acak dari antrean & memicu NEXT
        btnNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (shuffleMode[0] && queueItems.size() > 1) {
                    int randIdx = new java.util.Random().nextInt(queueItems.size());
                    String picked = queueItems.get(randIdx);
                    String[] parts = picked.split(" • ", 2);
                    String rTitle = parts[0].trim();
                    String rArtist = parts.length > 1 ? parts[1].trim() : "";
                    tvSong.setText(rTitle);
                    if (!rArtist.isEmpty()) tvArtist.setText(rArtist);
                    plPrefs.edit()
                        .putString("yt_track_title", rTitle)
                        .putString("yt_track_artist", rArtist)
                        .apply();
                    rebuildQueueView.run();
                }
                sendMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_NEXT);
                pollHandler.postDelayed(syncMediaMetadata, 350L);
                pollHandler.postDelayed(syncMediaMetadata, 1000L);
                pollHandler.postDelayed(rebuildQueueView, 1150L);
            }
        });

        // Catat lagu yang sedang tampil ke antrean jika baru
        String initTitle = tvSong.getText() != null ? tvSong.getText().toString().trim() : "";
        String initArtist = tvArtist.getText() != null ? tvArtist.getText().toString().trim() : "";
        if (!initTitle.isEmpty()) {
            String combined = initArtist.isEmpty() ? initTitle : (initTitle + " • " + initArtist);
            if (!queueItems.contains(combined)) {
                queueItems.add(0, combined);
            }
        }
        rebuildQueueView.run();

        card.addView(plBox);

        syncMediaMetadata.run();
        return sv;
    }

    private void sendMediaKey(int keyCode) {
        try {
            android.media.AudioManager am = (android.media.AudioManager) activity.getSystemService(android.content.Context.AUDIO_SERVICE);
            if (am != null) {
                am.dispatchMediaKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, keyCode));
                am.dispatchMediaKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, keyCode));
            }
        } catch (Exception ignored) {}
    }

    public View createQsPage() {
        final ScrollView rootScroll = new ScrollView(activity);
        rootScroll.setFillViewport(true);
        rootScroll.setBackgroundColor(android.graphics.Color.parseColor("#121316"));

        LinearLayout mainCol = new LinearLayout(activity);
        mainCol.setOrientation(LinearLayout.VERTICAL);
        mainCol.setPadding(dp(12), dp(12), dp(12), dp(24));
        rootScroll.addView(mainCol);

        // Top Android 17 Shade Pill Header
        LinearLayout topPill = new LinearLayout(activity);
        topPill.setOrientation(LinearLayout.HORIZONTAL);
        topPill.setGravity(android.view.Gravity.CENTER_VERTICAL);
        topPill.setBackground(makeA17CardBg("#1C1F26", 28f, "#2E3440"));
        topPill.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams topLp = new LinearLayout.LayoutParams(-1, -2);
        topLp.bottomMargin = dp(10);
        topPill.setLayoutParams(topLp);

        TextView tvShadeTitle = new TextView(activity);
        tvShadeTitle.setText("ANDROID 17 SHADE");
        tvShadeTitle.setTextColor(android.graphics.Color.parseColor("#E6EAF2"));
        tvShadeTitle.setTextSize(12f);
        tvShadeTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvShadeTitle.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        topPill.addView(tvShadeTitle);

        String timeNow = new java.text.SimpleDateFormat("EEE, dd MMM • HH:mm", java.util.Locale.getDefault()).format(new java.util.Date());
        TextView tvClockPill = new TextView(activity);
        tvClockPill.setText(timeNow);
        tvClockPill.setTextColor(android.graphics.Color.parseColor("#90CAF9"));
        tvClockPill.setTextSize(11.5f);
        tvClockPill.setTypeface(null, android.graphics.Typeface.BOLD);
        topPill.addView(tvClockPill);
        mainCol.addView(topPill);

        // 2 Mode Switcher Buttons: "Notifikasi" (Layout 1) & "QS" (Layout 2)
        LinearLayout modeBar = new LinearLayout(activity);
        modeBar.setOrientation(LinearLayout.HORIZONTAL);
        modeBar.setBackground(makeA17CardBg("#181A20", 22f, "#282C36"));
        modeBar.setPadding(dp(6), dp(6), dp(6), dp(6));
        LinearLayout.LayoutParams modeLp = new LinearLayout.LayoutParams(-1, -2);
        modeLp.bottomMargin = dp(12);
        modeBar.setLayoutParams(modeLp);

        final android.widget.Button btnNotifMode = new android.widget.Button(activity);
        btnNotifMode.setText("Notifikasi");
        btnNotifMode.setAllCaps(false);
        btnNotifMode.setTextSize(13f);
        btnNotifMode.setTypeface(null, android.graphics.Typeface.BOLD);
        btnNotifMode.setPadding(dp(10), dp(10), dp(10), dp(10));
        btnNotifMode.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));

        final android.widget.Button btnQsMode = new android.widget.Button(activity);
        btnQsMode.setText("QS");
        btnQsMode.setAllCaps(false);
        btnQsMode.setTextSize(13f);
        btnQsMode.setTypeface(null, android.graphics.Typeface.BOLD);
        btnQsMode.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams qsBtnLp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        qsBtnLp.leftMargin = dp(6);
        btnQsMode.setLayoutParams(qsBtnLp);

        modeBar.addView(btnNotifMode);
        modeBar.addView(btnQsMode);
        mainCol.addView(modeBar);

        // Container frame holding Layout 1 (Notifikasi) and Layout 2 (QS)
        FrameLayout shadeFrame = new FrameLayout(activity);
        shadeFrame.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        mainCol.addView(shadeFrame);

        // ================= LAYOUT 1: NOTIFIKASI =================
        final LinearLayout layoutNotif = new LinearLayout(activity);
        layoutNotif.setOrientation(LinearLayout.VERTICAL);
        layoutNotif.setLayoutParams(new FrameLayout.LayoutParams(-1, -2));

        LinearLayout notifHeader = new LinearLayout(activity);
        notifHeader.setOrientation(LinearLayout.HORIZONTAL);
        notifHeader.setGravity(android.view.Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams nhLp = new LinearLayout.LayoutParams(-1, -2);
        nhLp.bottomMargin = dp(10);
        notifHeader.setLayoutParams(nhLp);

        TextView tvNotifHeading = new TextView(activity);
        tvNotifHeading.setText("Notifikasi Masuk");
        tvNotifHeading.setTextColor(android.graphics.Color.parseColor("#F1F5F9"));
        tvNotifHeading.setTextSize(15f);
        tvNotifHeading.setTypeface(null, android.graphics.Typeface.BOLD);
        tvNotifHeading.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        notifHeader.addView(tvNotifHeading);

        android.widget.Button btnPermNotif = new android.widget.Button(activity);
        btnPermNotif.setText("Akses Notif");
        btnPermNotif.setAllCaps(false);
        btnPermNotif.setTextSize(11f);
        btnPermNotif.setTextColor(android.graphics.Color.parseColor("#93C5FD"));
        btnPermNotif.setBackground(makeA17CardBg("#1E293B", 16f, "#334155"));
        btnPermNotif.setPadding(dp(12), dp(6), dp(12), dp(6));
        btnPermNotif.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { activity.startActivity(new android.content.Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); } catch (Exception ignored) {} } });
        notifHeader.addView(btnPermNotif);

        android.widget.Button btnClearNotif = new android.widget.Button(activity);
        btnClearNotif.setText("Bersihkan");
        btnClearNotif.setAllCaps(false);
        btnClearNotif.setTextSize(11f);
        btnClearNotif.setTextColor(android.graphics.Color.parseColor("#FCA5A5"));
        btnClearNotif.setBackground(makeA17CardBg("#2A1B1D", 16f, "#45272B"));
        btnClearNotif.setPadding(dp(12), dp(6), dp(12), dp(6));
        LinearLayout.LayoutParams clrLp = new LinearLayout.LayoutParams(-2, -2);
        clrLp.leftMargin = dp(6);
        btnClearNotif.setLayoutParams(clrLp);
        notifHeader.addView(btnClearNotif);

        layoutNotif.addView(notifHeader);

        final LinearLayout notifListBox = new LinearLayout(activity);
        notifListBox.setOrientation(LinearLayout.VERTICAL);
        notifListBox.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        layoutNotif.addView(notifListBox);

        final Runnable populateNotifCards = new Runnable() {
            @Override
            public void run() {
                notifListBox.removeAllViews();
                java.util.List<String[]> items = new java.util.ArrayList<>();
                try {
                    android.content.SharedPreferences sp = activity.getSharedPreferences("signal_bungul_prefs", 0);
                    String raw = sp.getString("recent_notifications", "");
                    if (raw != null && !raw.trim().isEmpty()) {
                        for (String line : raw.split("\n")) {
                            String[] parts = line.split("\\|\\|", 3);
                            if (parts.length >= 2) {
                                items.add(new String[]{parts[0], parts[1], parts.length > 2 ? parts[2] : "Baru saja"});
                            }
                        }
                    }
                } catch (Exception ignored) {}

                if (items.isEmpty()) {
                    items.add(new String[]{"SystemUI • Signal Bungul", "Layanan notifikasi Android 17 siap memantau notifikasi masuk.", "Aktif"});
                    items.add(new String[]{"Quick Settings", "Ketuk tombol QS di atas untuk membuka 12 toggle cepat Android 17.", "Info"});
                }

                for (String[] row : items) {
                    LinearLayout card = new LinearLayout(activity);
                    card.setOrientation(LinearLayout.VERTICAL);
                    card.setBackground(makeA17CardBg("#1B1E26", 20f, "#2B303C"));
                    card.setPadding(dp(14), dp(12), dp(14), dp(12));
                    LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(-1, -2);
                    cLp.bottomMargin = dp(8);
                    card.setLayoutParams(cLp);

                    LinearLayout topRow = new LinearLayout(activity);
                    topRow.setOrientation(LinearLayout.HORIZONTAL);
                    TextView tvApp = new TextView(activity);
                    tvApp.setText(row[0]);
                    tvApp.setTextColor(android.graphics.Color.parseColor("#93C5FD"));
                    tvApp.setTextSize(11.5f);
                    tvApp.setTypeface(null, android.graphics.Typeface.BOLD);
                    tvApp.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
                    topRow.addView(tvApp);

                    TextView tvTime = new TextView(activity);
                    tvTime.setText(row[2]);
                    tvTime.setTextColor(android.graphics.Color.parseColor("#94A3B8"));
                    tvTime.setTextSize(10.5f);
                    topRow.addView(tvTime);
                    card.addView(topRow);

                    TextView tvBody = new TextView(activity);
                    tvBody.setText(row[1]);
                    tvBody.setTextColor(android.graphics.Color.parseColor("#E2E8F0"));
                    tvBody.setTextSize(13f);
                    tvBody.setPadding(0, dp(4), 0, 0);
                    card.addView(tvBody);

                    notifListBox.addView(card);
                }
            }
        };

        btnClearNotif.setOnClickListener(v -> {
            try {
                activity.getSharedPreferences("signal_bungul_prefs", 0).edit().putString("recent_notifications", "").apply();
            } catch (Exception ignored) {}
            notifListBox.removeAllViews();
            LinearLayout emptyCard = new LinearLayout(activity);
            emptyCard.setOrientation(LinearLayout.VERTICAL);
            emptyCard.setBackground(makeA17CardBg("#1B1E26", 20f, "#2B303C"));
            emptyCard.setPadding(dp(16), dp(18), dp(16), dp(18));
            TextView tvEmpty = new TextView(activity);
            tvEmpty.setText("Tidak ada notifikasi");
            tvEmpty.setTextColor(android.graphics.Color.parseColor("#94A3B8"));
            tvEmpty.setGravity(android.view.Gravity.CENTER);
            tvEmpty.setTextSize(13f);
            emptyCard.addView(tvEmpty);
            notifListBox.addView(emptyCard);
        });

        populateNotifCards.run();
        shadeFrame.addView(layoutNotif);

        // ================= LAYOUT 2: QS (ANDROID 17 STYLE) =================
        final LinearLayout layoutQs = new LinearLayout(activity);
        layoutQs.setOrientation(LinearLayout.VERTICAL);
        layoutQs.setLayoutParams(new FrameLayout.LayoutParams(-1, -2));

        // Brightness Slider Pill (Android 17 Style)
        LinearLayout brightBox = new LinearLayout(activity);
        brightBox.setOrientation(LinearLayout.VERTICAL);
        brightBox.setBackground(makeA17CardBg("#1B1E26", 22f, "#2B303C"));
        brightBox.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(-1, -2);
        brLp.bottomMargin = dp(12);
        brightBox.setLayoutParams(brLp);

        int initBright = 140;
        try {
            initBright = android.provider.Settings.System.getInt(activity.getContentResolver(), android.provider.Settings.System.SCREEN_BRIGHTNESS, 140);
        } catch (Exception ignored) {}
        final TextView tvBrightLbl = new TextView(activity);
        int pctBright = Math.max(1, Math.min(100, (initBright * 100) / 255));
        tvBrightLbl.setText("Kecerahan Layar • " + pctBright + "%");
        tvBrightLbl.setTextColor(android.graphics.Color.parseColor("#E2E8F0"));
        tvBrightLbl.setTextSize(12.5f);
        tvBrightLbl.setTypeface(null, android.graphics.Typeface.BOLD);
        tvBrightLbl.setPadding(0, 0, 0, dp(6));
        brightBox.addView(tvBrightLbl);

        android.widget.SeekBar seekBright = new android.widget.SeekBar(activity);
        seekBright.setMax(255);
        seekBright.setProgress(initBright);
        seekBright.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(android.widget.SeekBar seekBar, int progress, boolean fromUser) {
                int pVal = Math.max(5, progress);
                int pct = (pVal * 100) / 255;
                tvBrightLbl.setText("Kecerahan Layar • " + pct + "%");
                try {
                    if (android.provider.Settings.System.canWrite(activity)) {
                        android.provider.Settings.System.putInt(activity.getContentResolver(), android.provider.Settings.System.SCREEN_BRIGHTNESS, pVal);
                    }
                } catch (Exception ignored) {}
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(android.widget.SeekBar seekBar) {}
        });
        brightBox.addView(seekBright);
        layoutQs.addView(brightBox);

        // 12 Quick Settings Tiles in 2-column Android 17 capsule grid
        String[][] qsSpecs = {
            {"Wi-Fi", "Tersambung / Pengaturan", "#2563EB", "wifi"},
            {"Bluetooth", "Perangkat & Audio", "#2563EB", "bt"},
            {"Data Seluler", "5G / LTE / 10G", "#16A34A", "data"},
            {"Hotspot", "Berbagi Koneksi", "#D97706", "hotspot"},
            {"Mode Pesawat", "Semua Radio", "#7C3AED", "airplane"},
            {"Senter", "Flashlight Kamera", "#EA580C", "torch"},
            {"Hemat Baterai", "Battery Saver", "#15803D", "saver"},
            {"Jangan Ganggu", "Do Not Disturb", "#4F46E5", "dnd"},
            {"Rotasi Layar", "Auto-Rotate", "#0891B2", "rotate"},
            {"Mode Gelap", "Dark Theme", "#334155", "dark"},
            {"NFC", "Tap & Pay", "#0284C7", "nfc"},
            {"Kunci Layar", "Screen Off / Power", "#DC2626", "lock"}
        };

        final android.content.SharedPreferences qsPrefs = activity.getSharedPreferences("signal_bungul_qs_a17", 0);
        for (int r = 0; r < qsSpecs.length; r += 2) {
            LinearLayout rowBox = new LinearLayout(activity);
            rowBox.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(-1, -2);
            rLp.bottomMargin = dp(8);
            rowBox.setLayoutParams(rLp);

            for (int c = 0; c < 2; c++) {
                final int idx = r + c;
                final String title = qsSpecs[idx][0];
                final String sub = qsSpecs[idx][1];
                final String activeHex = qsSpecs[idx][2];
                final String key = qsSpecs[idx][3];
                final boolean[] activeState = {qsPrefs.getBoolean("qs_" + key, idx < 3)};

                final LinearLayout tile = new LinearLayout(activity);
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setPadding(dp(14), dp(12), dp(14), dp(12));
                LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, -2, 1.0f);
                if (c == 1) tLp.leftMargin = dp(8);
                tile.setLayoutParams(tLp);

                final TextView tvTitle = new TextView(activity);
                tvTitle.setText(title);
                tvTitle.setTextSize(13f);
                tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);

                final TextView tvStatus = new TextView(activity);
                tvStatus.setTextSize(11f);
                tvStatus.setPadding(0, dp(2), 0, 0);

                final Runnable renderTile = new Runnable() {
                    @Override
                    public void run() {
                        if (activeState[0]) {
                            tile.setBackground(makeA17CardBg(activeHex, 24f, activeHex));
                            tvTitle.setTextColor(android.graphics.Color.WHITE);
                            tvStatus.setText("Aktif • " + sub);
                            tvStatus.setTextColor(android.graphics.Color.parseColor("#F8FAFC"));
                        } else {
                            tile.setBackground(makeA17CardBg("#1B1E26", 24f, "#2B303C"));
                            tvTitle.setTextColor(android.graphics.Color.parseColor("#E2E8F0"));
                            tvStatus.setText("Nonaktif");
                            tvStatus.setTextColor(android.graphics.Color.parseColor("#94A3B8"));
                        }
                    }
                };
                renderTile.run();

                tile.addView(tvTitle);
                tile.addView(tvStatus);

                tile.setOnClickListener(v -> {
                    activeState[0] = !activeState[0];
                    qsPrefs.edit().putBoolean("qs_" + key, activeState[0]).apply();
                    renderTile.run();
                    triggerA17QsAction(key, activeState[0]);
                });

                rowBox.addView(tile);
            }
            layoutQs.addView(rowBox);
        }

        shadeFrame.addView(layoutQs);

        // Toggle between Layout 1 (Notifikasi) and Layout 2 (QS)
        final Runnable showQsLayout = new Runnable() {
            @Override
            public void run() {
                layoutQs.setVisibility(View.VISIBLE);
                layoutNotif.setVisibility(View.GONE);
                btnQsMode.setBackground(makeA17CardBg("#3B82F6", 18f, "#60A5FA"));
                btnQsMode.setTextColor(android.graphics.Color.WHITE);
                btnNotifMode.setBackground(makeA17CardBg("#00000000", 18f, "#00000000"));
                btnNotifMode.setTextColor(android.graphics.Color.parseColor("#94A3B8"));
            }
        };

        final Runnable showNotifLayout = new Runnable() {
            @Override
            public void run() {
                populateNotifCards.run();
                layoutNotif.setVisibility(View.VISIBLE);
                layoutQs.setVisibility(View.GONE);
                btnNotifMode.setBackground(makeA17CardBg("#3B82F6", 18f, "#60A5FA"));
                btnNotifMode.setTextColor(android.graphics.Color.WHITE);
                btnQsMode.setBackground(makeA17CardBg("#00000000", 18f, "#00000000"));
                btnQsMode.setTextColor(android.graphics.Color.parseColor("#94A3B8"));
            }
        };

        btnNotifMode.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { showNotifLayout.run(); } });
        btnQsMode.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { showQsLayout.run(); } });

        // Default open on Layout 2 (QS)
        showQsLayout.run();
        return rootScroll;
    }

    private android.graphics.drawable.GradientDrawable makeA17CardBg(String fillHex, float radiusDp, String strokeHex) {
        android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
        gd.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        gd.setColor(android.graphics.Color.parseColor(fillHex));
        gd.setCornerRadius(dp((int) radiusDp));
        gd.setStroke(dp(1), android.graphics.Color.parseColor(strokeHex));
        return gd;
    }

    private void triggerA17QsAction(String key, boolean enabled) {
        try {
            if ("wifi".equals(key)) {
                activity.startActivity(new android.content.Intent(android.provider.Settings.ACTION_WIFI_SETTINGS));
            } else if ("bt".equals(key)) {
                activity.startActivity(new android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS));
            } else if ("airplane".equals(key)) {
                activity.startActivity(new android.content.Intent(android.provider.Settings.ACTION_AIRPLANE_MODE_SETTINGS));
            } else if ("hotspot".equals(key)) {
                android.content.Intent it = new android.content.Intent();
                it.setComponent(new android.content.ComponentName("com.android.settings", "com.android.settings.TetherSettings"));
                activity.startActivity(it);
            } else if ("rotate".equals(key)) {
                if (android.provider.Settings.System.canWrite(activity)) {
                    android.provider.Settings.System.putInt(activity.getContentResolver(), android.provider.Settings.System.ACCELEROMETER_ROTATION, enabled ? 1 : 0);
                }
            } else if ("torch".equals(key)) {
                android.hardware.camera2.CameraManager cm = (android.hardware.camera2.CameraManager) activity.getSystemService(android.content.Context.CAMERA_SERVICE);
                if (cm != null && cm.getCameraIdList().length > 0) {
                    cm.setTorchMode(cm.getCameraIdList()[0], enabled);
                }
            } else if ("lock".equals(key) && enabled) {
                Runtime.getRuntime().exec(new String[]{"su", "-c", "input keyevent 26"});
            }
        } catch (Exception ignored) {}
    }

    public View buildEmbeddedTabsView() {
        LinearLayout wrapper = new LinearLayout(activity);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        wrapper.setPadding(0, dp(4), 0, dp(8));

        // Bar tombol tab (QS, FB, WA, YT Music, Web)
        LinearLayout tabRow = new LinearLayout(activity);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        tabRow.setGravity(Gravity.CENTER);
        tabRow.setPadding(0, dp(4), 0, dp(10));

        String[] tabTitles = {"QS", "FB", "WA", "YT Music", "Web"};
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            TextView btnTab = new TextView(activity);
            btnTab.setText(tabTitles[i]);
            btnTab.setTextSize(10.5f);
            btnTab.setTypeface(Typeface.DEFAULT_BOLD);
            btnTab.setGravity(Gravity.CENTER);
            btnTab.setPadding(dp(2), dp(8), dp(2), dp(8));
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) tp.leftMargin = dp(4);
            btnTab.setLayoutParams(tp);
            btnTab.setOnClickListener(v -> switchPage(idx));
            tabButtons[i] = btnTab;
            tabRow.addView(btnTab);
        }
        wrapper.addView(tabRow);

        // Container isi halaman tab
        FrameLayout container = new FrameLayout(activity);
        container.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(520)));

        pageViews[0] = buildTouchWizQsPage();
        pageViews[1] = buildFacebookProfilePage();
        pageViews[2] = buildWhatsAppWidgetPage();
        pageViews[3] = buildYtMusicPage();
        pageViews[4] = buildWebPlaceholderPage();

        for (int i = 0; i < 5; i++) {
            if (pageViews[i] != null) {
                pageViews[i].setLayoutParams(new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                pageViews[i].setVisibility(i == 0 ? View.VISIBLE : View.GONE);
                container.addView(pageViews[i]);
            }
        }
        wrapper.addView(container);
        updateTabStyles(0);
        return wrapper;
    }

    private View buildYtMusicPage() {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#121212"));
        root.setPadding(dp(14), dp(12), dp(14), dp(14));

        // Header YT Music
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(10));

        TextView title = new TextView(activity);
        title.setText("YT Music Player");
        title.setTextColor(Color.WHITE);
        title.setTextSize(15.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(title);

        TextView btnOpen = new TextView(activity);
        btnOpen.setText("Buka App ↗");
        btnOpen.setTextColor(Color.WHITE);
        btnOpen.setTextSize(11f);
        btnOpen.setTypeface(Typeface.DEFAULT_BOLD);
        btnOpen.setPadding(dp(10), dp(5), dp(10), dp(5));
        android.graphics.drawable.GradientDrawable openBg = new android.graphics.drawable.GradientDrawable();
        openBg.setColor(Color.parseColor("#FF0033"));
        openBg.setCornerRadius(dp(6));
        btnOpen.setBackground(openBg);
        btnOpen.setOnClickListener(v -> {
            try {
                Intent launch = activity.getPackageManager().getLaunchIntentForPackage("com.google.android.apps.youtube.music");
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    activity.startActivity(launch);
                } else {
                    Intent web = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://music.youtube.com"));
                    web.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    activity.startActivity(web);
                }
            } catch (Exception ignored) {}
        });
        header.addView(btnOpen);
        root.addView(header);

        // Kartu Utama Now Playing
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        android.graphics.drawable.GradientDrawable cardBg = new android.graphics.drawable.GradientDrawable();
        cardBg.setColor(Color.parseColor("#1C1C1E"));
        cardBg.setCornerRadius(dp(12));
        cardBg.setStroke(dp(1), Color.parseColor("#2F2F32"));
        card.setBackground(cardBg);

        // Baris Atas Kartu: Album Art (Kiri) + Info Lagu (Kanan)
        LinearLayout infoRow = new LinearLayout(activity);
        infoRow.setOrientation(LinearLayout.HORIZONTAL);
        infoRow.setGravity(Gravity.CENTER_VERTICAL);
        infoRow.setPadding(0, 0, 0, dp(10));

        final ImageView ivAlbumArt = new ImageView(activity);
        LinearLayout.LayoutParams artLp = new LinearLayout.LayoutParams(dp(74), dp(74));
        artLp.rightMargin = dp(12);
        ivAlbumArt.setLayoutParams(artLp);
        ivAlbumArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
        android.graphics.drawable.GradientDrawable artBg = new android.graphics.drawable.GradientDrawable();
        artBg.setColor(Color.parseColor("#2A2A2D"));
        artBg.setCornerRadius(dp(10));
        ivAlbumArt.setBackground(artBg);
        ivAlbumArt.setClipToOutline(true);
        ivAlbumArt.setImageResource(android.R.drawable.ic_media_play);
        infoRow.addView(ivAlbumArt);

        LinearLayout textCol = new LinearLayout(activity);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView lblBadge = new TextView(activity);
        lblBadge.setText("● NOW PLAYING");
        lblBadge.setTextColor(Color.parseColor("#FF4E45"));
        lblBadge.setTextSize(9.5f);
        lblBadge.setTypeface(Typeface.DEFAULT_BOLD);
        textCol.addView(lblBadge);

        final TextView tvTrack = new TextView(activity);
        tvTrack.setText("Belum ada lagu aktif");
        tvTrack.setTextColor(Color.WHITE);
        tvTrack.setTextSize(14.5f);
        tvTrack.setTypeface(Typeface.DEFAULT_BOLD);
        tvTrack.setMaxLines(2);
        tvTrack.setPadding(0, dp(3), 0, dp(2));
        textCol.addView(tvTrack);

        final TextView tvArtist = new TextView(activity);
        tvArtist.setText("Putar lagu di YT Music");
        tvArtist.setTextColor(Color.parseColor("#B0B0B5"));
        tvArtist.setTextSize(12f);
        tvArtist.setSingleLine(true);
        textCol.addView(tvArtist);

        infoRow.addView(textCol);
        card.addView(infoRow);

        // Baris Visualisasi Equalizer 14-Bar Dinamis
        LinearLayout eqContainer = new LinearLayout(activity);
        eqContainer.setOrientation(LinearLayout.HORIZONTAL);
        eqContainer.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams eqLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(34));
        eqLp.bottomMargin = dp(10);
        eqContainer.setLayoutParams(eqLp);
        eqContainer.setPadding(dp(8), dp(4), dp(8), dp(4));
        android.graphics.drawable.GradientDrawable eqBoxBg = new android.graphics.drawable.GradientDrawable();
        eqBoxBg.setColor(Color.parseColor("#141416"));
        eqBoxBg.setCornerRadius(dp(8));
        eqContainer.setBackground(eqBoxBg);

        final int barCount = 14;
        final View[] eqBars = new View[barCount];
        for (int b = 0; b < barCount; b++) {
            View bar = new View(activity);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(6), 1f);
            if (b > 0) blp.leftMargin = dp(4);
            bar.setLayoutParams(blp);
            android.graphics.drawable.GradientDrawable barBg = new android.graphics.drawable.GradientDrawable();
            barBg.setColor(Color.parseColor(b % 2 == 0 ? "#FF0033" : "#FF6B6B"));
            barBg.setCornerRadius(dp(3));
            bar.setBackground(barBg);
            eqBars[b] = bar;
            eqContainer.addView(bar);
        }
        card.addView(eqContainer);

        final boolean[] isPlayingFlag = {false};
        final java.util.Random rnd = new java.util.Random();
        final Runnable eqAnimator = new Runnable() {
            @Override
            public void run() {
                if (!eqContainer.isAttachedToWindow()) return;
                AudioManager am = (AudioManager) activity.getSystemService(Context.AUDIO_SERVICE);
                boolean active = (am != null && am.isMusicActive()) || isPlayingFlag[0];
                for (int b = 0; b < barCount; b++) {
                    ViewGroup.LayoutParams lp = eqBars[b].getLayoutParams();
                    lp.height = active ? dp(6 + rnd.nextInt(21)) : dp(5);
                    eqBars[b].setLayoutParams(lp);
                }
                eqContainer.postDelayed(this, 160);
            }
        };
        eqContainer.post(eqAnimator);

        // Sinkronisasi Judul, Artis, dan Album Art dari NotifListenerService
        Runnable syncTrackInfo = () -> {
            try {
                boolean found = false;
                for (android.service.notification.StatusBarNotification sbn : NotifListenerService.getCurrentNotifications()) {
                    if ("com.google.android.apps.youtube.music".equals(sbn.getPackageName())) {
                        android.app.Notification notif = sbn.getNotification();
                        android.os.Bundle extras = notif.extras;
                        CharSequence t = extras.getCharSequence(android.app.Notification.EXTRA_TITLE);
                        CharSequence sub = extras.getCharSequence(android.app.Notification.EXTRA_TEXT);
                        tvTrack.setText(t != null && t.length() > 0 ? t.toString() : "YouTube Music");
                        tvArtist.setText(sub != null && sub.length() > 0 ? sub.toString() : "Sedang diputar");

                        Bitmap artBmp = null;
                        Object bigIcon = extras.get(android.app.Notification.EXTRA_LARGE_ICON_BIG);
                        if (bigIcon instanceof Bitmap) {
                            artBmp = (Bitmap) bigIcon;
                        } else if (extras.get(android.app.Notification.EXTRA_LARGE_ICON) instanceof Bitmap) {
                            artBmp = (Bitmap) extras.get(android.app.Notification.EXTRA_LARGE_ICON);
                        } else if (notif.getLargeIcon() != null) {
                            android.graphics.drawable.Drawable d = notif.getLargeIcon().loadDrawable(activity);
                            if (d != null) {
                                int w = Math.max(d.getIntrinsicWidth(), 96);
                                int h = Math.max(d.getIntrinsicHeight(), 96);
                                artBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                                Canvas c = new Canvas(artBmp);
                                d.setBounds(0, 0, w, h);
                                d.draw(c);
                            }
                        }
                        if (artBmp != null) {
                            ivAlbumArt.setImageBitmap(artBmp);
                        } else {
                            ivAlbumArt.setImageResource(android.R.drawable.ic_media_play);
                        }
                        found = true;
                        isPlayingFlag[0] = true;
                        break;
                    }
                }
                if (!found) {
                    isPlayingFlag[0] = false;
                    tvTrack.setText("Belum ada lagu YT Music aktif");
                    tvArtist.setText("Putar lagu di YT Music atau tekan tombol kontrol");
                    ivAlbumArt.setImageResource(android.R.drawable.ic_media_play);
                }
            } catch (Exception ignored) {}
        };
        syncTrackInfo.run();

        // Tombol Kontrol Prev | Play/Pause | Next
        LinearLayout controls = new LinearLayout(activity);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);
        controls.setPadding(0, dp(2), 0, dp(6));

        String[] labels = {"⏮ Prev", "⏯ Play / Pause", "Next ⏭"};
        int[] keys = {KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_NEXT};
        for (int i = 0; i < 3; i++) {
            final int kc = keys[i];
            TextView btn = new TextView(activity);
            btn.setText(labels[i]);
            btn.setTextColor(Color.WHITE);
            btn.setTextSize(11.5f);
            btn.setTypeface(Typeface.DEFAULT_BOLD);
            btn.setGravity(Gravity.CENTER);
            btn.setPadding(dp(8), dp(9), dp(8), dp(9));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, i == 1 ? 1.3f : 1f);
            if (i > 0) bp.leftMargin = dp(8);
            btn.setLayoutParams(bp);

            android.graphics.drawable.GradientDrawable btnBg = new android.graphics.drawable.GradientDrawable();
            btnBg.setColor(Color.parseColor(i == 1 ? "#FF0033" : "#2C2C2E"));
            btnBg.setCornerRadius(dp(8));
            btn.setBackground(btnBg);

            btn.setOnClickListener(v -> {
                sendMediaKey(kc);
                v.postDelayed(syncTrackInfo, 450);
            });
            controls.addView(btn);
        }
        card.addView(controls);

        // Tombol Refresh Info & Album Art
        TextView btnSync = new TextView(activity);
        btnSync.setText("↻ Refresh Info & Album Art");
        btnSync.setTextColor(Color.parseColor("#CCCCCC"));
        btnSync.setTextSize(11f);
        btnSync.setGravity(Gravity.CENTER);
        btnSync.setPadding(0, dp(4), 0, dp(2));
        btnSync.setOnClickListener(v -> syncTrackInfo.run());
        card.addView(btnSync);

        root.addView(card);

        // Pengatur Volume Media
        LinearLayout volBox = new LinearLayout(activity);
        volBox.setOrientation(LinearLayout.VERTICAL);
        volBox.setPadding(dp(12), dp(8), dp(12), dp(8));
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vp.topMargin = dp(10);
        volBox.setLayoutParams(vp);
        volBox.setBackground(cardBg);

        TextView lblVol = new TextView(activity);
        lblVol.setText("Volume Musik");
        lblVol.setTextColor(Color.WHITE);
        lblVol.setTextSize(11.5f);
        lblVol.setTypeface(Typeface.DEFAULT_BOLD);
        volBox.addView(lblVol);

        SeekBar sbVol = new SeekBar(activity);
        try {
            AudioManager am = (AudioManager) activity.getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                sbVol.setMax(am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
                sbVol.setProgress(am.getStreamVolume(AudioManager.STREAM_MUSIC));
                sbVol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                        if (fromUser) am.setStreamVolume(AudioManager.STREAM_MUSIC, progress, 0);
                    }
                    @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                    @Override public void onStopTrackingTouch(SeekBar seekBar) {}
                });
            }
        } catch (Exception ignored) {}
        volBox.addView(sbVol);
        root.addView(volBox);

        return root;
    }

    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    private View buildWebPlaceholderPage() {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#121212"));

        // Bar Kontrol Navigasi Web
        LinearLayout navBar = new LinearLayout(activity);
        navBar.setOrientation(LinearLayout.HORIZONTAL);
        navBar.setGravity(Gravity.CENTER_VERTICAL);
        navBar.setBackgroundColor(Color.parseColor("#1E2126"));
        navBar.setPadding(dp(8), dp(6), dp(8), dp(6));

        final TextView tvUrl = new TextView(activity);
        tvUrl.setText("jav.guru");
        tvUrl.setTextColor(Color.WHITE);
        tvUrl.setTextSize(12f);
        tvUrl.setTypeface(Typeface.DEFAULT_BOLD);
        tvUrl.setSingleLine(true);
        tvUrl.setPadding(dp(6), 0, dp(6), 0);
        tvUrl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final ProgressBar pb = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));
        pb.setVisibility(View.GONE);

        final WebView wv = new WebView(activity);
        tabWebView = wv;
        wv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(520)));

        WebSettings ws = wv.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setLoadWithOverviewMode(true);
        ws.setUseWideViewPort(true);
        ws.setBuiltInZoomControls(true);
        ws.setDisplayZoomControls(false);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        ws.setCacheMode(WebSettings.LOAD_DEFAULT);
        ws.setUserAgentString("Mozilla/5.0 (Linux; Android 15; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36 DuckDuckGo/5");

        wv.setWebViewClient(new WebViewClient() {
                private final String[] adHosts = {
                    "doubleclick.net", "googlesyndication.com", "googleadservices.com",
                    "adservice.google.", "popads.net", "popcash.net", "exoclick.com",
                    "juicyads.com", "trafficjunky.com", "propellerads.com", "hilltopads.net",
                    "adsterra.com", "mgid.com", "taboola.com", "outbrain.com",
                    "revcontent.com", "bidvertiser.com", "histats.com", "yllix.com",
                    "clickadu.com", "monetag.com", "plugrush.com", "ero-advertising.com"
                };

                private boolean isAdRequest(String url) {
                    if (url == null) return false;
                    String low = url.toLowerCase(java.util.Locale.ROOT);
                    for (String h : adHosts) {
                        if (low.contains(h)) return true;
                    }
                    return false;
                }

                @Override
                public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view, android.webkit.WebResourceRequest request) {
                    if (request != null && request.getUrl() != null && isAdRequest(request.getUrl().toString())) {
                        return new android.webkit.WebResourceResponse("text/plain", "utf-8", new java.io.ByteArrayInputStream(new byte[0]));
                    }
                    return super.shouldInterceptRequest(view, request);
                }

                @Override
                public boolean shouldOverrideUrlLoading(WebView view, String url) {
                    if (isAdRequest(url)) {
                        return true;
                    }
                    if (url != null && (url.startsWith("http://") || url.startsWith("https://"))) {
                        view.loadUrl(url);
                        return true;
                    }
                    return false;
                }



            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                pb.setVisibility(View.VISIBLE);
                if (url != null) {
                    tvUrl.setText(url.replace("https://", "").replace("http://", ""));
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                pb.setVisibility(View.GONE);
                                String adCleanJs = "(function(){" +
                        "var s=document.createElement('style');" +
                        "s.innerHTML='[id*=ad],[class*=ad-],[class*=-ad],[class*=ads],[id*=ads],[class*=pop],[id*=pop],[class*=banner],[id*=banner],iframe[src*=ad]{display:none!important;visibility:hidden!important;height:0!important;}';" +
                        "document.head.appendChild(s);" +
                        "})();";
                    view.evaluateJavascript(adCleanJs, null);
}
        });

        wv.setWebChromeClient(new android.webkit.WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                pb.setProgress(newProgress);
            }
        });

        String[] navIcons = {"◀", "▶", "↻", "⌂", "↗"};
        for (int i = 0; i < navIcons.length; i++) {
            final int act = i;
            TextView btn = new TextView(activity);
            btn.setText(navIcons[i]);
            btn.setTextColor(Color.WHITE);
            btn.setTextSize(13f);
            btn.setTypeface(Typeface.DEFAULT_BOLD);
            btn.setGravity(Gravity.CENTER);
            btn.setPadding(dp(9), dp(4), dp(9), dp(4));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bp.leftMargin = dp(4);
            btn.setLayoutParams(bp);

            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setColor(Color.parseColor("#2E333B"));
            bg.setCornerRadius(dp(5));
            btn.setBackground(bg);

            btn.setOnClickListener(v -> {
                if (act == 0 && wv.canGoBack()) wv.goBack();
                else if (act == 1 && wv.canGoForward()) wv.goForward();
                else if (act == 2) wv.reload();
                else if (act == 3) wv.loadUrl("https://jav.guru");
                else if (act == 4) {
                    try {
                        String cur = wv.getUrl() != null ? wv.getUrl() : "https://jav.guru";
                        Intent ext = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(cur));
                        ext.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        activity.startActivity(ext);
                    } catch (Exception ignored) {}
                }
            });
            navBar.addView(btn);
        }

        navBar.addView(tvUrl, 0);
        root.addView(navBar);
        root.addView(pb);
        root.addView(wv);
        return root;
    }

    private int dp(int v) {
        return Math.round(v * activity.getResources().getDisplayMetrics().density);
    }
}
