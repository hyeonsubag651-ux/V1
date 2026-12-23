package com.my.bot;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class MainActivity extends Activity {
    private EditText code, test;
    private TextView log;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        SharedPreferences p = getSharedPreferences("bot", MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);

        Switch on = new Switch(this);
        on.setText("봇 켜기");
        on.setChecked(p.getBoolean("on", false));
        on.setOnCheckedChangeListener((v, b) -> p.edit().putBoolean("on", b).apply());
        root.addView(on);

        button(root, "알림 접근 권한 설정", () ->
            startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")));

        code = new EditText(this);
        code.setTypeface(Typeface.MONOSPACE);
        code.setTextSize(12);
        code.setGravity(Gravity.TOP);
        code.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
            | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        code.setText(Bot.load(this));
        root.addView(code, new LinearLayout.LayoutParams(-1, 0, 3));

        button(root, "저장 + 컴파일", this::save);

        test = new EditText(this);
        test.setHint("테스트 메시지");
        test.setSingleLine();
        root.addView(test);
        button(root, "테스트 (보낸 사람: 아우라)", () -> {
            save();
            Bot.run(this, "테스트방", test.getText().toString(), "아우라", false,
                (r, t) -> Bot.log("답장 → " + t), "com.kakao.talk");
            refresh();
        });
        button(root, "로그 새로고침", this::refresh);

        log = new TextView(this);
        log.setTextIsSelectable(true);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(log);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 2));
        setContentView(root);
    }

    private void button(LinearLayout root, String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(v -> action.run());
        root.addView(b);
    }

    private void save() {
        try {
            Files.write(Bot.file(this).toPath(), code.getText().toString().getBytes(StandardCharsets.UTF_8));
            Bot.compile(this);
        } catch (IOException e) { Bot.log("저장 실패: " + e.getMessage()); }
        refresh();
    }

    private void refresh() { log.setText(Bot.LOG.toString()); }

    @Override
    protected void onResume() { super.onResume(); refresh(); }
}
