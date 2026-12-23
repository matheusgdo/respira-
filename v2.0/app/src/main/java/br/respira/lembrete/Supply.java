package br.respira.lembrete;

import android.app.*;
import android.content.*;
import java.time.*;
import java.time.temporal.ChronoUnit;

/** O estoque só muda quando o usuário altera o contador. */
final class Supply {
  static final int ID = 43;
  static final String CHANNEL = "estoque";

  static String warning(SharedPreferences s, LocalDate today) {
    int stock = s.getInt("stock", -1);
    String text =
        stock >= 0 && stock <= s.getInt("low", 10) ? "Estoque baixo (" + stock + "). " : "";
    String exp = s.getString("expiry", "");
    if (!exp.isEmpty()) {
      LocalDate date = LocalDate.parse(exp);
      long days = ChronoUnit.DAYS.between(today, date);
      if (days < 0) text += "Validade encerrada em " + History.FULL.format(date) + ".";
      else if (days == 0) text += "A validade termina hoje.";
      else if (days <= 30) text += "Validade até " + History.FULL.format(date) + ".";
    }
    return text.trim();
  }

  static void check(Context c, Plan p) {
    SharedPreferences s = Engine.prefs(c);
    NotificationManager nm = Engine.nm(c);
    String text = warning(s, p.now.toLocalDate());
    if (!p.active || text.isEmpty()) {
      nm.cancel(ID);
      if (s.contains("warned")) s.edit().remove("warned").apply();
      return;
    }
    int stock = s.getInt("stock", -1);
    String key =
        (stock >= 0 && stock <= s.getInt("low", 10) ? "low" : "ok")
            + s.getString("expiry", "")
            + text.replaceAll("\\([0-9]+\\)", "").trim();
    // A virada de data atualiza o widget em silêncio.
    if (p.now.isBefore(p.first)) return;
    if (!nm.areNotificationsEnabled() || key.equals(s.getString("warned", ""))) return;
    NotificationChannel channel =
        new NotificationChannel(
            CHANNEL, "Estoque e validade", NotificationManager.IMPORTANCE_DEFAULT);
    nm.createNotificationChannel(channel);
    if (nm.getNotificationChannel(CHANNEL).getImportance() == NotificationManager.IMPORTANCE_NONE)
      return;
    Intent i =
        new Intent(c, Main.class)
            .setAction("br.respira.lembrete.SUPPLY")
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    String notice = text.replaceFirst("Estoque baixo \\([0-9]+\\)", "Estoque baixo");
    Notification n =
        new Notification.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.notice)
            .setContentTitle("Confira sua bombinha")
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
