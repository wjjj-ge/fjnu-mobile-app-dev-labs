package com.example.lab4intent;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.StringRes;

/**
 * 实验二：Intent 工具箱。
 *
 * <p>七个按钮各发一个隐式 Intent：浏览器、拨号、短信、地图、邮件、分享、系统设置。
 * 设备上没有能处理的应用时 startActivity 会抛 ActivityNotFoundException，
 * 这里 catch 住并 Toast 提示，同时把结果写进「最近一次 Intent 记录」。</p>
 */
public class IntentToolboxActivity extends BaseDemoActivity {

    private TextView tvTrace;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_toolbox);
        bindHeader(R.string.nav_02_title, R.string.sub_02);

        tvTrace = findViewById(R.id.tvTrace);

        findViewById(R.id.btnWeb).setOnClickListener(v -> openWeb());
        findViewById(R.id.btnDial).setOnClickListener(v -> openDialer());
        findViewById(R.id.btnSms).setOnClickListener(v -> composeSms());
        findViewById(R.id.btnMap).setOnClickListener(v -> openMap());
        findViewById(R.id.btnMail).setOnClickListener(v -> composeEmail());
        findViewById(R.id.btnShare).setOnClickListener(v -> shareText());
        findViewById(R.id.btnSettings).setOnClickListener(v -> openSettings());
    }

    /** 1 打开网页：ACTION_VIEW + https，加 BROWSABLE 交给浏览器。 */
    private void openWeb() {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.fjnu.edu.cn"));
        intent.addCategory(Intent.CATEGORY_BROWSABLE);
        fire(R.string.btn_web, intent, "ACTION_VIEW · https://www.fjnu.edu.cn");
    }

    /** 2 拨号：ACTION_DIAL 只把号码填进拨号盘，不会直接拨出去。 */
    private void openDialer() {
        fire(R.string.btn_dial, new Intent(Intent.ACTION_DIAL, Uri.parse("tel:10086")),
                "ACTION_DIAL · tel:10086");
    }

    /** 3 短信：ACTION_SENDTO + smsto: 预填收件人，sms_body 预填正文，不会直接发送。 */
    private void composeSms() {
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:10086"));
        intent.putExtra("sms_body", "【实验4】这是一条预填短信，还没有发送。");
        fire(R.string.btn_sms, intent, "ACTION_SENDTO · smsto:10086");
    }

    /** 4 地图：ACTION_VIEW + geo:，q= 后面是要搜索的地址关键词。 */
    private void openMap() {
        Uri uri = Uri.parse("geo:0,0?q=" + Uri.encode("福建师范大学旗山校区"));
        fire(R.string.btn_map, new Intent(Intent.ACTION_VIEW, uri),
                "ACTION_VIEW · geo:0,0?q=福建师范大学旗山校区");
    }

    /** 5 邮件：ACTION_SENDTO + mailto:，主题和正文走 query 参数预填。 */
    private void composeEmail() {
        Uri uri = Uri.parse("mailto:teacher@example.com")
                .buildUpon()
                .appendQueryParameter("subject", "实验4 Intent 工具箱")
                .appendQueryParameter("body", "老师您好：\n这是一封预填收件人、主题与正文的邮件（尚未发送）。")
                .build();
        fire(R.string.btn_mail, new Intent(Intent.ACTION_SENDTO, uri),
                "ACTION_SENDTO · mailto:teacher@example.com");
    }

    /** 6 分享文本：ACTION_SEND + MIME 类型 text/plain，外面套一层系统选择器。 */
    private void shareText() {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, "我在《移动软件开发》实验4 用隐式 Intent 分享这段文字。");
        fire(R.string.btn_share, Intent.createChooser(send, getString(R.string.chooser_title)),
                "ACTION_SEND · text/plain");
    }

    /** 7 系统设置：直接跳 Settings.ACTION_SETTINGS。 */
    private void openSettings() {
        fire(R.string.btn_settings, new Intent(Settings.ACTION_SETTINGS), "Settings.ACTION_SETTINGS");
    }

    private void fire(@StringRes int labelRes, Intent intent, String record) {
        String label = getString(labelRes);
        try {
            startActivity(intent);
            tvTrace.setText(getString(R.string.trace_sent, label, record));
        } catch (ActivityNotFoundException e) {
            tvTrace.setText(getString(R.string.trace_missing, label));
            Toast.makeText(this, getString(R.string.toast_no_app, label), Toast.LENGTH_SHORT).show();
        } catch (SecurityException e) {
            tvTrace.setText(getString(R.string.trace_denied, label));
            Toast.makeText(this, getString(R.string.toast_denied, label), Toast.LENGTH_SHORT).show();
        }
    }
}