package com.alinbu.wiplaybot;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(24, 24, 24, 24);
        layout.setBackgroundColor(Color.rgb(15, 23, 42));

        TextView title = new TextView(this);
        title.setText("WiPlay Reversi Bot");
        title.setTextColor(Color.WHITE);
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);

        TextView info = new TextView(this);
        info.setText("Reversi yordamchisi");
        info.setTextColor(Color.LTGRAY);
        info.setTextSize(18);
        info.setGravity(Gravity.CENTER);

        Button button = new Button(this);
        button.setText("BOTNI BOSHLASH");
        button.setOnClickListener(v -> info.setText("Bot tayyorlanmoqda..."));

        layout.addView(title);
        layout.addView(info);
        layout.addView(button);

        setContentView(layout);
    }
}
