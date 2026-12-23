package br.respira.lembrete;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.drawable.Icon;
import android.os.Build;
import java.time.*;

final class Engine {
  static final String LATER = "br.respira.lembrete.LATER";
  static final String CONFIRM = "br.respira.lembrete.CONFIRM", CHANNEL = "diario";
  static final int NOTICE = 41,
      TEST = 42,
      FLAGS = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

  static SharedPreferences prefs(Context c) {
    return c.getSharedPreferences("local", Context.MODE_PRIVATE);
  }

  static Plan plan(Context c) {
    SharedPreferences s = prefs(c);
    ZonedDateTime now = ZonedDateTime.now();
    History.migrate(s, now.toLocalDate());
    Inhaler.init(s);
    String day = now.toLocalDate().toString();
    return new Plan(
        now,
        s.getBoolean("active", false),
        s.getInt("start", 480),
        s.getInt("interval", 60),
        s.contains(History.PREFIX + day) ? day : "",
        s.getString("sent", ""),
        s.getLong("postponed", 0L));
  }

  static String last(Context c) {
    History h = new History(prefs(c));
    java.util.Map.Entry<LocalDate, String> last = h.entries.floorEntry(LocalDate.now());
    return last == null
        ? "Nenhuma confirmação registrada."
        : "Última confirmação em "
            + History.FULL.format(last.getKey())
            + " às "
            + History.time(last.getValue())
            + ".";
  }

  static boolean confirm(Context c, String day) {
    Plan p = plan(c);
    boolean ok = p.accepts(day);
    SharedPreferences s = prefs(c);
    if (ok) Inhaler.confirm(s, p);
    sync(c);
    return ok;
  }

  static void undo(Context c, String stamp) {
    Plan p = plan(c);
    if (p.done && p.day.equals(stamp)) Inhaler.undoDay(prefs(c), stamp);
    sync(c);
  }

  static boolean snooze(Context c, String day) {
    Plan p = plan(c);
    boolean ok = p.day.equals(day) && p.canSnooze();
    if (ok)
      prefs(c)
          .edit()
          .putLong("postponed", p.now.plusMinutes(15).toInstant().toEpochMilli())
          .remove("sent")
          .apply();
    sync(c);
    return ok;
  }

  static PendingIntent later(Context c, Plan p) {
    Intent i =
        new Intent(c, Alarm.class)
            .setAction(LATER)
            .setData(android.net.Uri.parse("respira://adiar/" + p.day))
            .putExtra("day", p.day);
    return PendingIntent.getBroadcast(c, 4, i, FLAGS);
  }

  static PendingIntent open(Context c) {
    return PendingIntent.getActivity(
        c,
        2,
        new Intent(c, Main.class)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP),
        FLAGS);
  }

  static PendingIntent check(Context c, Plan p) {
    Intent i =
        new Intent(c, Alarm.class)
            .setAction(CONFIRM)
            .setData(android.net.Uri.parse("respira://dia/" + p.day))
            .putExtra("day", p.day);
    return PendingIntent.getBroadcast(c, 3, i, FLAGS);
  }

  static NotificationManager nm(Context c) {
    return c.getSystemService(NotificationManager.class);
  }

  static void channel(Context c) {
    NotificationChannel ch =
        new NotificationChannel(CHANNEL, "Lembretes diários", NotificationManager.IMPORTANCE_HIGH);
    ch.setDescription("Avisos até você confirmar o uso da bombinha.");
    ch.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
    nm(c).createNotificationChannel(ch);
  }

  static boolean allowed(Context c) {
    NotificationChannel ch = nm(c).getNotificationChannel(CHANNEL);
    return nm(c).areNotificationsEnabled()
        && (ch == null || ch.getImportance() != NotificationManager.IMPORTANCE_NONE);
  }

  static boolean precise(Context c) {
    return Build.VERSION.SDK_INT < 31
        || c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
  }

  static void schedule(Context c, Plan p) {
    AlarmManager a = c.getSystemService(AlarmManager.class);
    PendingIntent pi =
        PendingIntent.getBroadcast(
            c, 10, new Intent(c, Alarm.class).setAction("br.respira.lembrete.TICK"), FLAGS);
    PendingIntent backup =
        PendingIntent.getBroadcast(
            c, 11, new Intent(c, Alarm.class).setAction("br.respira.lembrete.FALLBACK"), FLAGS);
    boolean inventory = Supply.enabled(prefs(c));
    if (!p.active && !inventory) {
      a.cancel(pi);
      a.cancel(backup);
      return;
    }
    long at = p.next.toInstant().toEpochMilli();
    if (!p.active)
      at = (p.first.isAfter(p.now) ? p.first : p.first.plusDays(1)).toInstant().toEpochMilli();
    // Se a confirmação veio antes do primeiro alarme, confira o estoque no início do período.
    if (inventory
        && p.done
        && p.now.isBefore(p.first)
        && !Supply.warning(prefs(c), p.now.toLocalDate()).isEmpty()) {
      at = p.first.toInstant().toEpochMilli();
    }
    if (precise(c)) {
      try {
        a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        // A revogação do acesso especial pode cancelar os alarmes exatos.
        a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at + 300000L, backup);
        return;
      } catch (SecurityException ignored) {
      }
    }
    a.cancel(pi);
    a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, backup);
  }

  static boolean send(Context c, Plan p, boolean test) {
    if (!allowed(c)) return false;
    String msg =
        test
            ? "Se você recebeu este aviso, as notificações estão funcionando."
            : "Se já usou, toque em “Já usei hoje”. É o mesmo lembrete diário. " + last(c);
    Inhaler med = new Inhaler(prefs(c), Inhaler.DAILY);
    boolean expired = med.expired(p.now.toLocalDate());
    if (!test)
      msg =
          med.name
              + " · "
              + (expired ? "Validade vencida. Confira o cadastro e a embalagem. " : "")
              + msg;
    Notification.Builder b =
        new Notification.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.notice)
            .setColor(Color.rgb(0, 108, 97))
            .setContentTitle(
                test
                    ? "Respira  ·  Teste de notificação"
                    : expired
                        ? "Confira a validade da bombinha"
                        : prefs(c).getString("message", "Já usou a bombinha hoje?"))
            .setContentText(msg)
            .setContentIntent(open(c))
            .setStyle(new Notification.BigTextStyle().bigText(msg))
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setAutoCancel(test)
            .setOngoing(!test)
            .setOnlyAlertOnce(false)
            .setTimeoutAfter(
                test
                    ? 20000L
                    : Math.max(
                        1000L,
                        Duration.between(
                                p.now,
                                p.now.toLocalDate().plusDays(1).atStartOfDay(p.now.getZone()))
                            .toMillis()));
    if (!test)
      b.addAction(
          new Notification.Action.Builder(
                  Icon.createWithResource(c, R.drawable.notice), "Já usei hoje", check(c, p))
              .build());
    if (!test && p.canSnooze())
      b.addAction(
          new Notification.Action.Builder(
                  Icon.createWithResource(c, R.drawable.notice), "Adiar 15 min", later(c, p))
              .build());
    try {
      nm(c).notify(test ? TEST : NOTICE, b.build());
      return true;
    } catch (SecurityException e) {
      return false;
    }
  }

  static Plan sync(Context c) {
    channel(c);
    Plan p = plan(c);
    schedule(c, p);
    if (!p.due || p.snoozed) nm(c).cancel(NOTICE);
    else if (p.alert && send(c, p, false)) prefs(c).edit().putString("sent", p.slot).apply();
    Supply.check(c, p);
    Widget.update(c, p);
    return p;
  }
}
