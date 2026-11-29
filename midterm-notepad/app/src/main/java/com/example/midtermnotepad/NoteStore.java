package com.example.midtermnotepad;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

/** 对 ContentProvider 的一层薄封装，所有方法都是同步的，调用方负责放到后台线程。 */
public class NoteStore {

    private static final String[] PROJECTION = {
            NotePad.Notes._ID,
            NotePad.Notes.COLUMN_NAME_TITLE,
            NotePad.Notes.COLUMN_NAME_NOTE,
            NotePad.Notes.COLUMN_NAME_CREATED,
            NotePad.Notes.COLUMN_NAME_MODIFIED,
            NotePad.Notes.COLUMN_NAME_CATEGORY,
    };

    public static final int SORT_MODIFIED = 0;
    public static final int SORT_CREATED = 1;
    public static final int SORT_TITLE = 2;

    public static String sortOrder(int sort) {
        switch (sort) {
            case SORT_CREATED:
                return NotePad.Notes.COLUMN_NAME_CREATED + " DESC";
            case SORT_TITLE:
                return NotePad.Notes.COLUMN_NAME_TITLE + " COLLATE NOCASE ASC";
            default:
                return NotePad.Notes.COLUMN_NAME_MODIFIED + " DESC";
        }
    }

    /**
     * 查询笔记列表。
     *
     * <p>筛选条件全部走占位符 + selectionArgs，不做字符串拼接；LIKE 的通配符位置交给
     * SQLite 处理，用户输入的 % 与 _ 用 ESCAPE 转义，避免被当成通配符。</p>
     *
     * @param keyword  标题或正文的模糊匹配关键词，null / 空串表示全部
     * @param category 分类过滤，负值表示不限
     */
    public static List<NoteItem> query(Context context, String keyword, int category, int sort) {
        Uri uri = NotePad.Notes.CONTENT_URI;
        List<String> parts = new ArrayList<>();
        List<String> args = new ArrayList<>();

        if (category >= 0) {
            parts.add(NotePad.Notes.COLUMN_NAME_CATEGORY + "=?");
            args.add(String.valueOf(category));
        }

        String word = keyword == null ? "" : keyword.trim();
        if (!word.isEmpty()) {
            String like = "%" + escapeLike(word) + "%";
            parts.add("(" + NotePad.Notes.COLUMN_NAME_TITLE + " LIKE ? ESCAPE '\\' OR "
                    + NotePad.Notes.COLUMN_NAME_NOTE + " LIKE ? ESCAPE '\\')");
            args.add(like);
            args.add(like);
        }

        String selection = parts.isEmpty() ? null : TextUtils.join(" AND ", parts);
        String[] selectionArgs = args.isEmpty() ? null : args.toArray(new String[0]);

        List<NoteItem> result = new ArrayList<>();
        ContentResolver resolver = context.getContentResolver();
        try (Cursor cursor = resolver.query(uri, PROJECTION, selection, selectionArgs,
                sortOrder(sort))) {
            if (cursor == null) {
                return result;
            }
            int idxId = cursor.getColumnIndexOrThrow(NotePad.Notes._ID);
            int idxTitle = cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE);
            int idxNote = cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_NOTE);
            int idxCreated = cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_CREATED);
            int idxModified = cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_MODIFIED);
            int idxCategory = cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_CATEGORY);
            while (cursor.moveToNext()) {
                result.add(new NoteItem(
                        cursor.getLong(idxId),
                        cursor.getString(idxTitle),
                        cursor.getString(idxNote),
                        cursor.getLong(idxCreated),
                        cursor.getLong(idxModified),
                        cursor.getInt(idxCategory)));
            }
        }
        return result;
    }

    public static int count(Context context) {
        ContentResolver resolver = context.getContentResolver();
        try (Cursor cursor = resolver.query(NotePad.Notes.CONTENT_URI,
                PROJECTION, null, null, null)) {
            return cursor == null ? 0 : cursor.getCount();
        }
    }

    public static NoteItem get(Context context, long id) {
        ContentResolver resolver = context.getContentResolver();
        Uri uri = ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, id);
        try (Cursor cursor = resolver.query(uri, PROJECTION, null, null, null)) {
            if (cursor == null || !cursor.moveToFirst()) {
                return null;
            }
            return new NoteItem(
                    cursor.getLong(cursor.getColumnIndexOrThrow(NotePad.Notes._ID)),
                    cursor.getString(cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE)),
                    cursor.getString(cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_NOTE)),
                    cursor.getLong(cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_CREATED)),
                    cursor.getLong(cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_MODIFIED)),
                    cursor.getInt(cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_CATEGORY)));
        }
    }

    /** 新建笔记，返回新 id，失败返回 -1。 */
    public static long insert(Context context, String title, String note, int category) {
        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_TITLE, title);
        values.put(NotePad.Notes.COLUMN_NAME_NOTE, note);
        values.put(NotePad.Notes.COLUMN_NAME_CATEGORY, category);
        Uri uri = context.getContentResolver().insert(NotePad.Notes.CONTENT_URI, values);
        return uri == null ? -1 : ContentUris.parseId(uri);
    }

    public static void update(Context context, long id, String title, String note, int category) {
        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_TITLE, title);
        values.put(NotePad.Notes.COLUMN_NAME_NOTE, note);
        values.put(NotePad.Notes.COLUMN_NAME_CATEGORY, category);
        Uri uri = ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, id);
        context.getContentResolver().update(uri, values, null, null);
    }

    public static void delete(Context context, long id) {
        Uri uri = ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, id);
        context.getContentResolver().delete(uri, null, null);
    }

    /** 转义 LIKE 通配符，配合 SQL 里的 ESCAPE '\' 使用。 */
    private static String escapeLike(String word) {
        return word.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
