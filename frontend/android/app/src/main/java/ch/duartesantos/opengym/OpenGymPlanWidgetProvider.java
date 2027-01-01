package ch.duartesantos.opengym;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.util.ArrayMap;
import android.util.SizeF;
import android.view.View;
import android.widget.RemoteViews;
import java.util.Map;
import org.json.JSONObject;

/**
 * The plan widget: today's workout with its exercises and, when it is tall enough, the whole week
 * under it. PlanContent decides the words, from the same snapshot as the other widget
 * (OpenGymWidgetProvider). A tap on today starts that workout through the app's usual start, a tap
 * on the week opens the plan.
 */
public class OpenGymPlanWidgetProvider extends AppWidgetProvider {
    // The shapes, smallest first: how many rows today gets, and whether the week is under it.
    static final int[] ROOM = {2, 4, 6, 3, 5, 8};
    static final boolean[] WEEK = {false, false, false, true, true, true};
    static final float MIN_W = 180;
    // What the layouts add up to, in dp at the normal text size.
    private static final float HEAD = 50, ROW = 20, WEEK_BLOCK = 176;

    /** The height shape `i` needs. `scale` is the phone's text size: bigger text needs more. */
    static float minHeight(int i, float scale) {
        return (HEAD + ROOM[i] * ROW + (WEEK[i] ? WEEK_BLOCK : 0)) * Math.max(1f, scale);
    }

    /** The biggest shape that fits a widget `h` dp tall (0 when the launcher has not said). */
    static int shapeFor(int h, float scale) {
        int best = 0;
        for (int i = 0; i < ROOM.length; i++) if (minHeight(i, scale) <= h) best = i;
        return best;
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) draw(context, mgr, id);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager mgr, int id, Bundle options) {
        draw(context, mgr, id);
    }

    /** Every plan widget on the Home Screen, drawn again (after the app wrote a new snapshot). */
    static void updateAll(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        for (int id : mgr.getAppWidgetIds(new ComponentName(context, OpenGymPlanWidgetProvider.class))) draw(context, mgr, id);
    }

    static void draw(Context context, AppWidgetManager mgr, int id) {
        try {
            mgr.updateAppWidget(id, build(context, mgr, id));
        } catch (Exception e) {
            // A widget the launcher no longer has: nothing to draw.
        }
    }

    static RemoteViews build(Context context, AppWidgetManager mgr, int id) {
        JSONObject snap = OpenGymWidgetProvider.snapshot(context);
        PlanContent c = PlanContent.of(snap, OpenGymWidgetProvider.today(), context.getString(R.string.widget_empty));
        int accent = OpenGymWidgetProvider.readableOn(OpenGymWidgetProvider.accentOf(snap), context.getColor(R.color.widget_bg));
        float scale = context.getResources().getConfiguration().fontScale;
        // Android 12 and later picks the shape itself while the widget is being resized (#981).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Map<SizeF, RemoteViews> shapes = new ArrayMap<>();
            for (int i = 0; i < ROOM.length; i++) shapes.put(new SizeF(MIN_W, minHeight(i, scale)), shape(context, id, c, accent, i));
            return new RemoteViews(shapes);
        }
        Bundle opts = mgr.getAppWidgetOptions(id);
        int h = opts == null ? 0 : opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0);
        return shape(context, id, c, accent, shapeFor(h, scale));
    }

    private static RemoteViews shape(Context context, int id, PlanContent c, int accent, int shape) {
        String pkg = context.getPackageName();
        RemoteViews v = new RemoteViews(pkg, R.layout.widget_plan);
        v.setTextViewText(R.id.plan_title, c.title);
        v.setTextViewText(R.id.plan_side, c.side);
        v.setTextColor(R.id.plan_side, accent);
        v.setInt(R.id.plan_icon, "setColorFilter", accent);
        v.removeAllViews(R.id.plan_rows);
        for (PlanContent.Row r : c.rowsFor(ROOM[shape])) {
            RemoteViews row = new RemoteViews(pkg, R.layout.widget_plan_row);
            row.setTextViewText(R.id.row_name, r.name);
            row.setTextViewText(R.id.row_line, r.line);
            v.addView(R.id.plan_rows, row);
        }
        // Request codes of their own: an intent with another link and the same code is another intent
        // (the data is part of it), so these never meet the other widget's.
        v.setOnClickPendingIntent(R.id.widget_root, OpenGymWidgetProvider.open(context, c.link, id * 4));
        boolean week = WEEK[shape] && !c.days.isEmpty();
        v.setViewVisibility(R.id.plan_week, week ? View.VISIBLE : View.GONE);
        if (!week) return v;
        v.setOnClickPendingIntent(R.id.plan_week, OpenGymWidgetProvider.open(context, "opengym://plan", id * 4 + 1));
        v.setTextViewText(R.id.week_title, c.weekTitle);
        v.setTextViewText(R.id.week_side, c.weekSide);
        v.removeAllViews(R.id.week_rows);
        int text = context.getColor(R.color.widget_text), dim = context.getColor(R.color.widget_text_2);
        for (PlanContent.Day d : c.days) {
            RemoteViews row = new RemoteViews(pkg, R.layout.widget_plan_day);
            row.setTextViewText(R.id.day_wd, d.weekday);
            row.setTextViewText(R.id.day_name, d.name);
            row.setTextViewText(R.id.day_side, d.side);
            row.setTextColor(R.id.day_wd, d.today ? accent : dim);
            row.setTextColor(R.id.day_name, d.today ? accent : d.rest ? dim : text);
            row.setTextColor(R.id.day_side, d.done ? accent : dim);
            v.addView(R.id.week_rows, row);
        }
        return v;
    }
}
