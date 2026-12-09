package id.amangali.signal10g;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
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
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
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
    private TextView tvPageIndicator;
    private boolean isOpen = false;
    private int screenWidth;
    private int panelHeight;
    private float startY;
    private float startTransY;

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

        // 2. Zona Sentuh Tarik di Bagian Header Atas (Top Pull Trigger)
        View topPullZone = new View(activity);
        FrameLayout.LayoutParams triggerParams = new FrameLayout.LayoutParams(
                (int) (screenWidth * 0.65f), dp(54));
        triggerParams.gravity = Gravity.TOP | Gravity.START;
        topPullZone.setLayoutParams(triggerParams);
        topPullZone.setOnTouchListener((v, event) -> handlePullTouch(event, true));
        rootWrapper.addView(topPullZone);

        // 3. Overlay Tirai Pull-Down (Tersembunyi di atas layar saat awal)
        shadeOverlay = new FrameLayout(activity);
        shadeOverlay.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        shadeOverlay.setVisibility(View.GONE);

        dimView = new View(activity);
        dimView.setBackgroundColor(Color.parseColor("#B0000000"));
        dimView.setAlpha(0f);
        dimView.setOnClickListener(v -> closeShade());
        shadeOverlay.addView(dimView);

        shadePanel = new LinearLayout(activity);
        shadePanel.setOrientation(LinearLayout.VERTICAL);
        shadePanel.setBackgroundColor(Color.parseColor("#8A9096"));
        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, panelHeight);
        shadePanel.setLayoutParams(panelParams);
        shadePanel.setTranslationY(-panelHeight);

        // ViewPager 2 Halaman (HorizontalScrollView Paging)
        final HorizontalScrollView pager = new HorizontalScrollView(activity);
        pager.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams pagerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        pager.setLayoutParams(pagerParams);

        LinearLayout pagesRow = new LinearLayout(activity);
        pagesRow.setOrientation(LinearLayout.HORIZONTAL);
        pagesRow.addView(buildTouchWizQsPage());
        pagesRow.addView(buildFacebookProfilePage());
        pagesRow.addView(buildWhatsAppWidgetPage());
        pager.addView(pagesRow);

        pager.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                int scrollX = pager.getScrollX();
                int targetPage = Math.max(0, Math.min(2, Math.round((float) scrollX / screenWidth)));
                pager.smoothScrollTo(targetPage * screenWidth, 0);
                updateIndicator(targetPage);
                return true;
            }
            return false;
        });

        shadePanel.addView(pager);

        // Indikator Halaman (Hal 1 / Hal 2)
        tvPageIndicator = new TextView(activity);
        tvPageIndicator.setText("● Hal 1: TouchWiz QS   ○ Hal 2: Profil FB  (Geser Kiri/Kanan)");
        tvPageIndicator.setTextColor(Color.WHITE);
        tvPageIndicator.setTextSize(11f);
        tvPageIndicator.setGravity(Gravity.CENTER);
        tvPageIndicator.setBackgroundColor(Color.parseColor("#2B2E31"));
        tvPageIndicator.setPadding(0, dp(5), 0, dp(5));
        shadePanel.addView(tvPageIndicator);

        // Handle Bar Perak Khas Galaxy Young di Bagian Bawah Tirai
        shadePanel.addView(buildTouchWizBottomHandle());

        shadeOverlay.addView(shadePanel);
        rootWrapper.addView(shadeOverlay);

        return rootWrapper;
    }

    private void updateIndicator(int page) {
        if (tvPageIndicator == null) return;
        if (page == 0) {
            tvPageIndicator.setText("• Hal 1: QS   ○ Hal 2: FB   ○ Hal 3: WA  (Geser Kiri →)");
        } else if (page == 1) {
            tvPageIndicator.setText("○ Hal 1: QS   • Hal 2: FB   ○ Hal 3: WA  (← Geser →)");
        } else {
            tvPageIndicator.setText("○ Hal 1: QS   ○ Hal 2: FB   • Hal 3: WA  (← Geser Kanan)");
        }
    }

    // ==================== HALAMAN 1: QUICK SETTINGS GALAXY YOUNG ====================
    private View buildTouchWizQsPage() {
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setLayoutParams(new LinearLayout.LayoutParams(screenWidth, ViewGroup.LayoutParams.MATCH_PARENT));
        page.setBackgroundColor(Color.parseColor("#8A9096"));

        // 1. Bar Tanggal & Status Retro Hitam
        LinearLayout topStatus = new LinearLayout(activity);
        topStatus.setOrientation(LinearLayout.HORIZONTAL);
        topStatus.setBackgroundColor(Color.parseColor("#0A0A0A"));
        topStatus.setPadding(dp(10), dp(6), dp(10), dp(6));
        topStatus.setGravity(Gravity.CENTER_VERTICAL);

        String dateStr = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
        String timeStr = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());

        TextView tvDate = new TextView(activity);
        tvDate.setText(dateStr);
        tvDate.setTextColor(Color.WHITE);
        tvDate.setTextSize(15f);
        tvDate.setTypeface(Typeface.DEFAULT_BOLD);
        tvDate.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        topStatus.addView(tvDate);

        TextView tvRetroClock = new TextView(activity);
        tvRetroClock.setText("▮▮▮▯  [🔋]  " + timeStr);
        tvRetroClock.setTextColor(Color.parseColor("#E0E0E0"));
        tvRetroClock.setTextSize(14f);
        tvRetroClock.setTypeface(Typeface.DEFAULT_BOLD);
        topStatus.addView(tvRetroClock);

        // Status bar palsu dihapus agar tidak bentrok dengan status bar asli sistem

        // 2. Baris 5 Tombol Quick Settings TouchWiz (Wi-Fi, Bluetooth, GPS, Silent, Auto rotation)
        LinearLayout qsRow = new LinearLayout(activity);
        qsRow.setOrientation(LinearLayout.HORIZONTAL);
        qsRow.setBackgroundColor(Color.parseColor("#6A7076"));
        qsRow.setPadding(dp(4), dp(36), dp(4), dp(10));

        qsRow.addView(createTwTile("Wi-Fi", "📶", isWifiEnabled(), v -> {
            activity.startActivity(new Intent(Settings.Panel.ACTION_WIFI));
        }));
        qsRow.addView(createTwTile("Bluetooth", "ᛒ", isBtEnabled(), v -> {
            activity.startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
        }));
        qsRow.addView(createTwTile("GPS", "📡", isGpsEnabled(), v -> {
            activity.startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        }));
        qsRow.addView(createTwTile("Silent", "🔇", isSilentMode(), v -> {
            toggleSilent(v);
        }));
        qsRow.addView(createTwTile("Auto\nrotation", "🔄", isAutoRotate(), v -> {
            activity.startActivity(new Intent(Settings.ACTION_DISPLAY_SETTINGS));
        }));

        page.addView(qsRow);

        // 3. Baris Carrier / Operator (Emergency calls only / Nama Jaringan)
        TextView tvCarrier = new TextView(activity);
        tvCarrier.setText("Signal Bungul • TouchWiz GT-S5360 Mode");
        tvCarrier.setTextColor(Color.WHITE);
        tvCarrier.setTextSize(16f);
        tvCarrier.setBackgroundColor(Color.parseColor("#9AA0A6"));
        tvCarrier.setPadding(dp(12), dp(10), dp(12), dp(10));
        page.addView(tvCarrier);

        // 4. Header "No notifications" / Log Modul
        TextView tvNotifHeader = new TextView(activity);
        tvNotifHeader.setText("Notifications & Status");
        tvNotifHeader.setTextColor(Color.parseColor("#F0F0F0"));
        tvNotifHeader.setTextSize(13f);
        tvNotifHeader.setTypeface(Typeface.DEFAULT_BOLD);
        tvNotifHeader.setBackgroundColor(Color.parseColor("#54595E"));
        tvNotifHeader.setPadding(dp(12), dp(5), dp(12), dp(5));
        page.addView(tvNotifHeader);

        // 5. Area Abu-abu Kosong Khas TouchWiz + Info Modul
        TextView tvEmptyBody = new TextView(activity);
        tvEmptyBody.setText("No notifications\n\n• Modul LSPosed: Signal Bungul Aktif\n• Target: SystemUI Status Bar\n• Geser ke kiri untuk melihat Kartu Profil FB →");
        tvEmptyBody.setTextColor(Color.parseColor("#222528"));
        tvEmptyBody.setTextSize(13f);
        tvEmptyBody.setPadding(dp(14), dp(14), dp(14), dp(14));
        tvEmptyBody.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        page.addView(tvEmptyBody);

        return page;
    }

    private LinearLayout createTwTile(String label, String iconTxt, boolean active, View.OnClickListener onClick) {
        LinearLayout tile = new LinearLayout(activity);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(74), 1f);
        lp.setMargins(dp(2), 0, dp(2), 0);
        tile.setLayoutParams(lp);
        tile.setBackgroundColor(Color.parseColor("#5C6268"));
        tile.setPadding(dp(2), dp(4), dp(2), dp(4));

        TextView iconBox = new TextView(activity);
        iconBox.setText(iconTxt);
        iconBox.setTextColor(Color.WHITE);
        iconBox.setTextSize(18f);
        iconBox.setGravity(Gravity.CENTER);
        iconBox.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(38)));
        applyTwGlossyBg(iconBox, active);
        tile.addView(iconBox);

        TextView tvLabel = new TextView(activity);
        tvLabel.setText(label);
        tvLabel.setTextColor(active ? Color.WHITE : Color.parseColor("#D0D4D8"));
        tvLabel.setTextSize(10.5f);
        tvLabel.setGravity(Gravity.CENTER);
        tvLabel.setMaxLines(2);
        tvLabel.setPadding(0, dp(3), 0, 0);
        tile.addView(tvLabel);

        tile.setTag(iconBox);
        tile.setOnClickListener(onClick);
        return tile;
    }

    private void applyTwGlossyBg(View v, boolean active) {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                active
                        ? new int[]{Color.parseColor("#8CE02C"), Color.parseColor("#47A808")}
                        : new int[]{Color.parseColor("#9DA3A8"), Color.parseColor("#6D7378")}
        );
        gd.setCornerRadius(dp(5));
        gd.setStroke(dp(1), active ? Color.parseColor("#B5F556") : Color.parseColor("#484C50"));
        v.setBackground(gd);
    }

    // ==================== HALAMAN 2: LAYOUT PROFIL FACEBOOK ====================
    private View buildFacebookProfilePage() {
        ScrollView fbScroll = new ScrollView(activity);
        fbScroll.setLayoutParams(new LinearLayout.LayoutParams(screenWidth, ViewGroup.LayoutParams.MATCH_PARENT));
        fbScroll.setBackgroundColor(Color.WHITE);

        LinearLayout fbRoot = new LinearLayout(activity);
        fbRoot.setOrientation(LinearLayout.VERTICAL);
        fbRoot.setBackgroundColor(Color.WHITE);

        // Header Atas FB (Banner + PP Overlap)
        FrameLayout headerFrame = new FrameLayout(activity);
        headerFrame.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(225)));

        // Banner Sampul (Klik untuk ganti gambar)
        ivBanner = new ImageView(activity);
        ivBanner.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ivBanner.setBackgroundColor(Color.parseColor("#8E9297"));
        ivBanner.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(165)));
        loadSavedImage(ivBanner, "fb_banner.png", false);
        ivBanner.setOnClickListener(v -> pickImage(REQ_PICK_BANNER));
        headerFrame.addView(ivBanner);

        // Tombol Kamera Kecil di Pojok Kanan Banner
        TextView btnCamBanner = new TextView(activity);
        btnCamBanner.setText("📷 Ganti Sampul");
        btnCamBanner.setTextColor(Color.BLACK);
        btnCamBanner.setTextSize(10f);
        btnCamBanner.setPadding(dp(8), dp(4), dp(8), dp(4));
        GradientDrawable camBg = new GradientDrawable();
        camBg.setColor(Color.parseColor("#E4E6EB"));
        camBg.setCornerRadius(dp(12));
        btnCamBanner.setBackground(camBg);
        FrameLayout.LayoutParams camBannerLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        camBannerLp.gravity = Gravity.TOP | Gravity.END;
        camBannerLp.setMargins(0, dp(10), dp(10), 0);
        btnCamBanner.setLayoutParams(camBannerLp);
        btnCamBanner.setOnClickListener(v -> pickImage(REQ_PICK_BANNER));
        headerFrame.addView(btnCamBanner);

        // Lingkaran Foto Profil (Klik untuk ganti PP)
        FrameLayout ppContainer = new FrameLayout(activity);
        FrameLayout.LayoutParams ppLp = new FrameLayout.LayoutParams(dp(116), dp(116));
        ppLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        ppContainer.setLayoutParams(ppLp);

        GradientDrawable ppRing = new GradientDrawable();
        ppRing.setShape(GradientDrawable.OVAL);
        ppRing.setColor(Color.parseColor("#242526"));
        ppRing.setStroke(dp(4), Color.WHITE);
        ppContainer.setBackground(ppRing);
        ppContainer.setPadding(dp(4), dp(4), dp(4), dp(4));

        ivProfilePic = new ImageView(activity);
        ivProfilePic.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ivProfilePic.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        loadSavedImage(ivProfilePic, "fb_pp.png", true);
        ppContainer.addView(ivProfilePic);

        ppContainer.setOnClickListener(v -> pickImage(REQ_PICK_PP));
        headerFrame.addView(ppContainer);

        // Gelembung "Suasana saat ini..."
        TextView tvMood = new TextView(activity);
        tvMood.setText("Suasana saat ini...");
        tvMood.setTextColor(Color.parseColor("#65676B"));
        tvMood.setTextSize(10.5f);
        tvMood.setPadding(dp(10), dp(4), dp(10), dp(4));
        GradientDrawable moodBg = new GradientDrawable();
        moodBg.setColor(Color.WHITE);
        moodBg.setCornerRadius(dp(14));
        moodBg.setStroke(dp(1), Color.parseColor("#DADDE1"));
        tvMood.setBackground(moodBg);
        FrameLayout.LayoutParams moodLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        moodLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        moodLp.setMargins(0, dp(88), 0, 0);
        tvMood.setLayoutParams(moodLp);
        headerFrame.addView(tvMood);

        fbRoot.addView(headerFrame);

        // Nama Akun FB (Klik langsung buka App Facebook)
        TextView tvFbName = new TextView(activity);
        tvFbName.setText("Sedang Mengetik");
        tvFbName.setTextColor(Color.parseColor("#050505"));
        tvFbName.setTextSize(21f);
        tvFbName.setTypeface(Typeface.DEFAULT_BOLD);
        tvFbName.setGravity(Gravity.CENTER);
        tvFbName.setPadding(dp(16), dp(6), dp(16), dp(2));
        tvFbName.setOnClickListener(v -> openFacebookApp());
        fbRoot.addView(tvFbName);

        TextView tvFriends = new TextView(activity);
        tvFriends.setText("788 teman  •  Ketuk nama untuk buka Facebook ↗");
        tvFriends.setTextColor(Color.parseColor("#65676B"));
        tvFriends.setTextSize(12.5f);
        tvFriends.setTypeface(Typeface.DEFAULT_BOLD);
        tvFriends.setGravity(Gravity.CENTER);
        tvFriends.setPadding(dp(16), 0, dp(16), dp(10));
        tvFriends.setOnClickListener(v -> openFacebookApp());
        fbRoot.addView(tvFriends);

        // Baris Tombol "Tambahkan ke cerita" & "Edit profil"
        LinearLayout btnRow = new LinearLayout(activity);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setPadding(dp(14), dp(4), dp(14), dp(10));

        TextView btnStory = new TextView(activity);
        btnStory.setText("+ Tambahkan ke cerita");
        btnStory.setTextColor(Color.WHITE);
        btnStory.setTextSize(12.5f);
        btnStory.setTypeface(Typeface.DEFAULT_BOLD);
        btnStory.setGravity(Gravity.CENTER);
        btnStory.setPadding(dp(8), dp(8), dp(8), dp(8));
        GradientDrawable blueBtn = new GradientDrawable();
        blueBtn.setColor(Color.parseColor("#0866FF"));
        blueBtn.setCornerRadius(dp(6));
        btnStory.setBackground(blueBtn);
        LinearLayout.LayoutParams b1Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f);
        b1Lp.setMargins(0, 0, dp(6), 0);
        btnStory.setLayoutParams(b1Lp);
        btnStory.setOnClickListener(v -> openFacebookApp());
        btnRow.addView(btnStory);

        TextView btnEdit = new TextView(activity);
        btnEdit.setText("✎ Edit profil");
        btnEdit.setTextColor(Color.parseColor("#050505"));
        btnEdit.setTextSize(12.5f);
        btnEdit.setTypeface(Typeface.DEFAULT_BOLD);
        btnEdit.setGravity(Gravity.CENTER);
        btnEdit.setPadding(dp(8), dp(8), dp(8), dp(8));
        GradientDrawable grayBtn = new GradientDrawable();
        grayBtn.setColor(Color.parseColor("#E4E6EB"));
        grayBtn.setCornerRadius(dp(6));
        btnEdit.setBackground(grayBtn);
        btnEdit.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f));
        btnEdit.setOnClickListener(v -> pickImage(REQ_PICK_PP));
        btnRow.addView(btnEdit);

        fbRoot.addView(btnRow);

        // Info Profil Terkunci
        TextView tvLock = new TextView(activity);
        tvLock.setText("🛡️  Anda mengunci profil Anda");
        tvLock.setTextColor(Color.parseColor("#050505"));
        tvLock.setTextSize(13f);
        tvLock.setTypeface(Typeface.DEFAULT_BOLD);
        tvLock.setPadding(dp(16), dp(6), dp(16), dp(10));
        fbRoot.addView(tvLock);

        // Bagian Sekilas
        TextView tvSekilasTitle = new TextView(activity);
        tvSekilasTitle.setText("Sekilas");
        tvSekilasTitle.setTextColor(Color.parseColor("#050505"));
        tvSekilasTitle.setTextSize(15f);
        tvSekilasTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tvSekilasTitle.setPadding(dp(16), dp(6), dp(16), dp(6));
        fbRoot.addView(tvSekilasTitle);

        String[] bioItems = new String[]{
                "📍  Tinggal di Satui, Kalimantan Selatan, Indonesia",
                "🏠  Dari Satui, Kalimantan Selatan, Indonesia",
                "💕  Menikah dengan Yuliana",
                "👨‍👩‍👧‍👦  7 anggota keluarga",
                "💬  Berbicara Bahasa Banjar dan Bahasa Indonesia"
        };
        for (String item : bioItems) {
            TextView tvBio = new TextView(activity);
            tvBio.setText(item);
            tvBio.setTextColor(Color.parseColor("#050505"));
            tvBio.setTextSize(13f);
            tvBio.setPadding(dp(16), dp(4), dp(16), dp(4));
            fbRoot.addView(tvBio);
        }

        View bottomSpacer = new View(activity);
        bottomSpacer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(20)));
        fbRoot.addView(bottomSpacer);

        fbScroll.addView(fbRoot);
        return fbScroll;
    }

    // ==================== HANDLE BAR PERAK TOUCHWIZ ====================
    private View buildTouchWizBottomHandle() {
        LinearLayout handle = new LinearLayout(activity);
        handle.setOrientation(LinearLayout.VERTICAL);
        handle.setGravity(Gravity.CENTER);
        handle.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(28)));

        GradientDrawable silverGrad = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#E8ECEF"), Color.parseColor("#A4AAB0")}
        );
        handle.setBackground(silverGrad);

        TextView grip = new TextView(activity);
        grip.setText("≡");
        grip.setTextColor(Color.parseColor("#5A6066"));
        grip.setTextSize(18f);
        grip.setGravity(Gravity.CENTER);
        handle.addView(grip);

        handle.setOnTouchListener((v, event) -> handlePullTouch(event, false));
        handle.setOnClickListener(v -> closeShade());
        return handle;
    }

    // ==================== GESTUR TARIK & ANIMASI ====================
    private boolean handlePullTouch(MotionEvent event, boolean openingFromTop) {
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                startY = event.getRawY();
                if (openingFromTop && !isOpen) {
                    shadeOverlay.setVisibility(View.VISIBLE);
                    shadePanel.setTranslationY(-panelHeight);
                }
                startTransY = shadePanel.getTranslationY();
                return true;

            case MotionEvent.ACTION_MOVE:
                float dy = event.getRawY() - startY;
                float newY = Math.max(-panelHeight, Math.min(0f, startTransY + dy));
                shadePanel.setTranslationY(newY);
                float progress = 1f - (Math.abs(newY) / panelHeight);
                dimView.setAlpha(progress);
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                float currentY = shadePanel.getTranslationY();
                if (openingFromTop) {
                    if (currentY > -panelHeight * 0.85f) {
                        openShade();
                    } else {
                        closeShade();
                    }
                } else {
                    if (currentY < -panelHeight * 0.15f) {
                        closeShade();
                    } else {
                        openShade();
                    }
                }
                return true;
        }
        return false;
    }

    public void openShade() {
        isOpen = true;
        shadeOverlay.setVisibility(View.VISIBLE);
        shadePanel.animate().translationY(0f).setDuration(260)
                .setInterpolator(new DecelerateInterpolator()).start();
        dimView.animate().alpha(1f).setDuration(260).start();
    }

    public void closeShade() {
        isOpen = false;
        shadePanel.animate().translationY(-panelHeight).setDuration(230)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> shadeOverlay.setVisibility(View.GONE)).start();
        dimView.animate().alpha(0f).setDuration(230).start();
    }

    // ==================== AKSI FACEBOOK & PILIH GAMBAR GALERI ====================
    private void openFacebookApp() {
        try {
            Intent fbIntent = activity.getPackageManager().getLaunchIntentForPackage("com.facebook.katana");
            if (fbIntent != null) {
                activity.startActivity(fbIntent);
            } else {
                activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.facebook.com/")));
            }
        } catch (Exception e) {
            Toast.makeText(activity, "Membuka Facebook...", Toast.LENGTH_SHORT).show();
        }
    }

    private void pickImage(int reqCode) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        activity.startActivityForResult(Intent.createChooser(intent, "Pilih Gambar"), reqCode);
    }

    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        if (requestCode == REQ_PICK_BANNER) {
            saveAndDisplayImage(data.getData(), "fb_banner.png", ivBanner, false);
        } else if (requestCode == REQ_PICK_PP) {
            saveAndDisplayImage(data.getData(), "fb_pp.png", ivProfilePic, true);
        }
    }

    private void saveAndDisplayImage(Uri uri, String fileName, ImageView target, boolean circular) {
        try (InputStream in = activity.getContentResolver().openInputStream(uri)) {
            Bitmap bmp = BitmapFactory.decodeStream(in);
            if (bmp == null) return;
            File outFile = new File(activity.getFilesDir(), fileName);
            try (FileOutputStream out = new FileOutputStream(outFile)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 95, out);
            }
            if (target != null) {
                target.setImageBitmap(circular ? toCircleBitmap(bmp) : bmp);
            }
            Toast.makeText(activity, "Gambar berhasil diperbarui!", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(activity, "Gagal memuat gambar", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadSavedImage(ImageView target, String fileName, boolean circular) {
        File f = new File(activity.getFilesDir(), fileName);
        if (f.exists()) {
            Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath());
            if (bmp != null) {
                target.setImageBitmap(circular ? toCircleBitmap(bmp) : bmp);
            }
        }
    }

    private Bitmap toCircleBitmap(Bitmap src) {
        int size = Math.min(src.getWidth(), src.getHeight());
        Bitmap cropped = Bitmap.createBitmap(src, (src.getWidth() - size) / 2, (src.getHeight() - size) / 2, size, size);
        Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Rect rect = new Rect(0, 0, size, size);
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint);
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        canvas.drawBitmap(cropped, rect, rect, paint);
        return output;
    }

    // ==================== CEK STATUS TOGGLE TOUCHWIZ ====================
    private boolean isWifiEnabled() {
        try {
            WifiManager wm = (WifiManager) activity.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            return wm != null && wm.isWifiEnabled();
        } catch (Exception e) {
            return true;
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
            return true;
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
            return true;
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

    // ==================== HALAMAN 3: WIDGET WHATSAPP INTERAKTIF ====================
    private View buildWhatsAppWidgetPage() {
        android.content.SharedPreferences waPrefs = activity.getSharedPreferences("wa_widget_prefs", android.content.Context.MODE_PRIVATE);

        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setLayoutParams(new LinearLayout.LayoutParams(screenWidth, ViewGroup.LayoutParams.MATCH_PARENT));
        page.setBackgroundColor(Color.parseColor("#ECE5DD"));

        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setBackgroundColor(Color.parseColor("#075E54"));
        header.setPadding(dp(16), dp(36), dp(16), dp(14));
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
        btnOpenApp.setOnClickListener(v -> {
            try {
                Intent launch = activity.getPackageManager().getLaunchIntentForPackage("com.whatsapp");
                if (launch != null) {
                    activity.startActivity(launch);
                } else {
                    activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/")));
                }
            } catch (Exception e) {
                Toast.makeText(activity, "WhatsApp tidak ditemukan", Toast.LENGTH_SHORT).show();
            }
        });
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
                try {
                    String url = "https://api.whatsapp.com/send?phone=" + targetNum + "&text=" + Uri.encode(targetMsg);
                    activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception e) {
                    Toast.makeText(activity, "Gagal membuka chat WhatsApp", Toast.LENGTH_SHORT).show();
                }
            });

            card.setOnLongClickListener(v -> {
                android.app.AlertDialog.Builder dlg = new android.app.AlertDialog.Builder(activity);
                dlg.setTitle("Edit Pintasan WhatsApp #" + (idx + 1));
                LinearLayout box = new LinearLayout(activity);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setPadding(dp(20), dp(10), dp(20), dp(10));

                android.widget.EditText etName = new android.widget.EditText(activity);
                etName.setHint("Nama Kontak");
                etName.setText(waPrefs.getString("name_" + idx, defNames[idx]));
                box.addView(etName);

                android.widget.EditText etNum = new android.widget.EditText(activity);
                etNum.setHint("Nomor WA (awal 62, cth: 628123456789)");
                etNum.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
                etNum.setText(waPrefs.getString("num_" + idx, defNums[idx]));
                box.addView(etNum);

                android.widget.EditText etMsg = new android.widget.EditText(activity);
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

        android.widget.EditText etDirectNum = new android.widget.EditText(activity);
        etDirectNum.setHint("Nomor tujuan (cth: 0812xxxx atau 62812xxxx)");
        etDirectNum.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        etDirectNum.setTextColor(Color.parseColor("#111B21"));
        directBox.addView(etDirectNum);

        android.widget.EditText etDirectMsg = new android.widget.EditText(activity);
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
            String txt = etDirectMsg.getText().toString().trim();
            try {
                String url = "https://api.whatsapp.com/send?phone=" + raw + "&text=" + Uri.encode(txt);
                activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Exception e) {
                Toast.makeText(activity, "Gagal membuka WhatsApp", Toast.LENGTH_SHORT).show();
            }
        });
        directBox.addView(btnSendDirect);
        content.addView(directBox);

        scroll.addView(content);
        page.addView(scroll);
        return page;
    }

    private int dp(int v) {
        return Math.round(v * activity.getResources().getDisplayMetrics().density);
    }
}
