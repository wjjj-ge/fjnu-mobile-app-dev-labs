package com.example.lab4intent;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

/** 两道 Intent 题共用的页头：返回键 + 标题 + 副标题。 */
public abstract class BaseDemoActivity extends AppCompatActivity {

    protected void bindHeader(@StringRes int titleRes, @StringRes int subtitleRes) {
        TextView tvTitle = findViewById(R.id.tvTitle);
        TextView tvSubtitle = findViewById(R.id.tvSubtitle);
        View btnBack = findViewById(R.id.btnBack);

        tvTitle.setText(titleRes);
        tvSubtitle.setText(subtitleRes);
        btnBack.setOnClickListener(v -> finish());
    }
}