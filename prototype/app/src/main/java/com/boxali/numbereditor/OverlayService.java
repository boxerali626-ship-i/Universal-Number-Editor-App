package com.boxali.numbereditor;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class OverlayService extends Service {
    private static final String CHANNEL_ID = "number_editor_overlay";
    private WindowManager manager;
    private View panel;
    private WindowManager.LayoutParams params;
    private int demoValue = 100;
    private boolean collapsed = false;

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    @Override public void onCreate() {
        super.onCreate();
        startAsForegroundService();
        demoValue = getSharedPreferences("number_editor", MODE_PRIVATE).getInt("local_value", 100);\n        manager = (WindowManager) getSystemService(WINDOW_SERVICE);
        int windowType = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                windowType,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = dp(16);
        params.y = dp(100);
        buildPanel();
    }

    private void startAsForegroundService() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "النافذة العائمة", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("إبقاء نافذة محرر الأرقام متاحة");
            nm.createNotificationChannel(channel);
        }
        Intent open = new Intent(this, MainActivity.class);
        int pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) pendingFlags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pending = PendingIntent.getActivity(this, 0, open, pendingFlags);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        Notification notification = builder
                .setSmallIcon(android.R.drawable.ic_menu_edit)
                .setContentTitle("محرر الأرقام يعمل")
                .setContentText("النافذة العائمة جاهزة")
                .setContentIntent(pending)
                .setOngoing(true)
                .build();
        startForeground(7, notification);
    }

    private TextView makeText(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private Button makeButton(String value) {
        Button b = new Button(this);
        b.setText(value);
        return b;
    }

    private void buildPanel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(8), dp(12), dp(10));
        box.setBackgroundColor(0xFF172554);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView handle = makeText("محرر الأرقام  ⋮⋮", 15, 0xFFFFFFFF);
        header.addView(handle, new LinearLayout.LayoutParams(0, -2, 1));
        Button toggle = makeButton(collapsed ? "فتح" : "تصغير");
        toggle.setOnClickListener(v -> {
            collapsed = !collapsed;
            manager.removeView(panel);
            panel = null;
            buildPanel();
        });
        header.addView(toggle);
        box.addView(header);
        handle.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float touchX, touchY;
            @Override public boolean onTouch(View view, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    startX = params.x;
                    startY = params.y;
                    touchX = event.getRawX();
                    touchY = event.getRawY();
                    return true;
                }
                if (event.getAction() == MotionEvent.ACTION_MOVE) {
                    params.x = startX + (int) (event.getRawX() - touchX);
                    params.y = startY + (int) (event.getRawY() - touchY);
                    manager.updateViewLayout(panel, params);
                    return true;
                }
                return event.getAction() == MotionEvent.ACTION_UP;
            }
        });

        if (!collapsed) {
            TextView warning = makeText("تجربة محلية فقط — لا تغيّر بيانات الألعاب الأخرى", 12, 0xFFFFD180);
            box.addView(warning);

            TextView current = makeText("القيمة المحلية: " + demoValue, 18, 0xFFFFFFFF);
            current.setPadding(0, dp(10), 0, dp(6));
            box.addView(current);

            LinearLayout quickActions = new LinearLayout(this);
            Button minus = makeButton("− 1");
            Button plus = makeButton("+ 1");
            quickActions.addView(minus, new LinearLayout.LayoutParams(0, -2, 1));
            quickActions.addView(plus, new LinearLayout.LayoutParams(0, -2, 1));
            box.addView(quickActions);
            minus.setOnClickListener(v -> {
                if (demoValue > Integer.MIN_VALUE) demoValue--;
                saveDemoValue();
                current.setText("القيمة المحلية: " + demoValue);
            });
            plus.setOnClickListener(v -> {
                if (demoValue < Integer.MAX_VALUE) demoValue++;
                saveDemoValue();
                current.setText("القيمة المحلية: " + demoValue);
            });

            EditText input = new EditText(this);
            input.setSingleLine(true);
            input.setHint("اكتب الرقم الجديد");
            input.setInputType(2);
            input.setTextColor(0xFFFFFFFF);
            input.setHintTextColor(0xFFCFD8DC);
            box.addView(input, new LinearLayout.LayoutParams(dp(230), dp(50)));

            Button search = makeButton("بحث في القيمة التجريبية");
            box.addView(search);
            search.setOnClickListener(v -> {
                String q = input.getText().toString().trim();
                Toast.makeText(this, q.equals(String.valueOf(demoValue))
                        ? "تم العثور على القيمة التجريبية"
                        : "القيمة غير موجودة في التجربة", Toast.LENGTH_SHORT).show();
            });

            Button apply = makeButton("تغيير القيمة التجريبية");
            box.addView(apply);
            apply.setOnClickListener(v -> {
                try {
                    demoValue = Integer.parseInt(input.getText().toString().trim());
                    saveDemoValue();
                    current.setText("القيمة المحلية: " + demoValue);
                    Toast.makeText(this, "تم حفظ الرقم المحلي داخل التطبيق", Toast.LENGTH_SHORT).show();
                } catch (NumberFormatException e) {
                    input.setError("أدخل رقماً صحيحاً");
                }
            });
        }

        Button close = makeButton("إغلاق النافذة");
        box.addView(close);
        close.setOnClickListener(v -> stopSelf());

        panel = box;
        manager.addView(panel, params);
    }

    private void saveDemoValue() {
        getSharedPreferences("number_editor", MODE_PRIVATE)
                .edit().putInt("local_value", demoValue).apply();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override public void onDestroy() {
        if (panel != null && manager != null) {
            try { manager.removeView(panel); } catch (Exception ignored) { }
        }
        panel = null;
        stopForeground(true);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}