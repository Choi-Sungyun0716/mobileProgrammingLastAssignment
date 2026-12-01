package com.quizalarm.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class AppDatabase extends SQLiteOpenHelper {
    private static final String DB_NAME = "quiz_alarm.db";
    private static final int DB_VERSION = 2;
    private static AppDatabase instance;
    private final Context appContext;

    public static synchronized AppDatabase getInstance(Context context) {
        if (instance == null) {
            instance = new AppDatabase(context.getApplicationContext());
        }
        return instance;
    }

    private AppDatabase(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
        this.appContext = context.getApplicationContext();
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
                + "phase TEXT NOT NULL,"
                + "fired_at INTEGER NOT NULL,"
                + "domain TEXT NOT NULL,"
                + "hour INTEGER NOT NULL,"
                + "minute INTEGER NOT NULL)");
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
        if (oldVersion < 2) {
            ensureColumn(db, "sessions", "fired_at", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(db, "sessions", "domain", "TEXT");
            ensureColumn(db, "sessions", "hour", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(db, "sessions", "minute", "INTEGER NOT NULL DEFAULT 0");
            db.execSQL("UPDATE sessions SET "
                    + "domain = COALESCE((SELECT alarms.domain FROM alarms WHERE alarms.id = sessions.alarm_id), ''), "
                    + "hour = COALESCE((SELECT alarms.hour FROM alarms WHERE alarms.id = sessions.alarm_id), hour), "
                    + "minute = COALESCE((SELECT alarms.minute FROM alarms WHERE alarms.id = sessions.alarm_id), minute) "
                    + "WHERE domain IS NULL OR domain = ''");
            db.execSQL("DELETE FROM questions");
            seedQuestions(db);
        }
    }

    private void seedQuestions(SQLiteDatabase db) {
        // 직접 작성한 연습 문제. 기출 지문을 옮기지 않는다.
        try {
            JSONArray array = new JSONArray(readAsset("questions.json"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                JSONArray choices = item.getJSONArray("choices");
                insertQuestion(db, item.getString("domain"), item.getString("prompt"),
                        choices.getString(0), choices.getString(1),
                        choices.getString(2), choices.getString(3),
                        item.getInt("answer"));
            }
        } catch (JSONException exception) {
            throw new IllegalStateException("문제 파일을 해석할 수 없습니다.", exception);
        }
    }

    private String readAsset(String name) {
        StringBuilder builder = new StringBuilder();
        try (InputStream input = appContext.getAssets().open(name);
             BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("문제 파일을 읽을 수 없습니다.", exception);
        }
        return builder.toString();
    }

    private void ensureColumn(SQLiteDatabase db, String table, String column, String definition) {
        try (Cursor cursor = db.rawQuery("PRAGMA table_info(" + table + ")", null)) {
            while (cursor.moveToNext()) {
                if (column.equalsIgnoreCase(cursor.getString(cursor.getColumnIndexOrThrow("name")))) {
                    return;
                }
            }
        }
        db.execSQL("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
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
        getWritableDatabase().delete("alarms", "id=?", new String[]{String.valueOf(id)});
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
        QuizSession ongoing = getOngoingSession(alarm.id);
        if (ongoing != null) {
            return ongoing;
        }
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
        LinkedHashSet<Long> picked = new LinkedHashSet<>();
        HashSet<String> prompts = new HashSet<>();
        for (Question question : pool) {
            if (question.id <= 0 || question.prompt == null) {
                continue;
            }
            if (!prompts.add(question.prompt.trim())) {
                continue;
            }
            if (!picked.add(question.id)) {
                continue;
            }
            if (picked.size() >= alarm.questionCount) {
                break;
            }
        }
        if (picked.isEmpty()) {
            return null;
        }
        List<Long> ids = new ArrayList<>(picked);

        QuizSession session = new QuizSession();
        session.alarmId = alarm.id;
        session.round = 1;
        session.originalIds = ids;
        session.correctIds = new ArrayList<>();
        session.queueIds = new ArrayList<>(ids);
        session.queueIndex = 0;
        session.status = QuizSession.ONGOING;
        session.phase = QuizSession.PHASE_QUIZ;
        session.firedAt = System.currentTimeMillis();
        session.domain = alarm.domain == null ? "" : alarm.domain;
        session.hour = alarm.hour;
        session.minute = alarm.minute;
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

    public Set<String> getNoteDateKeys() {
        Set<String> keys = new HashSet<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.rawQuery("SELECT fired_at FROM sessions WHERE fired_at>0", null)) {
            Calendar calendar = Calendar.getInstance();
            while (cursor.moveToNext()) {
                calendar.setTimeInMillis(cursor.getLong(0));
                keys.add(String.format(Locale.KOREA, "%04d-%02d-%02d",
                        calendar.get(Calendar.YEAR),
                        calendar.get(Calendar.MONTH) + 1,
                        calendar.get(Calendar.DAY_OF_MONTH)));
            }
        }
        return keys;
    }

    public boolean hasUndatedNotes() {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.rawQuery("SELECT 1 FROM sessions WHERE fired_at<=0 LIMIT 1", null)) {
            return cursor.moveToFirst();
        }
    }

    public void deleteNoteSession(long sessionId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("attempts", "session_id=?", new String[]{String.valueOf(sessionId)});
        db.delete("sessions", "id=?", new String[]{String.valueOf(sessionId)});
    }

    public void deleteNotesBetween(long startInclusive, long endExclusive) {
        deleteNotesWhere("fired_at>=? AND fired_at<?",
                new String[]{String.valueOf(startInclusive), String.valueOf(endExclusive)});
    }

    public void deleteUndatedNotes() {
        deleteNotesWhere("fired_at<=0", null);
    }

    public void deleteAllNotes() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("attempts", null, null);
        db.delete("sessions", null, null);
    }

    private void deleteNotesWhere(String selection, String[] args) {
        SQLiteDatabase db = getWritableDatabase();
        List<Long> ids = new ArrayList<>();
        try (Cursor cursor = db.query("sessions", new String[]{"id"}, selection, args, null, null, null)) {
            while (cursor.moveToNext()) {
                ids.add(cursor.getLong(0));
            }
        }
        for (Long id : ids) {
            db.delete("attempts", "session_id=?", new String[]{String.valueOf(id)});
            db.delete("sessions", "id=?", new String[]{String.valueOf(id)});
        }
    }

    public List<NoteRecord> getNoteRecords(Long startInclusive, Long endExclusive) {
        List<QuizSession> sessions = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String selection = null;
        String[] args = null;
        if (startInclusive != null && endExclusive != null) {
            selection = "fired_at>=? AND fired_at<?";
            args = new String[]{String.valueOf(startInclusive), String.valueOf(endExclusive)};
        } else if (startInclusive != null) {
            selection = "fired_at<=?";
            args = new String[]{String.valueOf(startInclusive)};
        }
        try (Cursor cursor = db.query("sessions", null, selection, args, null, null, "fired_at DESC, id DESC")) {
            while (cursor.moveToNext()) {
                sessions.add(readSession(cursor));
            }
        }
        List<NoteRecord> records = new ArrayList<>();
        for (QuizSession session : sessions) {
            NoteRecord record = new NoteRecord();
            record.sessionId = session.id;
            record.firedAt = session.firedAt;
            record.domain = session.domain;
            record.hour = session.hour;
            record.minute = session.minute;
            record.status = session.status;
            for (Long questionId : session.originalIds) {
                NoteRecord.NoteItem item = new NoteRecord.NoteItem();
                Question question = getQuestion(questionId);
                if (question == null) {
                    question = new Question();
                    question.id = questionId;
                    question.prompt = "";
                    question.choice1 = "-";
                    question.choice2 = "-";
                    question.choice3 = "-";
                    question.choice4 = "-";
                    question.answerIndex = 0;
                }
                item.question = question;
                item.answeredCorrectly = session.correctIds.contains(questionId);
                try (Cursor attempts = db.query(
                        "attempts",
                        new String[]{"round", "selected_index", "correct"},
                        "session_id=? AND question_id=?",
                        new String[]{String.valueOf(session.id), String.valueOf(questionId)},
                        null, null, "id ASC")) {
                    while (attempts.moveToNext()) {
                        NoteRecord.NoteAttempt attempt = new NoteRecord.NoteAttempt();
                        attempt.round = attempts.getInt(0);
                        attempt.selectedIndex = attempts.getInt(1);
                        attempt.correct = attempts.getInt(2) == 1;
                        if (!attempt.correct) {
                            item.wrongCount++;
                        }
                        if (attempt.correct) {
                            item.answeredCorrectly = true;
                        }
                        item.attempts.add(attempt);
                    }
                }
                record.items.add(item);
            }
            records.add(record);
        }
        return records;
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
        values.put("fired_at", session.firedAt);
        values.put("domain", session.domain == null ? "" : session.domain);
        values.put("hour", session.hour);
        values.put("minute", session.minute);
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
        session.firedAt = cursor.getLong(cursor.getColumnIndexOrThrow("fired_at"));
        session.domain = cursor.getString(cursor.getColumnIndexOrThrow("domain"));
        session.hour = cursor.getInt(cursor.getColumnIndexOrThrow("hour"));
        session.minute = cursor.getInt(cursor.getColumnIndexOrThrow("minute"));
        if (session.domain == null) {
            session.domain = "";
        }
        return session;
    }
}
