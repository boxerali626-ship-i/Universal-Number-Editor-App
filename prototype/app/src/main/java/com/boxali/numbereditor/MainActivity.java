package com.boxali.numbereditor;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final int OPEN_FILE = 10;
    private static final int SAVE_FILE = 11;
    private EditText fileEditor;
    private TextView valueLabel;
    private EditText valueInput;
    private int value;
    private int dp(float v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        value = getSharedPreferences("number_editor", MODE_PRIVATE).getInt("local_value", 100);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(24), dp(18), dp(18));
        root.setBackgroundColor(0xFFF4F6FA);

        TextView title = new TextView(this);
        title.setText("محرر الأرقام");
        title.setTextSize(26);
        title.setTextColor(0xFF14213D);
        title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(54)));

        TextView note = new TextView(this);
        note.setText("أدوات للأرقام والملفات التي تملكها. لا يغيّر بيانات الألعاب أو التطبيقات الأخرى.");
        note.setTextSize(14);
        note.setTextColor(0xFF37474F);
        note.setPadding(0, dp(8), 0, dp(12));
        root.addView(note);

        valueLabel = new TextView(this);
        valueLabel.setTextSize(22);
        valueLabel.setTextColor(0xFF14213D);
        valueLabel.setGravity(Gravity.CENTER);
        root.addView(valueLabel, new LinearLayout.LayoutParams(-1, dp(48)));
        updateValueLabel();

        valueInput = new EditText(this);
        valueInput.setSingleLine(true);
        valueInput.setInputType(2);
        valueInput.setHint("اكتب قيمة جديدة");
        root.addView(valueInput);

        Button set = new Button(this);
        set.setText("تعيين الرقم وحفظه");
        root.addView(set);
        set.setOnClickListener(v -> {
            try {
                value = Integer.parseInt(valueInput.getText().toString().trim());
                persistValue();
                updateValueLabel();
                Toast.makeText(this, "تم حفظ الرقم داخل التطبيق", Toast.LENGTH_SHORT).show();
            } catch (NumberFormatException e) {
                valueInput.setError("أدخل رقماً صحيحاً");
            }
        });

        Button overlay = new Button(this);
        overlay.setText("تشغيل النافذة العائمة");
        root.addView(overlay);
        overlay.setOnClickListener(v -> {
            if (!android.provider.Settings.canDrawOverlays(this)) {
                Intent i = new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } else {
                Intent service = new Intent(this, OverlayService.class);
                if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(service);
                else startService(service);
            }
        });

        TextView fileTitle = new TextView(this);
        fileTitle.setText("محرر الملفات النصية");
        fileTitle.setTextSize(18);
        fileTitle.setTextColor(0xFF14213D);
        fileTitle.setPadding(0, dp(18), 0, dp(4));
        root.addView(fileTitle);

        LinearLayout fileButtons = new LinearLayout(this);
        Button open = new Button(this);
        open.setText("فتح ملف");
        fileButtons.addView(open, new LinearLayout.LayoutParams(0, -2, 1));
        Button save = new Button(this);
        save.setText("حفظ نسخة");
        fileButtons.addView(save, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(fileButtons);
        open.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("text/*");
            startActivityForResult(i, OPEN_FILE);
        });
        save.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TITLE, "edited-numbers.txt");
            startActivityForResult(i, SAVE_FILE);
        });

        fileEditor = new EditText(this);
        fileEditor.setGravity(Gravity.TOP | Gravity.START);
        fileEditor.setTextSize(13);
        fileEditor.setHint("محتوى الملف يظهر هنا. عدّل الأرقام ثم احفظ نسخة جديدة.");
        fileEditor.setMinLines(8);
        fileEditor.setPadding(dp(10), dp(10), dp(10), dp(10));
        root.addView(fileEditor, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private void persistValue() {
        getSharedPreferences("number_editor", MODE_PRIVATE).edit().putInt("local_value", value).apply();
    }

    private void updateValueLabel() {
        valueLabel.setText("الرقم المحلي: " + value);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            if (requestCode == OPEN_FILE) {
                StringBuilder content = new StringBuilder();
                try (InputStream in = getContentResolver().openInputStream(uri);
                     BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) content.append(line).append('\n');
                }
                fileEditor.setText(content.toString());
                Toast.makeText(this, "تم فتح الملف", Toast.LENGTH_SHORT).show();
            } else if (requestCode == SAVE_FILE) {
                try (OutputStream out = getContentResolver().openOutputStream(uri, "w")) {
                    if (out == null) throw new IllegalStateException("تعذر فتح الملف للحفظ");
                    out.write(fileEditor.getText().toString().getBytes(StandardCharsets.UTF_8));
                    out.flush();
                }
                Toast.makeText(this, "تم حفظ النسخة المعدّلة", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "تعذرت العملية: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}