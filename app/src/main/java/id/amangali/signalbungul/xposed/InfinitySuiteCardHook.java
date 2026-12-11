package id.amangali.signalbungul.xposed;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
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
                if (root != null) {
                    root.postDelayed(() -> injectBesideAod(activity, root), 150);
                }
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

        View cardTarget = findCardContainer(aodLabel);
        if (cardTarget == null || !(cardTarget.getParent() instanceof ViewGroup)) return;

        ViewGroup parent = (ViewGroup) cardTarget.getParent();
        int index = parent.indexOfChild(cardTarget);
        if (index < 0) return;

        View signalCard = buildSignalCard(activity, cardTarget.getHeight());

        if (parent instanceof LinearLayout && ((LinearLayout) parent).getOrientation() == LinearLayout.HORIZONTAL) {
            LinearLayout.LayoutParams lpAod = new LinearLayout.LayoutParams(0, cardTarget.getHeight() > 0 ? cardTarget.getHeight() : ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lpAod.setMarginEnd(16);
            cardTarget.setLayoutParams(lpAod);

            LinearLayout.LayoutParams lpSig = new LinearLayout.LayoutParams(0, cardTarget.getHeight() > 0 ? cardTarget.getHeight() : ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lpSig.setMarginStart(16);
            signalCard.setLayoutParams(lpSig);

            parent.addView(signalCard, index + 1);
        } else {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            ViewGroup.LayoutParams rowLp = cardTarget.getLayoutParams();
            if (rowLp == null) {
                rowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            }

            parent.removeViewAt(index);

            int h = cardTarget.getHeight() > 0 ? cardTarget.getHeight() : ViewGroup.LayoutParams.WRAP_CONTENT;
            LinearLayout.LayoutParams lpAod = new LinearLayout.LayoutParams(0, h, 1f);
            lpAod.setMarginEnd(16);
            cardTarget.setLayoutParams(lpAod);

            LinearLayout.LayoutParams lpSig = new LinearLayout.LayoutParams(0, h, 1f);
            lpSig.setMarginStart(16);
            signalCard.setLayoutParams(lpSig);

            row.addView(cardTarget);
            row.addView(signalCard);
            parent.addView(row, index, rowLp);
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

    private View findCardContainer(View start) {
        View current = start;
        while (current.getParent() instanceof ViewGroup) {
            ViewGroup p = (ViewGroup) current.getParent();
            if (p.getId() == android.R.id.content) break;
            if (p.getBackground() != null && p.getWidth() > 300) {
                return p;
            }
            current = p;
        }
        return start;
    }

    private View buildSignalCard(Context ctx, int targetHeight) {
        LinearLayout card = new LinearLayout(ctx);
        card.setTag("signal_bungul_card");
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setClickable(true);
        card.setFocusable(true);
        card.setPadding(32, 32, 32, 32);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(48f);
        bg.setColor(Color.parseColor("#2B2220"));
        card.setBackground(bg);

        TextView title = new TextView(ctx);
        title.setText("Signal Bungul");
        title.setTextColor(Color.parseColor("#F5E6E0"));
        title.setTextSize(16f);
        title.setGravity(Gravity.CENTER);

        TextView sub = new TextView(ctx);
        sub.setText("id.amangali.signalbungul");
        sub.setTextColor(Color.parseColor("#C9B4AE"));
        sub.setTextSize(11f);
        sub.setGravity(Gravity.CENTER);

        card.addView(title);
        card.addView(sub);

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
