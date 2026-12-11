package id.amangali.signalbungul.xposed;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.LinearLayout;
import android.widget.TextView;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class InfinitySuiteCardHook implements IXposedHookLoadPackage {

    private static final String TARGET_PKG = "com.android.settings";
    private static final String SIGNAL_PKG = "id.amangali.signalbungul";
    private static final String SIGNAL_ACTION = "id.amangali.signal10g.action.OPEN_SIGNAL_SETTINGS";

    @Override
    public void handleLoadPackage(final XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (!TARGET_PKG.equals(lpparam.packageName)) return;

        XC_MethodHook hook = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                Activity activity = (Activity) param.thisObject;
                View root = activity.findViewById(android.R.id.content);
                if (root == null) return;

                root.postDelayed(() -> injectBesideAod(activity, root), 200);
                root.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        if (root.getWidth() > 0 && root.getHeight() > 0) {
                            injectBesideAod(activity, root);
                        }
                    }
                });
            }
        };

        XposedHelpers.findAndHookMethod("com.android.settings.SubSettings", lpparam.classLoader, "onResume", hook);
        XposedHelpers.findAndHookMethod("com.android.settings.SubSettings", lpparam.classLoader, "onStart", hook);
    }

    private void injectBesideAod(Activity activity, View root) {
        if (root.findViewWithTag("signal_bungul_card") != null) return;

        TextView aodLabel = findTextViewContaining(root, "kustomisasi aod");
        if (aodLabel == null) {
            aodLabel = findTextViewContaining(root, "aod");
        }
        if (aodLabel == null) return;

        View outerAodCard = findOuterCardView(aodLabel);
        if (outerAodCard == null || !(outerAodCard.getParent() instanceof ViewGroup)) {
            XposedBridge.log("SignalBungulHook: outerAodCard null");
            return;
        }

        ViewGroup parent = (ViewGroup) outerAodCard.getParent();
        int index = parent.indexOfChild(outerAodCard);
        if (index < 0) return;

        int cardHeight = outerAodCard.getHeight();
        if (cardHeight <= 0) {
            cardHeight = ViewGroup.LayoutParams.WRAP_CONTENT;
        }

        hideClockPreviewInside(outerAodCard);

        View signalCard = buildSignalCard(activity);

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        ViewGroup.MarginLayoutParams rowLp = new ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                cardHeight > 0 ? cardHeight : ViewGroup.LayoutParams.WRAP_CONTENT
        );

        parent.removeViewAt(index);

        int childH = cardHeight > 0 ? cardHeight : ViewGroup.LayoutParams.WRAP_CONTENT;
        LinearLayout.LayoutParams lpAod = new LinearLayout.LayoutParams(0, childH, 1f);
        lpAod.setMarginEnd(14);
        outerAodCard.setLayoutParams(lpAod);

        LinearLayout.LayoutParams lpSig = new LinearLayout.LayoutParams(0, childH, 1f);
        lpSig.setMarginStart(14);
        signalCard.setLayoutParams(lpSig);

        row.addView(outerAodCard);
        row.addView(signalCard);
        parent.addView(row, index, rowLp);
        XposedBridge.log("SignalBungulHook: injected Signal Bungul beside AOD");
    }

    private View findOuterCardView(View start) {
        View current = start;
        View candidate = null;
        while (current.getParent() instanceof ViewGroup) {
            ViewGroup p = (ViewGroup) current.getParent();
            if (p.getId() == android.R.id.content) break;
            String cls = p.getClass().getName().toLowerCase();
            if (cls.contains("recyclerview")) break;
            if (p.getWidth() >= 500 || p.getMeasuredWidth() >= 500) {
                candidate = p;
            }
            current = p;
        }
        return candidate != null ? candidate : (start.getParent() instanceof View ? (View) start.getParent() : start);
    }

    private void hideClockPreviewInside(View root) {
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                View child = vg.getChildAt(i);
                if (findTextViewContaining(child, "aod") == null) {
                    child.setVisibility(View.GONE);
                } else {
                    hideClockPreviewInside(child);
                }
            }
        }
    }

    private TextView findTextViewContaining(View v, String keyword) {
        if (v instanceof TextView) {
            CharSequence text = ((TextView) v).getText();
            if (text != null && text.toString().toLowerCase().contains(keyword.toLowerCase())) {
                return (TextView) v;
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                TextView found = findTextViewContaining(vg.getChildAt(i), keyword);
                if (found != null) return found;
            }
        }
        return null;
    }

    private View buildSignalCard(Context ctx) {
        LinearLayout card = new LinearLayout(ctx);
        card.setTag("signal_bungul_card");
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setClickable(true);
        card.setFocusable(true);
        card.setPadding(24, 24, 24, 24);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(56f);
        bg.setColor(Color.parseColor("#2B2220"));
        card.setBackground(bg);

        TextView title = new TextView(ctx);
        title.setText("Signal Bungul");
        title.setTextColor(Color.parseColor("#F5E6E0"));
        title.setTextSize(15f);
        title.setGravity(Gravity.CENTER);

        card.addView(title);

        card.setOnClickListener(v -> {
            Intent intent = new Intent(SIGNAL_ACTION);
            intent.setPackage(SIGNAL_PKG);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                ctx.startActivity(intent);
            } catch (Throwable t) {
                XposedBridge.log("SignalBungul open failed: " + t.getMessage());
            }
        });

        return card;
    }
}
