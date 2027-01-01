package ch.duartesantos.opengym;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

/** What the plan widget says for a snapshot (lib/widgets.js planOf writes it). */
public class PlanContentTest {
    // Wednesday, in the week of Monday 2026-10-12: A on Monday (done), B on Wednesday, A on Friday.
    private static final String TODAY = "2026-10-14";

    private static JSONObject snap() throws Exception {
        JSONArray plan = new JSONArray();
        for (int i = 0; i < 14; i++) {
            JSONObject d = new JSONObject().put("iso", "2026-10-" + (12 + i)).put("wd", "d" + i % 7).put("name", JSONObject.NULL);
            int wd = i % 7;
            if (wd == 0 || wd == 2 || wd == 4) {
                d.put("name", wd == 2 ? "B" : "A").put("done", i == 0);
                if (i >= 2) {
                    JSONArray ex = new JSONArray();
                    for (int k = 0; k < 5; k++) ex.put(new JSONObject().put("name", "E" + k).put("line", "3 x 10"));
                    d.put("time", "~30 min").put("ids", new JSONArray().put(wd == 2 ? "rb" : "ra")).put("exercises", ex).put("more", 1);
                }
            }
            plan.put(d);
        }
        return new JSONObject().put("today", TODAY).put("plan", plan)
                .put("week", new JSONObject().put("done", 1).put("planned", 3))
                .put("streakInfo", new JSONObject().put("current", 4).put("line", "Racha de 4 semanas"))
                .put("labels", new JSONObject().put("today", "Hoy").put("restDay", "Descanso").put("upNext", "A continuación")
                        .put("andMore", "y {0} más").put("done", "Hecho").put("thisWeek", "Esta semana"));
    }

    @Test
    public void todayWithItsExercisesAndTheWeek() throws Exception {
        PlanContent c = PlanContent.of(snap(), TODAY, "empty");
        assertEquals("Hoy \u00b7 B", c.title);
        assertEquals("~30 min", c.side);
        assertEquals("opengym://start?r=rb", c.link);
        assertEquals(5, c.rows.size());
        assertEquals("E0", c.rows.get(0).name);
        assertEquals(7, c.days.size());
        assertEquals("\u2713", c.days.get(0).side);
        assertTrue(c.days.get(1).rest);
        assertEquals("Descanso", c.days.get(1).name);
        assertTrue(c.days.get(2).today);
        assertEquals("1 / 3 \u00b7 Racha de 4 semanas", c.weekSide);
        // Sessions on dates only: the app counts no planned weekdays, the days still do.
        JSONObject s = snap();
        s.getJSONObject("week").put("planned", 0);
        assertEquals("1 / 3 \u00b7 Racha de 4 semanas", PlanContent.of(s, TODAY, "").weekSide);
    }

    @Test
    public void theLastRowSaysWhatDoesNotFit() throws Exception {
        PlanContent c = PlanContent.of(snap(), TODAY, "");
        List<PlanContent.Row> r = c.rowsFor(3);
        assertEquals(3, r.size());
        assertEquals("y 4 más", r.get(2).name);
        assertEquals("y 1 más", c.rowsFor(8).get(5).name);
        assertEquals(6, c.rowsFor(6).size());
    }

    @Test
    public void aFreedDayIsNotJustARestDay() throws Exception {
        JSONObject s = snap();
        s.getJSONObject("labels").put("freeDay", "Libre");
        s.getJSONArray("plan").getJSONObject(2).put("name", JSONObject.NULL).put("free", true);
        PlanContent c = PlanContent.of(s, TODAY, "");
        assertEquals("Hoy \u00b7 Libre", c.title);
        assertEquals("Libre", c.days.get(2).name);
        assertEquals("Descanso", c.days.get(1).name);
    }

    @Test
    public void doneTodayAndRunning() throws Exception {
        JSONObject s = snap();
        s.getJSONArray("plan").getJSONObject(2).put("done", true);
        PlanContent c = PlanContent.of(s, TODAY, "");
        assertEquals("\u2713 Hecho", c.side);
        assertEquals("opengym://plan", c.link);
        s.put("active", new JSONObject().put("name", "B"));
        assertEquals("opengym://start", PlanContent.of(s, TODAY, "").link);
    }

    @Test
    public void turnsTheDayAndTheWeekWithoutTheApp() throws Exception {
        PlanContent rest = PlanContent.of(snap(), "2026-10-15", "");
        assertEquals("Hoy \u00b7 Descanso", rest.title);
        assertEquals("A continuación: A", rest.rows.get(0).name);
        assertEquals("d4", rest.rows.get(0).line);
        PlanContent next = PlanContent.of(snap(), "2026-10-19", "");
        assertEquals("Hoy \u00b7 A", next.title);
        assertTrue(next.days.get(0).today);
        assertFalse(next.days.get(0).done);
        assertEquals("0 / 3 \u00b7 Racha de 4 semanas", next.weekSide);
    }

    @Test
    public void asksToOpenTheAppWhenItKnowsNothing() throws Exception {
        for (JSONObject s : new JSONObject[] { null, new JSONObject(), snap() }) {
            PlanContent c = PlanContent.of(s, "2026-12-01", "Abre la app");
            assertEquals("Abre la app", c.rows.get(0).name);
            assertTrue(c.days.isEmpty());
            assertEquals("opengym://home", c.link);
        }
    }

    @Test
    public void shapesGrowWithTheWidget() {
        assertEquals(0, OpenGymPlanWidgetProvider.shapeFor(0, 1f));
        for (int i = 1; i < OpenGymPlanWidgetProvider.ROOM.length; i++) {
            assertTrue(OpenGymPlanWidgetProvider.minHeight(i, 1f) > OpenGymPlanWidgetProvider.minHeight(i - 1, 1f));
            assertEquals(i, OpenGymPlanWidgetProvider.shapeFor((int) OpenGymPlanWidgetProvider.minHeight(i, 1f), 1f));
        }
    }
}
