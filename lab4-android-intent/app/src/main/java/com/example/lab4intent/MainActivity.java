package com.example.lab4intent;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

/**
 * 实验4 的目录页：两道题各占一张卡片。
 * 01 是系统照片选择器（Photo Picker 的隐式 Intent），02 是七种常见隐式 Intent 的工具箱。
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bind(R.id.cardPicker, PhotoPickerActivity.class);
        bind(R.id.cardToolbox, IntentToolboxActivity.class);
    }

    private void bind(int viewId, Class<?> target) {
        View card = findViewById(viewId);
        card.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, target)));
    }
}