package com.example.japanese_vocabulary_learning_app.database;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;

// Bộ dữ liệu mẫu tự biên soạn, không phải danh sách JLPT chính thức.
final class SampleVocabulary {
    private SampleVocabulary() { }

    static void seed(SQLiteDatabase db) {
        seedN5Daily(db);
        seedN5Places(db);
        seedN4Study(db);
        seedN4Actions(db);
    }

    private static void seedN5Daily(SQLiteDatabase db) {
        addLesson(db, 1, "N5", "Sinh hoạt hằng ngày", 1);
        addWord(db, 101, 1, "起きる", "おきる", "thức dậy", "毎朝六時に起きます。", "Mỗi sáng tôi thức dậy lúc 6 giờ.");
        addWord(db, 102, 1, "寝る", "ねる", "ngủ", "十一時に寝ます。", "Tôi ngủ lúc 11 giờ.");
        addWord(db, 103, 1, "食べる", "たべる", "ăn", "パンを食べます。", "Tôi ăn bánh mì.");
        addWord(db, 104, 1, "飲む", "のむ", "uống", "水を飲みます。", "Tôi uống nước.");
        addWord(db, 105, 1, "行く", "いく", "đi", "学校へ行きます。", "Tôi đi đến trường.");
        addWord(db, 106, 1, "帰る", "かえる", "trở về", "家へ帰ります。", "Tôi trở về nhà.");
        addWord(db, 107, 1, "読む", "よむ", "đọc", "本を読みます。", "Tôi đọc sách.");
        addWord(db, 108, 1, "書く", "かく", "viết", "名前を書きます。", "Tôi viết tên.");
        addWord(db, 109, 1, "聞く", "きく", "nghe; hỏi", "音楽を聞きます。", "Tôi nghe nhạc.");
        addWord(db, 110, 1, "見る", "みる", "nhìn; xem", "テレビを見ます。", "Tôi xem tivi.");
    }

    private static void seedN5Places(SQLiteDatabase db) {
        addLesson(db, 2, "N5", "Đồ vật và nơi chốn", 2);
        addWord(db, 201, 2, "本", "ほん", "sách", "これは日本語の本です。", "Đây là sách tiếng Nhật.");
        addWord(db, 202, 2, "机", "つくえ", "bàn", "机の上に本があります。", "Có sách trên bàn.");
        addWord(db, 203, 2, "椅子", "いす", "ghế", "椅子に座ります。", "Tôi ngồi trên ghế.");
        addWord(db, 204, 2, "学校", "がっこう", "trường học", "学校は近いです。", "Trường học ở gần.");
        addWord(db, 205, 2, "駅", "えき", "nhà ga", "駅で友達に会います。", "Tôi gặp bạn ở nhà ga.");
        addWord(db, 206, 2, "店", "みせ", "cửa hàng", "この店は小さいです。", "Cửa hàng này nhỏ.");
        addWord(db, 207, 2, "家", "いえ", "nhà", "家に猫がいます。", "Ở nhà có mèo.");
        addWord(db, 208, 2, "部屋", "へや", "phòng", "部屋は明るいです。", "Căn phòng sáng.");
        addWord(db, 209, 2, "電車", "でんしゃ", "tàu điện", "電車で学校へ行きます。", "Tôi đi đến trường bằng tàu điện.");
        addWord(db, 210, 2, "傘", "かさ", "ô; dù", "傘を持って行きます。", "Tôi mang theo ô.");
    }

    private static void seedN4Study(SQLiteDatabase db) {
        addLesson(db, 3, "N4", "Học tập và công việc", 1);
        addWord(db, 301, 3, "試験", "しけん", "kỳ thi", "明日は試験があります。", "Ngày mai có kỳ thi.");
        addWord(db, 302, 3, "宿題", "しゅくだい", "bài tập về nhà", "宿題をしてから寝ます。", "Tôi làm bài tập rồi đi ngủ.");
        addWord(db, 303, 3, "授業", "じゅぎょう", "tiết học", "授業は九時に始まります。", "Tiết học bắt đầu lúc 9 giờ.");
        addWord(db, 304, 3, "練習", "れんしゅう", "luyện tập", "毎日日本語を練習します。", "Tôi luyện tiếng Nhật mỗi ngày.");
        addWord(db, 305, 3, "説明", "せつめい", "giải thích", "先生の説明を聞きました。", "Tôi đã nghe lời giải thích của giáo viên.");
        addWord(db, 306, 3, "準備", "じゅんび", "chuẩn bị", "旅行の準備をします。", "Tôi chuẩn bị cho chuyến đi.");
        addWord(db, 307, 3, "予定", "よてい", "dự định; lịch trình", "週末の予定を決めます。", "Tôi quyết định kế hoạch cuối tuần.");
        addWord(db, 308, 3, "経験", "けいけん", "kinh nghiệm", "いい経験になりました。", "Đó đã trở thành một kinh nghiệm tốt.");
        addWord(db, 309, 3, "相談", "そうだん", "trao đổi; bàn bạc", "先生に相談しました。", "Tôi đã trao đổi với giáo viên.");
        addWord(db, 310, 3, "連絡", "れんらく", "liên lạc", "あとで連絡します。", "Tôi sẽ liên lạc sau.");
    }

    private static void seedN4Actions(SQLiteDatabase db) {
        addLesson(db, 4, "N4", "Hành động và cảm xúc", 2);
        addWord(db, 401, 4, "間に合う", "まにあう", "kịp giờ", "電車に間に合いました。", "Tôi đã kịp chuyến tàu.");
        addWord(db, 402, 4, "遅れる", "おくれる", "trễ; muộn", "授業に遅れました。", "Tôi đã đến lớp muộn.");
        addWord(db, 403, 4, "続ける", "つづける", "tiếp tục", "勉強を続けます。", "Tôi tiếp tục học.");
        addWord(db, 404, 4, "比べる", "くらべる", "so sánh", "二つの値段を比べます。", "Tôi so sánh hai mức giá.");
        addWord(db, 405, 4, "片付ける", "かたづける", "dọn dẹp", "部屋を片付けます。", "Tôi dọn dẹp phòng.");
        addWord(db, 406, 4, "決める", "きめる", "quyết định", "旅行の日を決めます。", "Tôi quyết định ngày đi du lịch.");
        addWord(db, 407, 4, "直す", "なおす", "sửa; chỉnh lại", "間違いを直します。", "Tôi sửa lỗi sai.");
        addWord(db, 408, 4, "心配", "しんぱい", "lo lắng", "試験のことが心配です。", "Tôi lo lắng về kỳ thi.");
        addWord(db, 409, 4, "安心", "あんしん", "an tâm", "無事だと聞いて安心しました。", "Nghe tin an toàn tôi đã yên tâm.");
        addWord(db, 410, 4, "残念", "ざんねん", "đáng tiếc", "会えなくて残念です。", "Thật tiếc vì không thể gặp.");
    }

    private static void addLesson(SQLiteDatabase db, int lessonId, String level, String lessonName, int sortOrder) {
        ContentValues values = new ContentValues();
        values.put("id", lessonId);
        values.put("level", level);
        values.put("name", lessonName);
        values.put("sort_order", sortOrder);
        db.insertOrThrow("lessons", null, values);
    }

    private static void addWord(SQLiteDatabase db, int vocabularyId, int lessonId, String japanese,
                                String hiragana, String meaning, String example, String exampleMeaning) {
        ContentValues values = new ContentValues();
        values.put("id", vocabularyId);
        values.put("lesson_id", lessonId);
        values.put("japanese", japanese);
        values.put("hiragana", hiragana);
        values.put("meaning", meaning);
        values.put("example", example);
        values.put("example_meaning", exampleMeaning);
        db.insertOrThrow("vocabulary", null, values);
    }
}
