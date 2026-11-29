package com.example.labwatch.util;

import androidx.annotation.Nullable;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Locale;

// Разбор received_at/ts: формат сервера/мока может быть любым —
// пробуем известные шаблоны по-ступенчато, при неудаче возвращаем null
// (вызывающий код падает обратно на текущее время)
public final class TimeFormatUtil {

    private TimeFormatUtil() {
    }

    // Разбирает строку в "HH:mm:ss"; если ни один шаблон не подошёл — null
    @Nullable
    public static String parseToTime(@Nullable String raw) {
        if (raw != null) {
            // ISO с миллисекундами и таймзоной (+05:00) — хвост SimpleDateFormat игнорирует
            String parsed = tryPattern(raw, "yyyy-MM-dd'T'HH:mm:ss", "HH:mm:ss");
            if (parsed == null) {
                // HTTP-формат (Sun, 22 Nov 2026 20:52:37 GMT)
                parsed = tryPattern(raw, "EEE, dd MMM yyyy HH:mm:ss 'GMT'", "HH:mm:ss");
            }
            if (parsed != null) return parsed;
        }
        return null;
    }

    // Для журнала инцидентов: дата + время, "dd.MM HH:mm"; если шаблоны не подошли — null
    @Nullable
    public static String parseToDateTime(@Nullable String raw) {
        if (raw != null) {
            String parsed = tryPattern(raw, "yyyy-MM-dd'T'HH:mm:ss", "dd.MM HH:mm");
            if (parsed == null) {
                parsed = tryPattern(raw, "EEE, dd MMM yyyy HH:mm:ss 'GMT'", "dd.MM HH:mm");
            }
            if (parsed != null) return parsed;
        }
        return null;
    }

    @Nullable
    private static String tryPattern(String raw, String inPattern, String outPattern) {
        try {
            SimpleDateFormat in = new SimpleDateFormat(inPattern, Locale.US);
            java.util.Date d = in.parse(raw);
            if (d == null) return null;
            SimpleDateFormat out = new SimpleDateFormat(outPattern, Locale.getDefault());
            return out.format(d);
        } catch (ParseException e) {
            return null;
        }
    }
}
