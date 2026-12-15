package com.boxali.numbereditor;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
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
    private WindowManager manager;
    private View panel;
    private int demoValue = 100;

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density); }

    @Override public void onCreate() {
        super.onCreate();
        manager = (WindowManager)getSystemService(WINDOW_SERVICE);
        buildPanel();
    }

    private void buildPanel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(10), dp(14), dp(12));
        box.setBackgroundColor(0xFF172554);

        TextView handle = new TextView(this);
        handle.setText("محرر الأرقام  •  اسحب للتحريك");
        handle.setTextColor(0xFFFFFFFF);
        handle.setTextSize(15);
        handle.setPadding(0, 0, 0, dp(10));
        box.addView(handle);

        TextView warning = new TextView(this);
        warning.setText("تجربة محلية فقط — لا تعدّل بيانات الألعاب الأخرى");
        warning.setTextColor(0xFFFFD180);
        warning.setTextSize(12);
        box.addView(warning);

        TextView current = new TextView(this);
        current.setText("القيمة التجريبية: " + demoValue);
        current.setTextColor(0xFFFFFFFF);
        current.setTextSize(18);
        current.setPadding(0, dp(12), 0, dp(8));
        box.addView(current);

        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("اكتب الرقم الجديد");
        input.setInputType(2);
        input.setTextColor(0xFFFFFFFF);
        input.setHintTextColor(0xFFCFD8DC);
        box.addView(input, new LinearLayout.LayoutParams(-1, dp(52)));

        Button search = new Button(this);
        search.setText("بحث عن القيمة التجريبية");
        box.addView(search);
        search.setOnClickListener(v -> {
            String q = input.getText().toString().trim();
            Toast.makeText(this, q.equals(String.valueOf(demoValue))
                ? "تم العثور على القيمة في التجربة"
                : "القيمة غير موجودة في التجربة", Toast.LENGTH_SHORT).show();
        });

        Button apply = new Button(this);
        apply.setText("تغيير القيمة التجريبية");
        box.addView(apply);
        apply.setOnClickListener(v -> {
            try {
                demoValue = Integer.parseInt(input.getText().toString().trim());
                current.setText("القيمة التجريبية: " + demoValue);
                Toast.makeText(this, "تم تغيير قيمة التجربة فقط", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                input.setError("أدخل رقماً صحيحاً");
            }
        });

        Button close = new Button(this);
        close.setText("إغلاق النافذة");
        box.addView(close);
        close.setOnClickListener(v -> stopSelf());

        handle.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float touchX, touchY;
            @Override public boolean onTouch(View view, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    startX = params.x; startY = params.y;
                    touchX = event.getRawX(); touchY = event.getRawY();
                    return true;
                }
                if (event.getAction() == MotionEvent.ACTION_MOVE) {
                    params.x = startX + (int)(event.getRawX() - touchX);
                    params.y = startY + (int)(event.getRawY() - touchY);
                    manager.updateViewLayout(panel, params);
                    return true;
                }
                return true;
            }
        });

        panel = box;
        manager.addView(panel, params);
    }

    private final WindowManager.LayoutParams params = new WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        0,
        PixelFormat.TRANSLUCENT);

    { params.gravity = Gravity.TOP | Gravity.START; params.x = 24; params.y = 120; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        return START_NOT_STICKY;
    }
    @Override public void onDestroy() {
        if (panel != null && manager != null) manager.removeView(panel);
        panel = null;
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
