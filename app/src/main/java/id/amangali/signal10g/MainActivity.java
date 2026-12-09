package id.amangali.signal10g;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private TouchWizShadeHelper shadeHelper;

    private static final String PREFS_NAME = "signal_prefs";
    private static final String KEY_LABEL = "custom_signal_text";
    private static final String KEY_SIZE = "custom_signal_size";

    @SuppressWarnings("deprecation")
    private SharedPreferences getPrefs() {
        try {
            return getSharedPreferences(PREFS_NAME, Context.MODE_WORLD_READABLE);
        } catch (SecurityException e) {
            return getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getPrefs();
        String current = prefs.getString(KEY_LABEL, "10G");
        int currentSize = prefs.getInt(KEY_SIZE, 105);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#121212"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 56, 48, 56);

        TextView title = new TextView(this);
        title.setText("Signal Bungul");
        title.setTextColor(Color.WHITE);
        title.setTextSize(23f);
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title);

        TextView authorBadge = new TextView(this);
        authorBadge.setText("Official Build by fisbot_69");
        authorBadge.setTextColor(Color.parseColor("#4CAF50"));
        authorBadge.setTextSize(13f);
        authorBadge.setTypeface(null, Typeface.BOLD);
        authorBadge.setPadding(0, 4, 0, 16);
        root.addView(authorBadge);

        TextView status = new TextView(this);
        status.setText("Aktif: " + current + " | Ukuran: " + currentSize + "%\n(Matikan-nyalakan Mode Pesawat untuk menerapkan)");
        status.setTextColor(Color.parseColor("#B0B0B0"));
        status.setTextSize(14f);
        status.setPadding(0, 0, 0, 28);
        root.addView(status);

        // Pengaturan Ukuran Teks (SeekBar 50% - 160%)
        TextView sizeLabel = new TextView(this);
        sizeLabel.setText("Ukuran Teks Sinyal: " + currentSize + "%");
        sizeLabel.setTextColor(Color.WHITE);
        sizeLabel.setTextSize(15f);
        sizeLabel.setTypeface(null, Typeface.BOLD);
        sizeLabel.setPadding(0, 0, 0, 12);
        root.addView(sizeLabel);

        SeekBar sizeSeek = new SeekBar(this);
        sizeSeek.setMax(110); // 0..110 -> ditambah 50 = 50%..160%
        sizeSeek.setProgress(Math.max(0, Math.min(110, currentSize - 50)));
        LinearLayout.LayoutParams lpSeek = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpSeek.setMargins(0, 0, 0, 32);
        sizeSeek.setLayoutParams(lpSeek);

        EditText input = new EditText(this);
        input.setText(current);
        input.setHint("Ketik teks bebas (misal: 5G+, 6G, 10G)");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.GRAY);
        input.setBackgroundColor(Color.parseColor("#1E1E1E"));
        input.setPadding(32, 28, 32, 28);
        root.addView(input);

        sizeSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int pct = progress + 50;
                sizeLabel.setText("Ukuran Teks Sinyal: " + pct + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                int pct = seekBar.getProgress() + 50;
                String lbl = input.getText().toString().trim();
                if (lbl.isEmpty()) lbl = "10G";
                prefs.edit().putInt(KEY_SIZE, pct).apply();
                status.setText("Aktif: " + lbl + " | Ukuran: " + pct + "%\n(Toggle Mode Pesawat untuk menerapkan)");
                Toast.makeText(MainActivity.this, "Ukuran diset ke " + pct + "%", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(sizeSeek);

        Button btnSave = new Button(this);
        btnSave.setText("SIMPAN TEKS & UKURAN");
        btnSave.setBackgroundColor(Color.parseColor("#2E7D32"));
        btnSave.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams lpSave = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpSave.setMargins(0, 24, 0, 36);
        btnSave.setLayoutParams(lpSave);
        btnSave.setOnClickListener(v -> {
            String val = input.getText().toString().trim();
            if (val.isEmpty()) val = "10G";
            int pct = sizeSeek.getProgress() + 50;
            prefs.edit().putString(KEY_LABEL, val).putInt(KEY_SIZE, pct).apply();
            status.setText("Aktif: " + val + " | Ukuran: " + pct + "%\n(Toggle Mode Pesawat untuk menerapkan)");
            Toast.makeText(this, "Tersimpan: " + val + " (" + pct + "%)", Toast.LENGTH_SHORT).show();
        });
        root.addView(btnSave);

        TextView presetTitle = new TextView(this);
        presetTitle.setText("Pilihan Cepat:");
        presetTitle.setTextColor(Color.WHITE);
        presetTitle.setTextSize(16f);
        presetTitle.setTypeface(null, Typeface.BOLD);
        presetTitle.setPadding(0, 0, 0, 14);
        root.addView(presetTitle);

        String[] presets = {"5G", "5G+", "5G UC", "6G", "7G", "8G", "9G", "10G"};
        for (String p : presets) {
            Button btn = new Button(this);
            btn.setText("Gunakan " + p);
            btn.setGravity(Gravity.CENTER);
            btn.setBackgroundColor(Color.parseColor("#262626"));
            btn.setTextColor(Color.WHITE);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 8, 0, 8);
            btn.setLayoutParams(lp);
            btn.setOnClickListener(v -> {
                input.setText(p);
                int pct = sizeSeek.getProgress() + 50;
                prefs.edit().putString(KEY_LABEL, p).putInt(KEY_SIZE, pct).apply();
                status.setText("Aktif: " + p + " | Ukuran: " + pct + "%\n(Toggle Mode Pesawat untuk menerapkan)");
                Toast.makeText(this, "Dipilih: " + p + " (" + pct + "%)", Toast.LENGTH_SHORT).show();
            });
            root.addView(btn);
        }

        TextView footer = new TextView(this);
        footer.setText("Module Build & Signature: fisbot_69\nAll Rights Reserved");
        footer.setTextColor(Color.parseColor("#757575"));
        footer.setTextSize(12f);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, 48, 0, 16);
        root.addView(footer);

        scroll.addView(root);
        shadeHelper = new TouchWizShadeHelper(this);
        setContentView(shadeHelper.wrapWithPullDownShade(scroll));
    }
    @Override
    protected void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (shadeHelper != null) {
            shadeHelper.onActivityResult(requestCode, resultCode, data);
        }
    }
}