package com.example.japanese_vocabulary_learning_app.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class StudyDate {
    private StudyDate() { }

    public static String today() {
        return fromTimestamp(System.currentTimeMillis());
    }

    // Ngày theo múi giờ thiết bị tại thời điểm học, không đổi lại ngày cũ.
    public static String fromTimestamp(long timestamp) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(new Date(timestamp));
    }

    // Chuyển ngày lịch thành số ngày liên tục, không phụ thuộc DST.
    public static long dayNumber(String date) {
        if (date == null) {
            throw new IllegalArgumentException("Invalid study date: null");
        }
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        format.setLenient(false);
        try {
            Date parsed = format.parse(date);
            if (parsed == null || !format.format(parsed).equals(date)) {
                throw new IllegalArgumentException("Invalid study date: " + date);
            }
            return Math.floorDiv(parsed.getTime(), 86400000L);
        } catch (ParseException exception) {
            throw new IllegalArgumentException("Invalid study date: " + date, exception);
        }
    }
}
