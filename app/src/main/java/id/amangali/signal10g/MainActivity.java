package id.amangali.signal10g;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.AnimationSet;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.TranslateAnimation;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

/* JADX INFO: loaded from: classes.dex */
public class MainActivity extends Activity {
    private android.widget.ImageView[] dockIcons4 = new android.widget.ImageView[4];
    private android.widget.TextView[] dockLabels4 = new android.widget.TextView[4];
    private android.widget.Button tabBtnQs;
    private android.widget.FrameLayout frameLayoutRef;
    private android.view.View pageQs;
    private android.view.View pageFb;
    private android.view.View pageWa;
    private android.view.View pageYt;
    private android.view.View pageJav;
    private android.view.View liveApplyBtnRef;
    private android.widget.TextView[] dockLabels = new android.widget.TextView[5];
    private android.widget.ImageView[] dockIcons = new android.widget.ImageView[5];

    private TouchWizShadeHelper shadeHelper;
    private static final String ACTION_UPDATE_CONFIG = "id.amangali.signalbungul.ACTION_UPDATE_CONFIG";
    private static final String KEY_COLOR = "custom_signal_color";
    private static final String KEY_HIDE_VOLTE = "hide_volte_icon";
    private static final String KEY_LABEL = "custom_signal_text";
    private static final String KEY_NET_ENABLE = "net_speed_enable";
    private static final String KEY_NET_HIDE_IDLE = "net_speed_hide_idle";
    private static final String KEY_NET_MODE = "net_speed_mode";
    private static final String KEY_NET_SIZE = "net_speed_size";
    private static final String KEY_NET_UNIT = "net_speed_unit";
    private static final String KEY_SIZE = "custom_signal_size";
    private static final String KEY_STYLE = "custom_signal_style";
    private static final String PREFS_NAME = "signal_prefs";
    private int currentTab = 0;
    private ScrollView pageExtra;
    private ScrollView pageSignal;
    private Button tabBtnExtra;
    private Button tabBtnSignal;

    private SharedPreferences getPrefs() {
        try {
            return getSharedPreferences("signal_prefs", 1);
        } catch (SecurityException unused) {
            return getSharedPreferences("signal_prefs", 0);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyLiveUpdate() {
        Intent intent = new Intent("id.amangali.signalbungul.ACTION_UPDATE_CONFIG");
        intent.setPackage("com.android.systemui");
        sendBroadcast(intent);
    }

    private GradientDrawable makeRoundedBg(String str, float f) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(Color.parseColor(str));
        gradientDrawable.setCornerRadius(f * getResources().getDisplayMetrics().density);
        return gradientDrawable;
    }

    private LinearLayout makeCardContainer() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(makeRoundedBg("#1E1B18", 22.0f));
        linearLayout.setPadding(42, 38, 42, 42);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.setMargins(0, 0, 0, 24);
        linearLayout.setLayoutParams(layoutParams);
        return linearLayout;
    }

    private TextView makeCardTitle(String str, String str2) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextColor(Color.parseColor("#F5EFEA"));
        textView.setTextSize(17.0f);
        textView.setTypeface(null, 1);
        textView.setPadding(0, 0, 0, str2 != null ? 4 : 18);
        return textView;
    }

    private TextView makeSubLabel(String str) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextColor(Color.parseColor("#B8AFA6"));
        textView.setTextSize(13.0f);
        textView.setPadding(0, 0, 0, 18);
        return textView;
    }

    private TextView makeFieldLabel(String str) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextColor(Color.parseColor("#E6DFD8"));
        textView.setTextSize(14.0f);
        textView.setTypeface(null, 1);
        textView.setPadding(0, 20, 0, 10);
        return textView;
    }

    private Button makePillButton(String str, String str2, String str3) {
        Button button = new Button(this);
        button.setText(str);
        button.setAllCaps(false);
        button.setTextColor(Color.parseColor(str3));
        button.setTextSize(13.5f);
        button.setTypeface(null, 1);
        button.setBackground(makeRoundedBg(str2, 16.0f));
        button.setPadding(26, 20, 26, 20);
        return button;
    }

        private android.graphics.drawable.Drawable makeDockCustomIcon(int idx) {
        int size = 64;
        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c = new android.graphics.Canvas(bmp);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        if (idx == 0) {
            p.setColor(android.graphics.Color.parseColor("#66BB6A"));
            float r = 5f;
            c.drawRoundRect(new android.graphics.RectF(8, 8, 29, 29), r, r, p);
            c.drawRoundRect(new android.graphics.RectF(35, 8, 56, 29), r, r, p);
            c.drawRoundRect(new android.graphics.RectF(8, 35, 29, 56), r, r, p);
            c.drawRoundRect(new android.graphics.RectF(35, 35, 56, 56), r, r, p);
        } else if (idx == 1) {
            p.setColor(android.graphics.Color.parseColor("#1877F2"));
            c.drawCircle(32, 32, 24, p);
            p.setColor(android.graphics.Color.WHITE);
            p.setTextSize(34f);
            p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            p.setTextAlign(android.graphics.Paint.Align.CENTER);
            c.drawText("f", 33, 44, p);
        } else if (idx == 2) {
            p.setColor(android.graphics.Color.parseColor("#25D366"));
            c.drawCircle(32, 32, 24, p);
            p.setColor(android.graphics.Color.WHITE);
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setStrokeWidth(5.5f);
            p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            c.drawArc(new android.graphics.RectF(18, 18, 46, 46), 135, 180, false, p);
        } else if (idx == 3) {
            p.setColor(android.graphics.Color.parseColor("#FF0033"));
            c.drawCircle(32, 32, 24, p);
            p.setColor(android.graphics.Color.WHITE);
            android.graphics.Path tri = new android.graphics.Path();
            tri.moveTo(26, 21);
            tri.lineTo(46, 32);
            tri.lineTo(26, 43);
            tri.close();
            c.drawPath(tri, p);
        } else {
            p.setColor(android.graphics.Color.parseColor("#4FC3F7"));
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setStrokeWidth(4.5f);
            c.drawCircle(32, 32, 22, p);
            c.drawLine(10, 32, 54, 32, p);
            c.drawOval(new android.graphics.RectF(21, 10, 43, 54), p);
        }
        return new android.graphics.drawable.BitmapDrawable(getResources(), bmp);
    }

    private android.graphics.drawable.Drawable makeFourDockIcon(int idx) {
        int size = 96;
        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c = new android.graphics.Canvas(bmp);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        if (idx == 0) {
            p.setColor(android.graphics.Color.parseColor("#1877F2"));
            c.drawCircle(48, 48, 40, p);
            p.setColor(android.graphics.Color.WHITE);
            p.setTextSize(54f);
            p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            p.setTextAlign(android.graphics.Paint.Align.CENTER);
            c.drawText("f", 49, 67, p);
        } else if (idx == 1) {
            p.setColor(android.graphics.Color.parseColor("#25D366"));
            c.drawCircle(48, 48, 40, p);
            p.setColor(android.graphics.Color.WHITE);
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setStrokeWidth(8.5f);
            p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            c.drawArc(new android.graphics.RectF(28, 28, 68, 68), 135, 180, false, p);
        } else if (idx == 2) {
            p.setColor(android.graphics.Color.parseColor("#FF0033"));
            c.drawCircle(48, 48, 40, p);
            p.setColor(android.graphics.Color.WHITE);
            android.graphics.Path tri = new android.graphics.Path();
            tri.moveTo(40, 30);
            tri.lineTo(72, 48);
            tri.lineTo(40, 66);
            tri.close();
            c.drawPath(tri, p);
        } else {
            p.setColor(android.graphics.Color.parseColor("#4FC3F7"));
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setStrokeWidth(7f);
            c.drawCircle(48, 48, 36, p);
            c.drawLine(12, 48, 84, 48, p);
            c.drawOval(new android.graphics.RectF(30, 12, 66, 84), p);
        }
        return new android.graphics.drawable.BitmapDrawable(getResources(), bmp);
    }

    private void forceApplySignalNow(String labelToast) {
        try {
            android.content.SharedPreferences prefs = getPrefs();
            String currentSig = null;
            if (prefs != null) {
                currentSig = prefs.getString("signal_text", null);
                if (currentSig == null) {
                    currentSig = prefs.getString("custom_signal_text", null);
                }
                if (currentSig == null) {
                    currentSig = prefs.getString("signal_label", "5G+");
                }
            }
            if (currentSig == null || currentSig.trim().isEmpty()) {
                currentSig = "5G+";
            }

            if (prefs != null) {
                android.content.SharedPreferences.Editor ed = prefs.edit();
                ed.putString("signal_text", currentSig);
                ed.putString("custom_signal_text", currentSig);
                ed.putLong("last_live_apply_ts", System.currentTimeMillis());
                ed.commit();
            }

            String[] actions = new String[] {
                "id.amangali.signal10g.ACTION_APPLY_SIGNAL",
                "id.amangali.signal10g.ACTION_REFRESH_SIGNAL",
                "id.amangali.signal10g.UPDATE_SIGNAL",
                "id.amangali.signalbungul.ACTION_APPLY_SIGNAL",
                "id.amangali.signalbungul.UPDATE_SIGNAL",
                "android.intent.action.CONFIGURATION_CHANGED"
            };
            for (String act : actions) {
                android.content.Intent br = new android.content.Intent(act);
                br.putExtra("signal_text", currentSig);
                br.putExtra("custom_signal_text", currentSig);
                br.putExtra("ts", System.currentTimeMillis());
                try {
                    br.addFlags(android.content.Intent.FLAG_RECEIVER_INCLUDE_BACKGROUND);
                } catch (Exception ignored) {}
                sendBroadcast(br);
            }

            if (labelToast != null && !labelToast.isEmpty()) {
                android.widget.Toast.makeText(MainActivity.this, labelToast + " (" + currentSig + ")", android.widget.Toast.LENGTH_SHORT).show();
            }
        } catch (Exception ignored) {}
    }

    private android.widget.Button buildLiveApplyActionButton() {
        android.widget.Button btn = new android.widget.Button(this);
        btn.setText("⚡ APPLY LIVE (TERAPKAN SEKARANG)");
        btn.setAllCaps(true);
        btn.setTextSize(12.5f);
        btn.setTypeface(null, android.graphics.Typeface.BOLD);
        btn.setTextColor(android.graphics.Color.WHITE);
        btn.setBackground(makeRoundedBg("#1B5E20", 18.0f));
        btn.setPadding(24, 22, 24, 22);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 14, 0, 16);
        btn.setLayoutParams(lp);
        btn.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                forceApplySignalNow("APPLY LIVE diterapkan");
            }
        });
        return btn;
    }

    private void switchTab(int i, boolean z) {
        if (i < 0) i = 0;
        if (i > 6) i = 6;
        int prev = this.currentTab;
        boolean forward = i > prev;
        this.currentTab = i;

        android.view.View[] pages = new android.view.View[]{
            this.pageSignal, this.pageExtra, pageQs, pageFb, pageWa, pageYt, pageJav
        };
        for (int idx = 0; idx < pages.length; idx++) {
            android.view.View pView = pages[idx];
            if (pView != null) {
                if (pView.getParent() == null && frameLayoutRef != null) {
                    frameLayoutRef.addView(pView, new android.widget.FrameLayout.LayoutParams(-1, -1));
                }
                if (idx == i) {
                    pView.setVisibility(android.view.View.VISIBLE);
                    pView.bringToFront();
                } else {
                    pView.setVisibility(android.view.View.GONE);
                }
            }
        }

        if (liveApplyBtnRef != null) {
            liveApplyBtnRef.setVisibility(i <= 1 ? android.view.View.VISIBLE : android.view.View.GONE);
            if (i <= 1) liveApplyBtnRef.bringToFront();
        }

        if (this.tabBtnSignal != null) {
            boolean act = (i == 0);
            this.tabBtnSignal.setBackground(makeRoundedBg(act ? "#2E7D32" : "#00000000", 14.0f));
            this.tabBtnSignal.setTextColor(act ? -1 : android.graphics.Color.parseColor("#B8AFA6"));
        }
        if (this.tabBtnExtra != null) {
            boolean act = (i == 1);
            this.tabBtnExtra.setBackground(makeRoundedBg(act ? "#2E7D32" : "#00000000", 14.0f));
            this.tabBtnExtra.setTextColor(act ? -1 : android.graphics.Color.parseColor("#B8AFA6"));
        }
        if (this.tabBtnQs != null) {
            boolean act = (i == 2);
            this.tabBtnQs.setBackground(makeRoundedBg(act ? "#2E7D32" : "#00000000", 14.0f));
            this.tabBtnQs.setTextColor(act ? -1 : android.graphics.Color.parseColor("#B8AFA6"));
        }

        if (dockLabels4 != null && dockIcons4 != null) {
            for (int d = 0; d < dockLabels4.length; d++) {
                boolean active = (i == d + 3);
                if (dockLabels4[d] != null) {
                    dockLabels4[d].setTextColor(active
                            ? android.graphics.Color.parseColor("#66BB6A")
                            : android.graphics.Color.parseColor("#B8AFA6"));
                }
                if (dockIcons4[d] != null) {
                    dockIcons4[d].setAlpha(active ? 1.0f : 0.82f);
                }
            }
        }
    }

private void playSlideAnimation(View view, boolean z) {
        AnimationSet animationSet = new AnimationSet(true);
        animationSet.setInterpolator(new DecelerateInterpolator());
        animationSet.setDuration(240L);
        TranslateAnimation translateAnimation = new TranslateAnimation(1, z ? 0.18f : -0.18f, 1, 0.0f, 1, 0.0f, 1, 0.0f);
        AlphaAnimation alphaAnimation = new AlphaAnimation(0.25f, 1.0f);
        animationSet.addAnimation(translateAnimation);
        animationSet.addAnimation(alphaAnimation);
        view.startAnimation(animationSet);
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        requestWindowFeature(1);
        final SharedPreferences prefs = getPrefs();
        String string = prefs.getString("custom_signal_text", "10G");
        int i = prefs.getInt("custom_signal_size", 105);
        String string2 = prefs.getString("custom_signal_color", "#FFFFFF");
        int[] iArr = {prefs.getInt("custom_signal_style", 0)};
        boolean z = prefs.getBoolean("hide_volte_icon", false);
        boolean z2 = prefs.getBoolean("net_speed_enable", true);
        final int[] iArr2 = {prefs.getInt("net_speed_mode", 1)};
        final int[] iArr3 = {prefs.getInt("net_speed_unit", 0)};
        int i2 = prefs.getInt("net_speed_size", 9);
        boolean z3 = prefs.getBoolean("net_speed_hide_idle", false);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(Color.parseColor("#141210"));
        linearLayout.setPadding(40, 44, 40, 24);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.setPadding(4, 0, 4, 20);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(1);
        linearLayout3.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView textView = new TextView(this);
        textView.setText("Signal Bungul");
        String str = "#F5EFEA";
        textView.setTextColor(Color.parseColor("#F5EFEA"));
        textView.setTextSize(24.0f);
        textView.setTypeface(null, 1);
        linearLayout3.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText("v3.1 • Build Signature: fisbot_69");
        textView2.setTextColor(Color.parseColor("#A5D6A7"));
        textView2.setTextSize(12.5f);
        textView2.setTypeface(null, 1);
        textView2.setPadding(0, 4, 0, 0);
        linearLayout3.addView(textView2);
        linearLayout2.addView(linearLayout3);
        Button buttonMakePillButton = makePillButton("↻ SystemUI", "#3A2323", "#FF8A80");
        buttonMakePillButton.setTextSize(12.5f);
        buttonMakePillButton.setPadding(26, 18, 26, 18);
        buttonMakePillButton.setOnClickListener(new View.OnClickListener() { // from class: id.amangali.signalbungul.MainActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayout2.addView(buttonMakePillButton);
        linearLayout.addView(linearLayout2);
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(0);
        linearLayout4.setBackground(makeRoundedBg("#221E1B", 18.0f));
        linearLayout4.setPadding(10, 10, 10, 10);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.setMargins(0, 0, 0, 22);
        linearLayout4.setLayoutParams(layoutParams);
        Button buttonMakePillButton2 = makePillButton("Signal Bungul", "#2E7D32", "#FFFFFF");
        this.tabBtnSignal = buttonMakePillButton2;
        buttonMakePillButton2.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.tabBtnSignal.setOnClickListener(new View.OnClickListener() { // from class: id.amangali.signalbungul.MainActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$onCreate$1(view);
            }
        });
        Button buttonMakePillButton3 = makePillButton("Extra", "#00000000", "#B8AFA6");
        this.tabBtnExtra = buttonMakePillButton3;
        buttonMakePillButton3.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.tabBtnExtra.setOnClickListener(new View.OnClickListener() { // from class: id.amangali.signalbungul.MainActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayout4.addView(this.tabBtnSignal);
        linearLayout4.addView(this.tabBtnExtra);
        Button btnQsTop = makePillButton("QS", "#00000000", "#B8AFA6");
        this.tabBtnQs = btnQsTop;
        btnQsTop.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        btnQsTop.setOnClickListener(new android.view.View.OnClickListener() { @Override public void onClick(android.view.View v) { switchTab(2, true); } });
        linearLayout4.addView(btnQsTop);
        android.widget.HorizontalScrollView topTabScroll = new android.widget.HorizontalScrollView(this);
        topTabScroll.setHorizontalScrollBarEnabled(false);
        topTabScroll.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));


        for (int tIdx = 0; tIdx < 6; tIdx++) {
            final int targetIdx = tIdx;
            android.widget.TextView tvTab = new android.widget.TextView(this);
            tvTab.setTextSize(11.5f);
            tvTab.setTypeface(null, android.graphics.Typeface.BOLD);
            tvTab.setGravity(android.view.Gravity.CENTER);
            tvTab.setSingleLine(true);
            tvTab.setPadding(28, 18, 28, 18);
            LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(-2, -2);
            if (tIdx > 0) tLp.leftMargin = 12;
            tvTab.setLayoutParams(tLp);
            tvTab.setOnClickListener(new android.view.View.OnClickListener() { @Override public void onClick(android.view.View v) { switchTab(targetIdx, true); } });
        }
        linearLayout.addView(linearLayout4);
        FrameLayout frameLayout = new FrameLayout(this);
        this.frameLayoutRef = frameLayout;
        frameLayout.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1.0f));
        ScrollView scrollView = new ScrollView(this);
        this.pageSignal = scrollView;
        scrollView.setVerticalScrollBarEnabled(false);
        LinearLayout linearLayout5 = new LinearLayout(this);
        linearLayout5.setOrientation(1);
        LinearLayout linearLayoutMakeCardContainer = makeCardContainer();
        linearLayoutMakeCardContainer.addView(makeCardTitle("Ikon & Teks Jaringan", "Ubah indikator 4G/LTE menjadi 5G+ hingga 10G"));
        final EditText editText = new EditText(this);
        editText.setText(string);
        editText.setHint("Teks bebas (misal: 5G+, 6G, 10G)");
        editText.setTextColor(-1);
        editText.setHintTextColor(Color.parseColor("#8C8279"));
        String str2 = "#2A2521";
        editText.setBackground(makeRoundedBg("#2A2521", 14.0f));
        editText.setPadding(30, 22, 30, 22);
        linearLayoutMakeCardContainer.addView(editText);
        HorizontalScrollView horizontalScrollView = new HorizontalScrollView(this);
        horizontalScrollView.setHorizontalScrollBarEnabled(false);
        horizontalScrollView.setPadding(0, 16, 0, 4);
        LinearLayout linearLayout6 = new LinearLayout(this);
        linearLayout6.setOrientation(0);
        String[] strArr = {"5G", "5G+", "5G UC", "6G", "7G", "8G", "9G", "10G"};
        int i3 = 0;
        while (i3 < 8) {
            final String str3 = strArr[i3];
            Button buttonMakePillButton4 = makePillButton(str3, "#2E2924", str);
            String[] strArr2 = strArr;
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, -2);
            layoutParams2.setMargins(0, 0, 12, 0);
            buttonMakePillButton4.setLayoutParams(layoutParams2);
            buttonMakePillButton4.setOnClickListener(new View.OnClickListener() { // from class: id.amangali.signalbungul.MainActivity$$ExternalSyntheticLambda7
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$onCreate$3(editText, str3, prefs, view);
                }
            });
            linearLayout6.addView(buttonMakePillButton4);
            i3++;
            strArr = strArr2;
            str = str;
            iArr = iArr;
        }
        String str4 = str;
        final int[] iArr4 = iArr;
        horizontalScrollView.addView(linearLayout6);
        linearLayoutMakeCardContainer.addView(horizontalScrollView);
        final TextView textViewMakeFieldLabel = makeFieldLabel("Ukuran Teks Sinyal: " + i + "%");
        linearLayoutMakeCardContainer.addView(textViewMakeFieldLabel);
        final SeekBar seekBar = new SeekBar(this);
        seekBar.setMax(110);
        seekBar.setProgress(Math.max(0, Math.min(110, i - 50)));
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: id.amangali.signalbungul.MainActivity.1
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar2) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar2, int i4, boolean z4) {
                textViewMakeFieldLabel.setText("Ukuran Teks Sinyal: " + (i4 + 50) + "%");
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar2) {
                prefs.edit().putInt("custom_signal_size", seekBar2.getProgress() + 50).apply(); syncLivePropsToTmp(prefs);
                MainActivity.this.notifyLiveUpdate();
            }
        });
        linearLayoutMakeCardContainer.addView(seekBar);
        linearLayoutMakeCardContainer.addView(makeFieldLabel("Warna Teks Sinyal (Hex)"));
        final EditText editText2 = new EditText(this);
        editText2.setText(string2);
        editText2.setHint("#FFFFFF");
        editText2.setTextColor(-1);
        editText2.setHintTextColor(Color.parseColor("#8C8279"));
        editText2.setBackground(makeRoundedBg("#2A2521", 14.0f));
        editText2.setPadding(30, 20, 30, 20);
        linearLayoutMakeCardContainer.addView(editText2);
        LinearLayout linearLayout7 = new LinearLayout(this);
        char c = 0;
        linearLayout7.setOrientation(0);
        linearLayout7.setPadding(0, 14, 0, 18);
        int i4 = 5;
        char c2 = 1;
        String[][] strArr3 = {new String[]{"Putih", "#FFFFFF"}, new String[]{"Emas", "#FFD700"}, new String[]{"Hijau", "#00E676"}, new String[]{"Cyan", "#00E5FF"}, new String[]{"Merah", "#FF5252"}};
        int i5 = 0;
        while (i5 < i4) {
            final String[] strArr4 = strArr3[i5];
            Button buttonMakePillButton5 = makePillButton(strArr4[c], str2, strArr4[c2]);
            buttonMakePillButton5.setTextSize(11.5f);
            buttonMakePillButton5.setPadding(8, 16, 8, 16);
            LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, -2, 1.0f);
            layoutParams3.setMargins(4, 0, 4, 0);
            buttonMakePillButton5.setLayoutParams(layoutParams3);
            buttonMakePillButton5.setOnClickListener(new View.OnClickListener() { // from class: id.amangali.signalbungul.MainActivity$$ExternalSyntheticLambda8
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$onCreate$4(editText2, strArr4, prefs, view);
                }
            });
            linearLayout7.addView(buttonMakePillButton5);
            i5++;
            str2 = str2;
            strArr3 = strArr3;
            c = 0;
            i4 = 5;
            c2 = 1;
        }
        linearLayoutMakeCardContainer.addView(linearLayout7);
        final String[] strArr5 = {"Gaya Font: BOLD (Tebal)", "Gaya Font: NORMAL", "Gaya Font: BOLD ITALIC (Miring)"};
        final Button buttonMakePillButton6 = makePillButton(strArr5[iArr4[0]], "#2E2924", str4);
        buttonMakePillButton6.setOnClickListener(new View.OnClickListener() { // from class: id.amangali.signalbungul.MainActivity$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$onCreate$5(iArr4, buttonMakePillButton6, strArr5, prefs, view);
            }
        });
        linearLayoutMakeCardContainer.addView(buttonMakePillButton6);
        final CheckBox checkBox = new CheckBox(this);
        checkBox.setText("Sembunyikan Ikon VoLTE / HD");
        checkBox.setTextColor(Color.parseColor(str4));
        checkBox.setChecked(z);
        checkBox.setPadding(8, 20, 0, 4);
        checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: id.amangali.signalbungul.MainActivity$$ExternalSyntheticLambda10
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z4) {
                MainActivity.this.lambda$onCreate$6(prefs, compoundButton, z4);
            }
        });
        linearLayoutMakeCardContainer.addView(checkBox);
        linearLayout5.addView(linearLayoutMakeCardContainer);
        this.pageSignal.addView(linearLayout5);
        ScrollView scrollView2 = new ScrollView(this);
        this.pageExtra = scrollView2;
        scrollView2.setVerticalScrollBarEnabled(false);
        this.pageExtra.setVisibility(8);
        LinearLayout linearLayout8 = new LinearLayout(this);
        linearLayout8.setOrientation(1);
        LinearLayout linearLayoutMakeCardContainer2 = makeCardContainer();
        linearLayoutMakeCardContainer2.addView(makeCardTitle("Monitor lalu lintas jaringan", "Kecepatan internet real-time di sebelah jam kiri"));
        final CheckBox checkBox2 = new CheckBox(this);
        checkBox2.setText("Aktifkan monitor lalu lintas");
        checkBox2.setTextColor(Color.parseColor(str4));
        checkBox2.setChecked(z2);
        checkBox2.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: id.amangali.signalbungul.MainActivity$$ExternalSyntheticLambda11
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z4) {
                MainActivity.this.lambda$onCreate$7(prefs, compoundButton, z4);
            }
        });
        linearLayoutMakeCardContainer2.addView(checkBox2);
        linearLayoutMakeCardContainer2.addView(makeFieldLabel("Mode tampilan"));
        final String[] strArr6 = {"1 Baris Gabung (882 B/s)", "Unggah & Unduh 2 Baris (Angka / kB/s)", "Upload ↑ & Download ↓ (2 Baris)"};
        final Button buttonMakePillButton7 = makePillButton(strArr6[iArr2[0]], "#2E2924", str4);
        buttonMakePillButton7.setOnClickListener(new View.OnClickListener() { // from class: id.amangali.signalbungul.MainActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$onCreate$8(iArr2, buttonMakePillButton7, strArr6, prefs, view);
            }
        });
        linearLayoutMakeCardContainer2.addView(buttonMakePillButton7);
        linearLayoutMakeCardContainer2.addView(makeFieldLabel("Unit pengukuran lalu lintas"));
        final String[] strArr7 = {"Kilobyte per detik (kB/s)", "Kilobit per detik (kbps)"};
        final Button buttonMakePillButton8 = makePillButton(strArr7[iArr3[0]], "#2E2924", str4);
        buttonMakePillButton8.setOnClickListener(new View.OnClickListener() { // from class: id.amangali.signalbungul.MainActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$onCreate$9(iArr3, buttonMakePillButton8, strArr7, prefs, view);
            }
        });
        linearLayoutMakeCardContainer2.addView(buttonMakePillButton8);
        final CheckBox checkBox3 = new CheckBox(this);
        checkBox3.setText("Sembunyikan otomatis saat tidak ada aktivitas");
        checkBox3.setTextColor(Color.parseColor(str4));
        checkBox3.setChecked(z3);
        checkBox3.setPadding(8, 20, 0, 8);
        checkBox3.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: id.amangali.signalbungul.MainActivity$$ExternalSyntheticLambda3
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z4) {
                MainActivity.this.lambda$onCreate$10(prefs, compoundButton, z4);
            }
        });
        linearLayoutMakeCardContainer2.addView(checkBox3);
        final TextView textViewMakeFieldLabel2 = makeFieldLabel("Ukuran Font Net Speed: " + i2 + " sp");
        linearLayoutMakeCardContainer2.addView(textViewMakeFieldLabel2);
        final SeekBar seekBar2 = new SeekBar(this);
        seekBar2.setMax(11);
        seekBar2.setProgress(Math.max(0, Math.min(11, i2 - 7)));
        seekBar2.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: id.amangali.signalbungul.MainActivity.2
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar3) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar3, int i6, boolean z4) {
                textViewMakeFieldLabel2.setText("Ukuran Font Net Speed: " + (i6 + 7) + " sp");
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar3) {
                prefs.edit().putInt("net_speed_size", seekBar3.getProgress() + 7).apply(); syncLivePropsToTmp(prefs);
                MainActivity.this.notifyLiveUpdate();
            }
        });
        linearLayoutMakeCardContainer2.addView(seekBar2);
        linearLayout8.addView(linearLayoutMakeCardContainer2);
        LinearLayout linearLayoutMakeCardContainer3 = makeCardContainer();
        linearLayoutMakeCardContainer3.addView(makeCardTitle("Slot Ekspansi Fitur Extra", "Ketuk tab di atas untuk berpindah halaman"));
        linearLayoutMakeCardContainer3.addView(makeSubLabel("Area ini siap menampung fitur tambahan berikutnya seperti detik jam status bar, custom nama operator, atau indikator baterai."));
        linearLayout8.addView(linearLayoutMakeCardContainer3);
        this.pageExtra.addView(linearLayout8);
                if (this.pageSignal != null) {
            android.widget.Button liveBtn = buildLiveApplyActionButton();
            this.liveApplyBtnRef = liveBtn;
            if (this.pageSignal instanceof android.view.ViewGroup) {
                android.view.ViewGroup pg = (android.view.ViewGroup) this.pageSignal;
                if (pg.getChildCount() == 1 && pg.getChildAt(0) instanceof android.view.ViewGroup) {
                    ((android.view.ViewGroup) pg.getChildAt(0)).addView(liveBtn);
                } else {
                    pg.addView(liveBtn);
                }
            }
        }
        frameLayout.addView(this.pageSignal, new FrameLayout.LayoutParams(-1, -1));
        linearLayout.addView(frameLayout);
        frameLayout.addView(this.pageExtra);
        if (shadeHelper == null) {
            shadeHelper = new TouchWizShadeHelper(this);
        }
        pageQs = shadeHelper.createQsPage();
        pageFb = shadeHelper.createFbPage();
        pageWa = shadeHelper.createWaPage();
        pageYt = shadeHelper.createYtMusicPageWithArtBg();
        pageJav = shadeHelper.createJavPage();

        android.view.View[] allSubPages = new android.view.View[]{pageQs, pageFb, pageWa, pageYt, pageJav};
        for (int sp = 0; sp < allSubPages.length; sp++) {
            if (allSubPages[sp] != null && allSubPages[sp].getParent() == null && frameLayoutRef != null) {
                allSubPages[sp].setVisibility(android.view.View.GONE);
                frameLayoutRef.addView(allSubPages[sp], new android.widget.FrameLayout.LayoutParams(-1, -1));
            }
        }

        android.widget.LinearLayout bottomNav4 = new android.widget.LinearLayout(this);
        bottomNav4.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        bottomNav4.setGravity(android.view.Gravity.CENTER_VERTICAL);
        bottomNav4.setBackgroundColor(android.graphics.Color.parseColor("#1B1917"));
        bottomNav4.setPadding(10, 14, 10, 76);
        bottomNav4.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));

        dockLabels4 = new android.widget.TextView[4];
        dockIcons4 = new android.widget.ImageView[4];
        String[] titles4 = {"FB", "WA", "YT MUSIC", "JAV"};

        for (int k = 0; k < 4; k++) {
            final int targetTab = k + 3;
            android.widget.LinearLayout cell = new android.widget.LinearLayout(this);
            cell.setOrientation(android.widget.LinearLayout.VERTICAL);
            cell.setGravity(android.view.Gravity.CENTER);
            cell.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
            cell.setPadding(4, 6, 4, 8);

            android.widget.ImageView iv = new android.widget.ImageView(this);
            LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(104, 104);
            iLp.gravity = android.view.Gravity.CENTER;
            iLp.bottomMargin = 6;
            iv.setLayoutParams(iLp);
            iv.setImageDrawable(makeFourDockIcon(k));
            cell.addView(iv);

            android.widget.TextView tv = new android.widget.TextView(this);
            tv.setText(titles4[k]);
            tv.setTextSize(11f);
            tv.setTypeface(null, android.graphics.Typeface.BOLD);
            tv.setSingleLine(true);
            tv.setGravity(android.view.Gravity.CENTER);
            tv.setTextColor(android.graphics.Color.parseColor("#B8AFA6"));
            cell.addView(tv);

            cell.setOnClickListener(new android.view.View.OnClickListener() {
                @Override
                public void onClick(android.view.View v) {
                    switchTab(targetTab, true);
                }
            });
            bottomNav4.addView(cell);
            dockIcons4[k] = iv;
            dockLabels4[k] = tv;
        }
        linearLayout.addView(bottomNav4);
                setContentView(linearLayout);
        switchTab(0, false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        Toast.makeText(this, "Memulai ulang SystemUI...", 0).show();
        try {
            Runtime.getRuntime().exec(new String[]{"su", "-c", "pkill -f com.android.systemui"});
        } catch (Exception unused) {
            Toast.makeText(this, "Akses root diperlukan untuk restart otomatis", 0).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        switchTab(0, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        switchTab(1, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(EditText editText, String str, SharedPreferences sharedPreferences, View view) {
        editText.setText(str);
        sharedPreferences.edit().putString("custom_signal_text", str).apply(); syncLivePropsToTmp(sharedPreferences);
        notifyLiveUpdate();
        Toast.makeText(this, "Sinyal diubah ke " + str, 0).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(EditText editText, String[] strArr, SharedPreferences sharedPreferences, View view) {
        editText.setText(strArr[1]);
        sharedPreferences.edit().putString("custom_signal_color", strArr[1]).apply(); syncLivePropsToTmp(sharedPreferences);
        notifyLiveUpdate();
        Toast.makeText(this, "Warna: " + strArr[0], 0).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(int[] iArr, Button button, String[] strArr, SharedPreferences sharedPreferences, View view) {
        int i = (iArr[0] + 1) % 3;
        iArr[0] = i;
        button.setText(strArr[i]);
        sharedPreferences.edit().putInt("custom_signal_style", iArr[0]).apply(); syncLivePropsToTmp(sharedPreferences);
        notifyLiveUpdate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(SharedPreferences sharedPreferences, CompoundButton compoundButton, boolean z) {
        sharedPreferences.edit().putBoolean("hide_volte_icon", z).apply(); syncLivePropsToTmp(sharedPreferences);
        notifyLiveUpdate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(SharedPreferences sharedPreferences, CompoundButton compoundButton, boolean z) {
        sharedPreferences.edit().putBoolean("net_speed_enable", z).apply(); syncLivePropsToTmp(sharedPreferences);
        notifyLiveUpdate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$8(int[] iArr, Button button, String[] strArr, SharedPreferences sharedPreferences, View view) {
        int i = (iArr[0] + 1) % 3;
        iArr[0] = i;
        button.setText(strArr[i]);
        sharedPreferences.edit().putInt("net_speed_mode", iArr[0]).apply(); syncLivePropsToTmp(sharedPreferences);
        notifyLiveUpdate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$9(int[] iArr, Button button, String[] strArr, SharedPreferences sharedPreferences, View view) {
        int i = (iArr[0] + 1) % 2;
        iArr[0] = i;
        button.setText(strArr[i]);
        sharedPreferences.edit().putInt("net_speed_unit", iArr[0]).apply(); syncLivePropsToTmp(sharedPreferences);
        notifyLiveUpdate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$10(SharedPreferences sharedPreferences, CompoundButton compoundButton, boolean z) {
        sharedPreferences.edit().putBoolean("net_speed_hide_idle", z).apply(); syncLivePropsToTmp(sharedPreferences);
        notifyLiveUpdate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$11(EditText editText, EditText editText2, SharedPreferences sharedPreferences, SeekBar seekBar, int[] iArr, CheckBox checkBox, CheckBox checkBox2, int[] iArr2, int[] iArr3, CheckBox checkBox3, SeekBar seekBar2, View view) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            strTrim = "10G";
        }
        String strTrim2 = editText2.getText().toString().trim();
        if (strTrim2.isEmpty()) {
            strTrim2 = "#FFFFFF";
        }
        if (!strTrim2.startsWith("#")) {
            strTrim2 = "#" + strTrim2;
        }
        sharedPreferences.edit().putString("custom_signal_text", strTrim).putInt("custom_signal_size", seekBar.getProgress() + 50).putString("custom_signal_color", strTrim2).putInt("custom_signal_style", iArr[0]).putBoolean("hide_volte_icon", checkBox.isChecked()).putBoolean("net_speed_enable", checkBox2.isChecked()).putInt("net_speed_mode", iArr2[0]).putInt("net_speed_unit", iArr3[0]).putBoolean("net_speed_hide_idle", checkBox3.isChecked()).putInt("net_speed_size", seekBar2.getProgress() + 7).apply(); syncLivePropsToTmp(sharedPreferences);
        notifyLiveUpdate();
        Toast.makeText(this, "Diterapkan ke Status Bar: " + strTrim, 0).show();
    }
    @Override
    protected void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (shadeHelper != null) {
            shadeHelper.onActivityResult(requestCode, resultCode, data);
        }
    }

    private void syncLivePropsToTmp(android.content.SharedPreferences prefs) {
        try {
            String txt = prefs.getString("custom_signal_text", "5G+");
            String col = prefs.getString("custom_signal_color", "#FFFFFF");
            int sz = prefs.getInt("custom_signal_size", 103);
            String body = "custom_signal_text=" + txt + "\ncustom_signal_color=" + col + "\ncustom_signal_size=" + sz + "\n";
            String cmd = "printf '" + body.replace("'", "") + "' > /data/local/tmp/signal_bungul_live.properties && chmod 644 /data/local/tmp/signal_bungul_live.properties";
            Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
        } catch (Throwable ignored) {}
    }
}
