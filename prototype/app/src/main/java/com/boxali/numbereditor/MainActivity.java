package com.boxali.numbereditor;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private int dp(float v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(36), dp(22), dp(22));
        root.setBackgroundColor(0xFFF4F6FA);

        TextView title = new TextView(this);
        title.setText("محرر الأرقام");
        title.setTextSize(28);
        title.setTextColor(0xFF14213D);
        title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(60)));

        TextView note = new TextView(this);
        note.setText("نافذة عائمة قابلة للتحريك والتصغير، مع قيمة تجريبية محلية. لا تغيّر بيانات الألعاب أو أرصدتها الحقيقية.");
        note.setTextSize(16);
        note.setTextColor(0xFF263238);
        note.setPadding(0, dp(18), 0, dp(18));
        root.addView(note, new LinearLayout.LayoutParams(-1, -2));

        Button start = new Button(this);
        start.setText("تشغيل النافذة العائمة");
        root.addView(start, new LinearLayout.LayoutParams(-1, dp(58)));
        start.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } else {
                Intent service = new Intent(this, OverlayService.class);
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(service);
                else startService(service);
            }
        });

        TextView info = new TextView(this);
        info.setText("اسمح بالظهور فوق التطبيقات، ثم ارجع واضغط تشغيل. اسحب عنوان النافذة لتحريكها، واضغط تصغير لتصبح نافذة صغيرة.");
        info.setTextSize(14);
        info.setTextColor(0xFF455A64);
        info.setPadding(0, dp(20), 0, 0);
        root.addView(info, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
    }
}