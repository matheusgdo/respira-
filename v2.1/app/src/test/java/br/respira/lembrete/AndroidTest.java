package br.respira.lembrete;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {34, 35})
public class AndroidTest {
  @Test
  public void screenAndAction() throws Exception {
    Application context = RuntimeEnvironment.getApplication();
    shadowOf(context).grantPermissions("android.permission.POST_NOTIFICATIONS");
    Main m = Robolectric.buildActivity(Main.class).setup().get();
    assertFalse(Engine.plan(m).active);
    Engine.prefs(m).edit().putInt("start", 0).commit();
    m.enable();
    assertTrue(Engine.plan(m).due);
    assertTrue(Engine.allowed(m));
    Notification n = shadowOf(Engine.nm(m)).getNotification(Engine.NOTICE);
    assertNotNull(n);
    assertEquals("Já usei hoje", n.actions[0].title.toString());
    n.actions[0].actionIntent.send();
    shadowOf(android.os.Looper.getMainLooper()).idle();
    assertTrue(Engine.plan(m).done);
    assertNull(shadowOf(Engine.nm(m)).getNotification(Engine.NOTICE));
    Engine.sync(m);
    assertNull(shadowOf(Engine.nm(m)).getNotification(Engine.NOTICE));
    Engine.undo(m, Engine.plan(m).day);
    assertNotNull(shadowOf(Engine.nm(m)).getNotification(Engine.NOTICE));
  }

  @Test
  public void widget() throws Exception {
    Application c = RuntimeEnvironment.getApplication();
    shadowOf(c).grantPermissions("android.permission.POST_NOTIFICATIONS");
    Engine.prefs(c).edit().putInt("start", 0).putBoolean("active", true).commit();
    org.robolectric.shadows.ShadowAppWidgetManager w = shadowOf(AppWidgetManager.getInstance(c));
    int id = w.createWidget(Widget.class, R.layout.widget);
    Engine.sync(c);
    View widget = w.getViewFor(id);
    TextView b = widget.findViewById(R.id.action);
    assertEquals("Já usei hoje", b.getText().toString());
    b.performClick();
    shadowOf(android.os.Looper.getMainLooper()).idle();
    assertTrue(Engine.plan(c).done);
    assertEquals(
        "Abrir", ((TextView) w.getViewFor(id).findViewById(R.id.action)).getText().toString());
    assertNull(shadowOf(Engine.nm(c)).getNotification(Engine.NOTICE));
  }

  @Test
  public void upgradeAndUndo() {
    Context c = RuntimeEnvironment.getApplication();
    SharedPreferences s = Engine.prefs(c);
    String day = LocalDate.now().toString();
    s.edit()
        .putString("confirmed", day)
        .putString("at", "08:04")
        .putBoolean("active", true)
        .putInt("interval", 45)
        .putInt("start", 451)
        .commit();
    Plan p = Engine.sync(c);
    assertTrue(p.done);
    assertEquals(451, p.start);
    assertEquals(45, p.interval);
    assertFalse(Engine.confirm(c, day));
    assertEquals("08:04", History.at(s, day));
    assertEquals(1, new History(s).entries.size());
    Engine.undo(c, day);
    assertFalse(Engine.sync(c).done);
    assertTrue(new History(s).entries.isEmpty());
    assertTrue(Engine.confirm(c, day));
    assertTrue(Engine.sync(c).done);
  }

  @Test
  public void statsAndBackup() throws Exception {
    Context c = RuntimeEnvironment.getApplication();
    SharedPreferences s = Engine.prefs(c);
    LocalDate d = LocalDate.of(2024, 2, 29);
    s.edit()
        .putString("since", "2024-02-26")
        .putString("log.2024-02-27", "08:00|Azul")
        .putString("log.2024-02-28", "09:00|Teste")
        .putString("log.2024-02-29", "10:00|Ação")
        .putString("message", "Olá, já confirmou?")
        .putInt("stock", 32)
        .commit();
    History h = new History(s);
    History.Month month = h.new Month(YearMonth.from(d), d);
    assertEquals("09:00", month.average());
    assertEquals("75%", month.percent());
    assertEquals(3, h.streak(d));
    assertEquals(3, h.streak(d.plusDays(1)));
    assertEquals(0, h.streak(d.plusDays(2)));
    byte[] b = Archive.encode(s);
    Archive a = new Archive(new ByteArrayInputStream(b));
    s.edit().clear().putString("log.2024-02-29", "09:31|Meu registro").commit();
    a.merge(s);
    assertEquals(3, new History(s).entries.size());
    assertEquals("09:31", History.at(s, d.toString()));
    assertEquals(32, s.getInt("stock", 0));
    assertEquals("Olá, já confirmou?", s.getString("message", ""));
    assertTrue(Archive.csv(new History(s)).contains("29/02/2024;09:31;"));
    String bad = new String(b, StandardCharsets.UTF_8).replace("08:00", "35:90");
    try {
      new Archive(new ByteArrayInputStream(bad.getBytes(StandardCharsets.UTF_8)));
      fail("aceitou hora inválida");
    } catch (Exception expected) {
    }
    assertEquals(3, new History(s).entries.size());
    ByteArrayOutputStream pdf = new ByteArrayOutputStream();
    Archive.pdf(h, pdf);
    assertTrue(pdf.toString("US-ASCII").startsWith("%PDF-"));
  }

  @Test
  public void stockExpiryAndMini() throws Exception {
    Application c = RuntimeEnvironment.getApplication();
    shadowOf(c).grantPermissions("android.permission.POST_NOTIFICATIONS");
    SharedPreferences s = Engine.prefs(c);
    s.edit()
        .putBoolean("active", true)
        .putInt("start", 0)
        .putInt("stock", 3)
        .putInt("low", 5)
        .putString("expiry", LocalDate.now().plusDays(14).toString())
        .putInt("accent", 2)
        .apply();
    Engine.sync(c);
    assertTrue(Supply.warning(s, LocalDate.now()).contains("Estoque baixo"));
    assertTrue(Supply.warning(s, LocalDate.now()).contains("Validade até"));
    assertNotNull(shadowOf(Engine.nm(c)).getNotification(Supply.ID));
    org.robolectric.shadows.ShadowAppWidgetManager w = shadowOf(AppWidgetManager.getInstance(c));
    int id = w.createWidget(Compact.class, R.layout.mini);
    w.getViewFor(id).findViewById(R.id.action).performClick();
    shadowOf(android.os.Looper.getMainLooper()).idle();
    assertTrue(Engine.plan(c).done);
    assertEquals(2, s.getInt("stock", 0));
    s.edit().putInt("stock", 70).remove("expiry").apply();
    Engine.sync(c);
    assertNull(shadowOf(Engine.nm(c)).getNotification(Supply.ID));
  }

  @Test
  public void postponeAndConfirm() throws Exception {
    Application c = RuntimeEnvironment.getApplication();
    shadowOf(c).grantPermissions("android.permission.POST_NOTIFICATIONS");
    Engine.prefs(c)
        .edit()
        .putBoolean("active", true)
        .putInt("start", 0)
        .putString("message", "Teste diário")
        .commit();
    Plan p = Engine.sync(c);
    Notification n = shadowOf(Engine.nm(c)).getNotification(Engine.NOTICE);
    assertEquals("Teste diário", n.extras.getString(Notification.EXTRA_TITLE));
    if (!p.canSnooze()) {
      assertEquals(1, n.actions.length);
      return;
    }
    n.actions[1].actionIntent.send();
    shadowOf(android.os.Looper.getMainLooper()).idle();
    assertTrue(Engine.plan(c).snoozed);
    assertNull(shadowOf(Engine.nm(c)).getNotification(Engine.NOTICE));
    assertTrue(Engine.confirm(c, p.day));
    assertFalse(Engine.plan(c).snoozed);
    assertFalse(Engine.snooze(c, p.day));
  }

  @Test
  public void updateStockAndDoubleTap() {
    Context c = RuntimeEnvironment.getApplication();
    SharedPreferences s = Engine.prefs(c);
    String today = LocalDate.now().toString();
    String expiry = LocalDate.now().plusDays(30).toString();
    s.edit()
        .putString("name", "Diária")
        .putInt("stock", 120)
        .putString("expiry", expiry)
        .putBoolean("active", true)
        .putString("log." + today, "06:00|Diária")
        .apply();
    Engine.sync(c);
    assertEquals(120, s.getInt("stock", 0));
    assertEquals(expiry, s.getString("expiry", ""));
    assertEquals(2, Inhaler.all(s).size());
    Engine.undo(c, today);
    assertEquals(120, s.getInt("stock", 0));
    assertTrue(Engine.confirm(c, today));
    assertFalse(Engine.confirm(c, today));
    assertEquals(119, s.getInt("stock", 0));
    s.edit().putInt("jets", 3).apply();
    Engine.undo(c, today);
    assertEquals(120, s.getInt("stock", 0));
    Engine.confirm(c, today);
    assertEquals(117, s.getInt("stock", 0));
    new Inhaler(s, Inhaler.DAILY).setStock(89);
    Engine.undo(c, today);
    assertEquals(89, s.getInt("stock", 0));
    new Inhaler(s, Inhaler.DAILY).setStock(1);
    Engine.confirm(c, today);
    assertEquals(0, s.getInt("stock", -1));
    Engine.undo(c, today);
    assertEquals(1, s.getInt("stock", -1));
  }

  @Test
  public void independentEvents() throws Exception {
    Application c = RuntimeEnvironment.getApplication();
    shadowOf(c).grantPermissions("android.permission.POST_NOTIFICATIONS");
    SharedPreferences s = Engine.prefs(c);
    s.edit().putBoolean("active", true).putInt("start", 0).putInt("stock", 80).apply();
    Plan p = Engine.sync(c);
    Inhaler extra = new Inhaler(s, Inhaler.FIRST);
    extra.setStock(100);
    String a = extra.record(2), b = extra.record(1);
    assertFalse(Engine.sync(c).done);
    assertNotNull(shadowOf(Engine.nm(c)).getNotification(Engine.NOTICE));
    assertEquals(97, s.getInt(extra.key("stock"), 0));
    assertEquals(80, s.getInt("stock", 0));
    assertEquals(0, new History(s).entries.size());
    assertTrue(Engine.confirm(c, p.day));
    assertEquals(79, s.getInt("stock", 0));
    assertEquals(3, new History(s).records.size());
    assertTrue(extra.undoEvent(b));
    assertFalse(extra.undoEvent(b));
    assertTrue(extra.undoEvent(a));
    assertEquals(100, s.getInt(extra.key("stock"), 0));
    assertTrue(Engine.sync(c).done);
    String id = Inhaler.add(s, "Reserva");
    Inhaler third = new Inhaler(s, id);
    third.record(2);
    third.remove();
    assertEquals(2, Inhaler.all(s).size());
    assertEquals(2, new History(s).records.size());
  }

  @Test
  public void multipleAndLegacyBackups() throws Exception {
    Context c = RuntimeEnvironment.getApplication();
    SharedPreferences s = Engine.prefs(c);
    s.edit().putBoolean("active", true).putInt("stock", 80).apply();
    Plan p = Engine.sync(c);
    Inhaler extra = new Inhaler(s, Inhaler.FIRST);
    extra.setStock(100);
    s.edit().putString(extra.key("expiry"), "2030-12-31").apply();
    extra.record(3);
    Engine.confirm(c, p.day);
    byte[] b = Archive.encode(s);
    Archive copy = new Archive(new ByteArrayInputStream(b));
    s.edit().clear().apply();
    copy.merge(s);
    copy.merge(s);
    assertEquals(2, new History(s).records.size());
    assertEquals(79, s.getInt("stock", 0));
    assertEquals(97, s.getInt(extra.key("stock"), 0));
    assertEquals("2030-12-31", new Inhaler(s, Inhaler.FIRST).expiry);
    String csv = Archive.csv(new History(s));
    assertTrue(csv.contains("Eventual;3"));
    assertTrue(csv.contains("Diário;1"));
    org.json.JSONObject old = new org.json.JSONObject(new String(b, StandardCharsets.UTF_8));
    old.put("format", "respira-2");
    old.remove("inhalers");
    Archive legacy =
        new Archive(new ByteArrayInputStream(old.toString().getBytes(StandardCharsets.UTF_8)));
    legacy.merge(s);
    assertEquals(2, Inhaler.all(s).size());
    assertEquals(97, s.getInt(extra.key("stock"), 0));
  }

  @Test
  public void expiryWithoutDailyConfirmation() {
    Application c = RuntimeEnvironment.getApplication();
    shadowOf(c).grantPermissions("android.permission.POST_NOTIFICATIONS");
    SharedPreferences s = Engine.prefs(c);
    LocalDate day = LocalDate.now();
    s.edit().putBoolean("active", false).putBoolean("monitor", true).putInt("start", 0).apply();
    Engine.sync(c);
    assertEquals(99, Supply.stage(31));
    assertEquals(30, Supply.stage(29));
    for (int n : new int[] {30, 14, 7, 1, 0, -1}) {
      assertEquals(n, Supply.stage(n));
      s.edit().putString("med.aerolin.expiry", day.plusDays(n).toString()).apply();
      Engine.sync(c);
      assertTrue(Supply.warning(s, day).contains("Eventual"));
      assertNotNull(shadowOf(Engine.nm(c)).getNotification(Supply.ID));
      assertNull(shadowOf(Engine.nm(c)).getNotification(Engine.NOTICE));
    }
    s.edit().putString("med.aerolin.expiry", day.plusDays(180).toString()).apply();
    Engine.sync(c);
    assertNull(shadowOf(Engine.nm(c)).getNotification(Supply.ID));
  }
}
