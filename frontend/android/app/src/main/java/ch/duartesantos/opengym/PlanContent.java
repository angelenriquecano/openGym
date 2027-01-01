package ch.duartesantos.opengym;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * What the plan widget says (OpenGymPlanWidgetProvider draws it): today's workout with its
 * exercises, and the seven days of this calendar week. Read from the snapshot's `plan`
 * (lib/widgets.js planOf), which carries this week and the next, so the widget turns the day and
 * the week by itself when the app stays closed. No Android in here, so the JVM tests can run it
 * (PlanContentTest).
 */
final class PlanContent {
    /** One line of today's list: an exercise and its target. */
    static final class Row {
        final String name, line;
        Row(String name, String line) { this.name = name; this.line = line; }
    }

    /** One day of the week list. */
    static final class Day {
        final String weekday, name, side;
        final boolean today, done, rest;
        Day(String weekday, String name, String side, boolean today, boolean done, boolean rest) {
            this.weekday = weekday;
            this.name = name;
            this.side = side;
            this.today = today;
            this.done = done;
            this.rest = rest;
        }
    }

    /** "Today" and the workout's name, or that it is a rest day. */
    String title = "";
    /** At the title's right: how long it takes, that it is done, or that it is running. */
    String side = "";
    /** Today's exercises; on a rest day the next workout as its only row. */
    final List<Row> rows = new ArrayList<>();
    /** How many exercises the snapshot left out of `rows`. */
    int more = 0;
    /** "and {0} more", in the app's language. */
    String moreText = "";
    String weekTitle = "";
    /** Workouts done this week of those planned, and the streak. */
    String weekSide = "";
    /** Seven days, or none when the snapshot is too old to know this week. */
    final List<Day> days = new ArrayList<>();
    String link = "opengym://plan";

    private PlanContent() {}

    /** `today` is the phone's date, YYYY-MM-DD; `snap` may be null (the app never wrote one). */
    static PlanContent of(JSONObject snap, String today, String emptyText) {
        PlanContent c = new PlanContent();
        JSONArray plan = snap == null ? null : snap.optJSONArray("plan");
        int at = indexOf(plan, today);
        if (at < 0) {
            // Nothing written yet, by an older version, or more than a week ago.
            c.title = "openGym";
            c.rows.add(new Row(emptyText, ""));
            c.link = "opengym://home";
            return c;
        }
        JSONObject labels = snap.optJSONObject("labels");
        String restDay = label(labels, "restDay", "Rest day"), freeDay = label(labels, "freeDay", "Free day"), doneWord = label(labels, "done", "Done");
        // `done` and a running workout are only right on the day the snapshot was written.
        boolean fresh = today.equals(snap.optString("today", ""));
        JSONObject day = plan.optJSONObject(at);
        String name = str(day, "name");
        boolean done = fresh && day.optBoolean("done", false);
        c.title = label(labels, "today", "Today") + " \u00b7 " + (!name.isEmpty() ? name : day.optBoolean("free", false) ? freeDay : restDay);
        c.moreText = label(labels, "andMore", "and {0} more");
        if (fresh && snap.optJSONObject("active") != null) {
            c.side = label(labels, "running", "Workout running");
            c.link = "opengym://start";
        } else if (done) {
            c.side = "\u2713 " + doneWord;
        } else if (!name.isEmpty()) {
            c.side = str(day, "time");
            String start = WidgetContent.startLink(day.optJSONArray("ids"));
            if (start.startsWith("opengym://start")) c.link = start;
        }
        if (name.isEmpty()) {
            JSONObject next = nextAfter(plan, at);
            if (next != null) c.rows.add(new Row(label(labels, "upNext", "Up next") + ": " + str(next, "name"), str(next, "wd")));
        } else {
            JSONArray ex = day.optJSONArray("exercises");
            for (int i = 0; ex != null && i < ex.length(); i++) {
                JSONObject e = ex.optJSONObject(i);
                if (e != null) c.rows.add(new Row(str(e, "name"), str(e, "line")));
            }
            c.more = day.optInt("more", 0);
        }

        // The plan starts on the first day of a week and holds whole weeks.
        int from = at - at % 7;
        if (from + 7 > plan.length()) return c;
        int planned = 0, trained = 0;
        for (int i = from; i < from + 7; i++) {
            JSONObject d = plan.optJSONObject(i);
            String n = str(d, "name");
            boolean isDone = d != null && d.optBoolean("done", false);
            if (!n.isEmpty()) planned++;
            if (isDone) trained++;
            c.days.add(new Day(str(d, "wd"), !n.isEmpty() ? n : d != null && d.optBoolean("free", false) ? freeDay : restDay, isDone ? "\u2713" : str(d, "time"), i == at, isDone, n.isEmpty()));
        }
        c.weekTitle = label(labels, "thisWeek", "This week");
        JSONObject wk = snap.optJSONObject("week");
        // The app's own count while it is of this week; otherwise what the days say. Its plan is the
        // weekdays' alone, so a week of dated sessions has none there and the days say it too.
        boolean thisWeek = from == 0 && wk != null;
        int of = thisWeek && wk.optInt("planned", 0) > 0 ? wk.optInt("planned", 0) : planned;
        int n = thisWeek ? wk.optInt("done", 0) : trained;
        String tally = of > 0 ? n + " / " + of : n > 0 ? String.valueOf(n) : "";
        JSONObject st = snap.optJSONObject("streakInfo");
        String streak = st != null && st.optInt("current", 0) > 0 ? str(st, "line") : "";
        c.weekSide = tally.isEmpty() ? streak : streak.isEmpty() ? tally : tally + " \u00b7 " + streak;
        return c;
    }

    /** Today's rows for a widget with room for `room` of them: the last one says what is left out. */
    List<Row> rowsFor(int room) {
        int total = rows.size() + more;
        if (more == 0 && total <= room) return rows;
        int shown = Math.min(rows.size(), Math.max(0, room - 1));
        List<Row> out = new ArrayList<>(rows.subList(0, shown));
        out.add(new Row(moreText.replace("{0}", String.valueOf(total - shown)), ""));
        return out;
    }

    private static int indexOf(JSONArray plan, String iso) {
        for (int i = 0; plan != null && i < plan.length(); i++) {
            JSONObject d = plan.optJSONObject(i);
            if (d != null && iso.equals(d.optString("iso", ""))) return i;
        }
        return -1;
    }

    private static JSONObject nextAfter(JSONArray plan, int at) {
        for (int i = at + 1; i < plan.length(); i++) {
            JSONObject d = plan.optJSONObject(i);
            if (!str(d, "name").isEmpty()) return d;
        }
        return null;
    }

    private static String str(JSONObject o, String key) {
        return o == null || o.isNull(key) ? "" : o.optString(key, "");
    }

    private static String label(JSONObject labels, String key, String fallback) {
        String s = str(labels, key);
        return s.isEmpty() ? fallback : s;
    }
}
