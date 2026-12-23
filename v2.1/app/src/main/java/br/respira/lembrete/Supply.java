package br.respira.lembrete;

import android.app.*;
import android.content.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

/** Os alertas de validade não dependem de uma confirmação nem do saldo. */
final class Supply {
  static final int ID = 43;
  static final String CHANNEL = "estoque";

  static boolean enabled(SharedPreferences s) {
    return s.getBoolean("monitor", s.getBoolean("active", false));
  }

  static int stage(long days) {
    if (days < 0) return -1;
    for (int n : new int[] {0, 1, 7, 14, 30}) if (days <= n) return n;
    return 99;
  }

  static long days(Inhaler m, LocalDate today) {
    return m.expiry.isEmpty()
        ? Long.MAX_VALUE
        : ChronoUnit.DAYS.between(today, LocalDate.parse(m.expiry));
  }

  static String dateLabel(Inhaler m, LocalDate today) {
    long left = days(m, today);
    if (m.expiry.isEmpty()) return "Validade não informada";
    String date = History.FULL.format(LocalDate.parse(m.expiry));
    if (left < 0) return "Venceu em " + date;
    if (left == 0) return "Vence hoje · " + date;
    if (left == 1) return "Vence amanhã · " + date;
    return "Validade até " + date + " · " + left + " dias";
  }

  static String line(Inhaler m, LocalDate today) {
    List<String> info = new ArrayList<>();
    if (days(m, today) <= 30) info.add(dateLabel(m, today));
    if (m.stock >= 0 && m.stock <= m.low)
      info.add(m.stock == 0 ? "Estoque zerado" : "Estoque baixo (" + m.stock + ")");
    return info.isEmpty() ? "" : m.name + " · " + String.join(" · ", info);
  }

  static String warning(SharedPreferences s, LocalDate today) {
    List<String> lines = new ArrayList<>();
    for (Inhaler m : Inhaler.all(s)) {
      String t = line(m, today);
      if (!t.isEmpty()) lines.add(t);
    }
    return String.join("\n", lines);
  }

  static void check(Context c, Plan p) {
    SharedPreferences s = Engine.prefs(c);
    NotificationManager nm = Engine.nm(c);
    if (!enabled(s)) {
      nm.cancel(ID);
      if (s.contains("warned")) s.edit().remove("warned").apply();
      return;
    }
    LocalDate now = p.now.toLocalDate();
    List<String> lines = new ArrayList<>(), keys = new ArrayList<>();
    for (Inhaler m : Inhaler.all(s)) {
      String t = line(m, now);
      if (t.isEmpty()) continue;
      int stockState = m.stock < 0 || m.stock > m.low ? 0 : m.stock == 0 ? 2 : 1;
      lines.add(t.replaceAll(" · [0-9]+ dias", ""));
      keys.add(m.id + "/" + m.name + "/" + m.expiry + "/" + stage(days(m, now)) + "/" + stockState);
    }
    if (lines.isEmpty()) {
      nm.cancel(ID);
      if (s.contains("warned")) s.edit().remove("warned").apply();
      return;
    }
    String key = String.join("|", keys);
    if (p.now.isBefore(p.first)
        || !nm.areNotificationsEnabled()
        || key.equals(s.getString("warned", ""))) return;
    nm.createNotificationChannel(
        new NotificationChannel(
            CHANNEL, "Estoque e validade", NotificationManager.IMPORTANCE_DEFAULT));
    if (nm.getNotificationChannel(CHANNEL).getImportance() == NotificationManager.IMPORTANCE_NONE)
      return;
    Intent i =
        new Intent(c, Main.class)
            .setAction("br.respira.lembrete.SUPPLY")
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    String notice =
        String.join("\n", lines).replaceAll("Estoque baixo \\([0-9]+\\)", "Estoque baixo");
    Notification n =
        new Notification.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.notice)
            .setContentTitle("Confira suas bombinhas")
            .setContentText(notice)
            .setStyle(new Notification.BigTextStyle().bigText(notice))
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(c, 44, i, Engine.FLAGS))
            .build();
    try {
      nm.notify(ID, n);
      s.edit().putString("warned", key).apply();
    } catch (SecurityException ignored) {
    }
  }
}
