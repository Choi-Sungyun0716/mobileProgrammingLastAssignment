package com.quizalarm.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AppDatabase extends SQLiteOpenHelper {
    private static final String DB_NAME = "quiz_alarm.db";
    private static final int DB_VERSION = 1;
    private static AppDatabase instance;

    public static synchronized AppDatabase getInstance(Context context) {
        if (instance == null) {
            instance = new AppDatabase(context.getApplicationContext());
        }
        return instance;
    }

    private AppDatabase(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE alarms ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "hour INTEGER NOT NULL,"
                + "minute INTEGER NOT NULL,"
                + "enabled INTEGER NOT NULL,"
                + "sound_uri TEXT,"
                + "domain TEXT NOT NULL,"
                + "question_count INTEGER NOT NULL,"
                + "target_accuracy INTEGER NOT NULL,"
                + "repeat_type TEXT NOT NULL,"
                + "repeat_days TEXT NOT NULL)");
        db.execSQL("CREATE TABLE questions ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "domain TEXT NOT NULL,"
                + "prompt TEXT NOT NULL,"
                + "choice1 TEXT NOT NULL,"
                + "choice2 TEXT NOT NULL,"
                + "choice3 TEXT NOT NULL,"
                + "choice4 TEXT NOT NULL,"
                + "answer_index INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE sessions ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "alarm_id INTEGER NOT NULL,"
                + "round INTEGER NOT NULL,"
                + "original_ids TEXT NOT NULL,"
                + "correct_ids TEXT NOT NULL,"
                + "queue_ids TEXT NOT NULL,"
                + "queue_index INTEGER NOT NULL,"
                + "status TEXT NOT NULL,"
                + "phase TEXT NOT NULL)");
        db.execSQL("CREATE TABLE attempts ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "session_id INTEGER NOT NULL,"
                + "round INTEGER NOT NULL,"
                + "question_id INTEGER NOT NULL,"
                + "selected_index INTEGER NOT NULL,"
                + "correct INTEGER NOT NULL)");
        seedQuestions(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS attempts");
        db.execSQL("DROP TABLE IF EXISTS sessions");
        db.execSQL("DROP TABLE IF EXISTS questions");
        db.execSQL("DROP TABLE IF EXISTS alarms");
        onCreate(db);
    }

    private void seedQuestions(SQLiteDatabase db) {
        // 직접 작성한 연습 문제. 기출 지문을 옮기지 않는다.
        insertQuestion(db, Domain.HISTORY, "훈민정음이 창제된 해로 옳은 것은?",
                "1392년", "1443년", "1446년", "1919년", 1);
        insertQuestion(db, Domain.HISTORY, "훈민정음이 반포된 해로 옳은 것은?",
                "1443년", "1392년", "1446년", "1592년", 2);
        insertQuestion(db, Domain.HISTORY, "조선을 건국한 인물은?",
                "왕건", "이순신", "세종", "이성계", 3);
        insertQuestion(db, Domain.HISTORY, "조선이 건국된 해는?",
                "918년", "1392년", "1910년", "1945년", 1);
        insertQuestion(db, Domain.HISTORY, "3·1 운동이 일어난 해는?",
                "1910년", "1945년", "1919년", "1894년", 2);
        insertQuestion(db, Domain.HISTORY, "임진왜란이 시작된 해는?",
                "1636년", "1392년", "1910년", "1592년", 3);
        insertQuestion(db, Domain.HISTORY, "고구려를 세운 인물로 알려진 사람은?",
                "온조", "주몽", "박혁거세", "왕건", 1);
        insertQuestion(db, Domain.HISTORY, "광복이 이루어진 해는?",
                "1948년", "1919년", "1945년", "1950년", 2);
        insertQuestion(db, Domain.HISTORY, "한글을 창제한 임금은?",
                "태조", "세조", "정조", "세종", 3);
        insertQuestion(db, Domain.HISTORY, "병자호란이 일어난 해는?",
                "1592년", "1636년", "1392년", "1910년", 1);
        insertQuestion(db, Domain.HISTORY, "삼국 통일을 완성한 신라의 왕은?",
                "무열왕", "문무왕", "진흥왕", "법흥왕", 1);
        insertQuestion(db, Domain.HISTORY, "대한민국 정부가 수립된 해는?",
                "1945년", "1948년", "1950년", "1960년", 1);

        insertQuestion(db, Domain.TOEIC, "The meeting was _____ because the manager was ill.",
                "invented", "postponed", "borrowed", "melted", 1);
        insertQuestion(db, Domain.TOEIC, "She has worked here _____ 2020.",
                "for", "during", "since", "while", 2);
        insertQuestion(db, Domain.TOEIC, "Could you _____ the window? It is cold.",
                "closed", "closing", "close", "to close", 2);
        insertQuestion(db, Domain.TOEIC, "The report must be _____ by Friday.",
                "submit", "submitting", "submits", "submitted", 3);
        insertQuestion(db, Domain.TOEIC, "I look forward to _____ you next week.",
                "see", "saw", "seeing", "seen", 2);
        insertQuestion(db, Domain.TOEIC, "There is not _____ milk in the fridge.",
                "many", "few", "any", "a few", 2);
        insertQuestion(db, Domain.TOEIC, "He speaks English _____ than his brother.",
                "fluent", "fluently", "more fluently", "most fluent", 2);
        insertQuestion(db, Domain.TOEIC, "The package _____ yesterday.",
                "delivers", "was delivered", "is delivering", "deliver", 1);
        insertQuestion(db, Domain.TOEIC, "If it rains tomorrow, we _____ the picnic.",
                "cancel", "canceled", "will cancel", "cancelling", 2);
        insertQuestion(db, Domain.TOEIC, "Please let me _____ if you need help.",
                "to know", "knowing", "known", "know", 3);
        insertQuestion(db, Domain.TOEIC, "This laptop is _____ expensive for me to buy.",
                "too", "enough", "such", "very much", 0);
        insertQuestion(db, Domain.TOEIC, "The documents _____ on the desk this morning.",
                "were", "was", "is", "be", 0);

        insertQuestion(db, Domain.LICENSE, "어린이 보호구역의 제한속도는?",
                "시속 30km", "시속 40km", "시속 50km", "시속 60km", 0);
        insertQuestion(db, Domain.LICENSE, "음주운전 단속 기준이 되는 혈중알코올농도는?",
                "0.01% 이상", "0.03% 이상", "0.08% 이상", "0.10% 이상", 1);
        insertQuestion(db, Domain.LICENSE, "안전띠를 매야 하는 좌석은?",
                "운전석만", "앞좌석만", "모든 좌석", "고속도로에서만", 2);
        insertQuestion(db, Domain.LICENSE, "보행자가 횡단보도를 건너고 있을 때 운전자는?",
                "경적을 울리며 통과한다", "일시정지하여 보행자를 보낸다", "속도를 높여 먼저 지나간다", "중앙선 쪽으로 피한다", 1);
        insertQuestion(db, Domain.LICENSE, "고속도로에서 이륜자동차의 통행은?",
                "긴급자동차를 제외하고 금지된다", "모든 이륜차가 가능하다", "주간에만 가능하다", "헬멧을 쓰면 가능하다", 0);
        insertQuestion(db, Domain.LICENSE, "황색 신호에서 정지선 앞에 안전하게 멈출 수 있을 때?",
                "빠르게 통과한다", "정지선 앞에 정지한다", "경적을 울린다", "유턴한다", 1);
        insertQuestion(db, Domain.LICENSE, "버스 전용차로가 운영 중일 때 승용차는?",
                "전용차로로 주행한다", "전용차로 밖의 차로로 주행한다", "갓길로 주행한다", "역주행한다", 1);
        insertQuestion(db, Domain.LICENSE, "교차로에서 우회전할 때 가장 먼저 확인할 것은?",
                "뒤차의 경적", "횡단하는 보행자", "연료량", "라디오 음량", 1);
        insertQuestion(db, Domain.LICENSE, "안개로 앞이 잘 보이지 않을 때 켜는 등은?",
                "실내등", "안개등", "번호등만", "후진등", 1);
        insertQuestion(db, Domain.LICENSE, "주정차가 금지되는 곳은?",
                "횡단보도", "지정된 주차장", "자기 집 차고", "공영주차장", 0);
        insertQuestion(db, Domain.LICENSE, "긴급자동차가 다가올 때 운전자는?",
                "속도를 높인다", "오른쪽으로 피하여 진로를 양보한다", "도로 중앙에 급정거한다", "경적으로 응답한다", 1);
        insertQuestion(db, Domain.LICENSE, "철길 건널목 차단기가 내려오고 있으면?",
                "속도를 높여 통과한다", "차단기 앞에 정지한다", "경적을 울리며 통과한다", "중앙선으로 피한다", 1);
    }

    private void insertQuestion(SQLiteDatabase db, String domain, String prompt,
                                String c1, String c2, String c3, String c4, int answer) {
        ContentValues values = new ContentValues();
        values.put("domain", domain);
        values.put("prompt", prompt);
        values.put("choice1", c1);
        values.put("choice2", c2);
        values.put("choice3", c3);
        values.put("choice4", c4);
        values.put("answer_index", answer);
        db.insert("questions", null, values);
    }

    public List<Alarm> getAlarms() {
        List<Alarm> alarms = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query("alarms", null, null, null, null, null, "hour, minute, id")) {
            while (cursor.moveToNext()) {
                alarms.add(readAlarm(cursor));
            }
        }
        return alarms;
    }

    public List<Alarm> getEnabledAlarms() {
        List<Alarm> alarms = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query("alarms", null, "enabled=1", null, null, null, "hour, minute, id")) {
            while (cursor.moveToNext()) {
                alarms.add(readAlarm(cursor));
            }
        }
        return alarms;
    }

    public Alarm getAlarm(long id) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query("alarms", null, "id=?", new String[]{String.valueOf(id)}, null, null, null)) {
            if (cursor.moveToFirst()) {
                return readAlarm(cursor);
            }
        }
        return null;
    }

    public long insertAlarm(Alarm alarm) {
        long id = getWritableDatabase().insert("alarms", null, alarmValues(alarm));
        alarm.id = id;
        return id;
    }

    public void updateAlarm(Alarm alarm) {
        getWritableDatabase().update("alarms", alarmValues(alarm), "id=?", new String[]{String.valueOf(alarm.id)});
    }

    public void deleteAlarm(long id) {
        SQLiteDatabase db = getWritableDatabase();
        deleteSessionsForAlarm(db, id);
        db.delete("alarms", "id=?", new String[]{String.valueOf(id)});
    }

    public int countQuestions(String domain) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM questions WHERE domain=?", new String[]{domain})) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        }
        return 0;
    }

    public Question getQuestion(long id) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query("questions", null, "id=?", new String[]{String.valueOf(id)}, null, null, null)) {
            if (cursor.moveToFirst()) {
                return readQuestion(cursor);
            }
        }
        return null;
    }

    public QuizSession getOngoingSession(long alarmId) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                "sessions", null, "alarm_id=? AND status=?",
                new String[]{String.valueOf(alarmId), QuizSession.ONGOING},
                null, null, "id DESC", "1")) {
            if (cursor.moveToFirst()) {
                return readSession(cursor);
            }
        }
        return null;
    }

    public QuizSession getAnyOngoingSession() {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                "sessions", null, "status=?",
                new String[]{QuizSession.ONGOING},
                null, null, "id DESC", "1")) {
            if (cursor.moveToFirst()) {
                return readSession(cursor);
            }
        }
        return null;
    }

    public QuizSession createSession(Alarm alarm) {
        SQLiteDatabase db = getWritableDatabase();
        List<Question> pool = new ArrayList<>();
        try (Cursor cursor = db.query("questions", null, "domain=?", new String[]{alarm.domain}, null, null, null)) {
            while (cursor.moveToNext()) {
                pool.add(readQuestion(cursor));
            }
        }
        if (pool.isEmpty()) {
            return null;
        }
        Collections.shuffle(pool);
        int count = Math.min(alarm.questionCount, pool.size());
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ids.add(pool.get(i).id);
        }
        deleteSessionsForAlarm(db, alarm.id);

        QuizSession session = new QuizSession();
        session.alarmId = alarm.id;
        session.round = 1;
        session.originalIds = ids;
        session.correctIds = new ArrayList<>();
        session.queueIds = new ArrayList<>(ids);
        session.queueIndex = 0;
        session.status = QuizSession.ONGOING;
        session.phase = QuizSession.PHASE_QUIZ;
        session.id = db.insert("sessions", null, sessionValues(session));
        return session;
    }

    public void updateSession(QuizSession session) {
        getWritableDatabase().update("sessions", sessionValues(session), "id=?", new String[]{String.valueOf(session.id)});
    }

    public void insertAttempt(long sessionId, int round, long questionId, int selectedIndex, boolean correct) {
        ContentValues values = new ContentValues();
        values.put("session_id", sessionId);
        values.put("round", round);
        values.put("question_id", questionId);
        values.put("selected_index", selectedIndex);
        values.put("correct", correct ? 1 : 0);
        getWritableDatabase().insert("attempts", null, values);
    }

    private void deleteSessionsForAlarm(SQLiteDatabase db, long alarmId) {
        try (Cursor cursor = db.query("sessions", new String[]{"id"}, "alarm_id=?",
                new String[]{String.valueOf(alarmId)}, null, null, null)) {
            while (cursor.moveToNext()) {
                db.delete("attempts", "session_id=?", new String[]{String.valueOf(cursor.getLong(0))});
            }
        }
        db.delete("sessions", "alarm_id=?", new String[]{String.valueOf(alarmId)});
    }

    private ContentValues alarmValues(Alarm alarm) {
        ContentValues values = new ContentValues();
        values.put("hour", alarm.hour);
        values.put("minute", alarm.minute);
        values.put("enabled", alarm.enabled ? 1 : 0);
        values.put("sound_uri", alarm.soundUri);
        values.put("domain", alarm.domain);
        values.put("question_count", alarm.questionCount);
        values.put("target_accuracy", alarm.targetAccuracy);
        values.put("repeat_type", alarm.repeatType);
        values.put("repeat_days", alarm.repeatDays == null ? "" : alarm.repeatDays);
        return values;
    }

    private ContentValues sessionValues(QuizSession session) {
        ContentValues values = new ContentValues();
        values.put("alarm_id", session.alarmId);
        values.put("round", session.round);
        values.put("original_ids", QuizSession.joinIds(session.originalIds));
        values.put("correct_ids", QuizSession.joinIds(session.correctIds));
        values.put("queue_ids", QuizSession.joinIds(session.queueIds));
        values.put("queue_index", session.queueIndex);
        values.put("status", session.status);
        values.put("phase", session.phase);
        return values;
    }

    private Alarm readAlarm(Cursor cursor) {
        Alarm alarm = new Alarm();
        alarm.id = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
        alarm.hour = cursor.getInt(cursor.getColumnIndexOrThrow("hour"));
        alarm.minute = cursor.getInt(cursor.getColumnIndexOrThrow("minute"));
        alarm.enabled = cursor.getInt(cursor.getColumnIndexOrThrow("enabled")) == 1;
        alarm.soundUri = cursor.getString(cursor.getColumnIndexOrThrow("sound_uri"));
        alarm.domain = cursor.getString(cursor.getColumnIndexOrThrow("domain"));
        alarm.questionCount = cursor.getInt(cursor.getColumnIndexOrThrow("question_count"));
        alarm.targetAccuracy = cursor.getInt(cursor.getColumnIndexOrThrow("target_accuracy"));
        alarm.repeatType = cursor.getString(cursor.getColumnIndexOrThrow("repeat_type"));
        alarm.repeatDays = cursor.getString(cursor.getColumnIndexOrThrow("repeat_days"));
        if (alarm.soundUri == null) {
            alarm.soundUri = "";
        }
        if (alarm.repeatDays == null) {
            alarm.repeatDays = "";
        }
        return alarm;
    }

    private Question readQuestion(Cursor cursor) {
        Question question = new Question();
        question.id = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
        question.domain = cursor.getString(cursor.getColumnIndexOrThrow("domain"));
        question.prompt = cursor.getString(cursor.getColumnIndexOrThrow("prompt"));
        question.choice1 = cursor.getString(cursor.getColumnIndexOrThrow("choice1"));
        question.choice2 = cursor.getString(cursor.getColumnIndexOrThrow("choice2"));
        question.choice3 = cursor.getString(cursor.getColumnIndexOrThrow("choice3"));
        question.choice4 = cursor.getString(cursor.getColumnIndexOrThrow("choice4"));
        question.answerIndex = cursor.getInt(cursor.getColumnIndexOrThrow("answer_index"));
        return question;
    }

    private QuizSession readSession(Cursor cursor) {
        QuizSession session = new QuizSession();
        session.id = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
        session.alarmId = cursor.getLong(cursor.getColumnIndexOrThrow("alarm_id"));
        session.round = cursor.getInt(cursor.getColumnIndexOrThrow("round"));
        session.originalIds = QuizSession.parseIds(cursor.getString(cursor.getColumnIndexOrThrow("original_ids")));
        session.correctIds = QuizSession.parseIds(cursor.getString(cursor.getColumnIndexOrThrow("correct_ids")));
        session.queueIds = QuizSession.parseIds(cursor.getString(cursor.getColumnIndexOrThrow("queue_ids")));
        session.queueIndex = cursor.getInt(cursor.getColumnIndexOrThrow("queue_index"));
        session.status = cursor.getString(cursor.getColumnIndexOrThrow("status"));
        session.phase = cursor.getString(cursor.getColumnIndexOrThrow("phase"));
        return session;
    }
}
