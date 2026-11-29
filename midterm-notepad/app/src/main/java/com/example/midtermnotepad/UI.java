package com.example.midtermnotepad;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.view.View;
import android.view.Window;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.util.Locale;

/** 主题、分类配色、边缘到边缘（edge-to-edge）与搜索高亮这些小工具。 */
public final class UI {

    private UI() {
    }

    /** 在 super.onCreate() 之前调用，按偏好换主题。 */
    public static void applyTheme(Activity activity) {
        activity.setTheme(Prefs.themeRes(Prefs.theme(activity)));
    }

    /**
     * API 36 强制 edge-to-edge：状态栏透明、图标颜色随主题切换，
     * 并把系统栏占位以 padding 的形式让给页头（顶部）和底部列表（底部），
     * 这样背景不会被切出一条色带。
     */
    public static void edgeToEdge(Activity activity, View topView, View bottomView) {
        Window window = activity.getWindow();
        WindowCompat.setDecorFitsSystemWindows(window, false);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);

        boolean lightIcons = Prefs.theme(activity) != Prefs.THEME_DARK;
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        controller.setAppearanceLightStatusBars(lightIcons);
        controller.setAppearanceLightNavigationBars(lightIcons);

        if (topView == null && bottomView == null) {
            return;
        }
        View root = activity.findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            if (topView != null) {
                topView.setPadding(topView.getPaddingLeft(), bars.top,
                        topView.getPaddingRight(), topView.getPaddingBottom());
            }
            if (bottomView != null) {
                bottomView.setPadding(bottomView.getPaddingLeft(), bottomView.getPaddingTop(),
                        bottomView.getPaddingRight(), bars.bottom);
            }
            return insets;
        });
    }

    /** 分类色值统一来自 res/values/colors.xml，避免 Java 里再写一遍十六进制。 */
    public static int categoryColor(Context context, int category) {
        switch (category) {
            case NotePad.CATEGORY_LIFE:
                return ContextCompat.getColor(context, R.color.cat_life);
            case NotePad.CATEGORY_STUDY:
                return ContextCompat.getColor(context, R.color.cat_study);
            case NotePad.CATEGORY_WORK:
                return ContextCompat.getColor(context, R.color.cat_work);
            case NotePad.CATEGORY_IDEA:
                return ContextCompat.getColor(context, R.color.cat_idea);
            default:
                return ContextCompat.getColor(context, R.color.cat_none);
        }
    }

    /** 分类中文名统一来自 res/values/strings.xml，与列表顶部的 chip 共用同一份文案。 */
    public static String categoryLabel(Context context, int category) {
        switch (category) {
            case NotePad.CATEGORY_LIFE:
                return context.getString(R.string.cat_life);
            case NotePad.CATEGORY_STUDY:
                return context.getString(R.string.cat_study);
            case NotePad.CATEGORY_WORK:
                return context.getString(R.string.cat_work);
            case NotePad.CATEGORY_IDEA:
                return context.getString(R.string.cat_idea);
            default:
                return context.getString(R.string.cat_none);
        }
    }

    /** 标题为空时的占位文案。 */
    public static String displayTitle(Context context, NoteItem note) {
        String title = note.title == null ? "" : note.title.trim();
        return title.isEmpty() ? context.getString(R.string.note_untitled) : title;
    }

    /** 列表摘要：压掉换行，截到 120 字；有关键词时围绕第一处命中截取。 */
    public static String snippet(String note, String keyword) {
        if (note == null) {
            return "";
        }
        String flat = note.replaceAll("[\\r\\n]+", " ").trim();
        if (keyword != null && !keyword.isEmpty()) {
            int at = flat.toLowerCase(Locale.CHINA).indexOf(keyword.toLowerCase(Locale.CHINA));
            if (at >= 0) {
                int start = Math.max(0, at - 24);
                int end = Math.min(flat.length(), at + keyword.length() + 60);
                String cut = flat.substring(start, end);
                return (start > 0 ? "…" : "") + cut + (end < flat.length() ? "…" : "");
            }
        }
        return flat.length() <= 120 ? flat : flat.substring(0, 120) + "…";
    }
}
