package br.respira.lembrete;

import android.content.SharedPreferences;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Cada data local guarda uma confirmação. A hora é a do toque. */
final class History {
  static final String PREFIX = "log.";
  static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ROOT);
  static final Locale PT = new Locale("pt", "BR");
  final TreeMap<LocalDate, String> entries = new TreeMap<>();
  final LocalDate since;
  final List<Inhaler.Entry> records = new ArrayList<>();

  static void migrate(SharedPreferences s, LocalDate today) {
    if (s.contains("since")) return;
    String date = s.getString("confirmed", ""), time = s.getString("at", "");
    SharedPreferences.Editor e = s.edit().putString("since", today.toString());
    if (!date.isEmpty() && !time.isEmpty()) {
      e.putString(PREFIX + date, time + "|Bombinha");
    }
    e.remove("confirmed").remove("at").apply();
  }

  History(SharedPreferences s) {
    since = LocalDate.parse(s.getString("since", LocalDate.now().toString()));
    for (Map.Entry<String, ?> e : s.getAll().entrySet()) {
      if (e.getKey().startsWith(PREFIX)) {
        LocalDate day = LocalDate.parse(e.getKey().substring(PREFIX.length()));
        entries.put(day, (String) e.getValue());
        records.add(new Inhaler.Entry(day, (String) e.getValue(), s.getInt("qty." + day, 0)));
      } else if (e.getKey().startsWith("use."))
        records.add(new Inhaler.Entry(e.getKey(), (String) e.getValue()));
    }
    records.sort((a, b) -> b.when.compareTo(a.when));
  }

  static String time(String row) {
    return row.substring(0, 5);
  }

  static String medicine(String row) {
    return row.substring(6);
  }

  static String at(SharedPreferences s, String date) {
    return time(s.getString(PREFIX + date, "--:--|"));
  }

  int streak(LocalDate today) {
    LocalDate d = entries.containsKey(today) ? today : today.minusDays(1);
    int days = 0;
    while (entries.containsKey(d)) {
      days++;
      d = d.minusDays(1);
    }
    return days;
  }

  final class Month {
    int count, elapsed, totalMinutes;

    Month(YearMonth month, LocalDate today) {
      for (int i = 1; i <= month.lengthOfMonth(); i++) {
        LocalDate date = month.atDay(i);
        if (date.isAfter(today)) break;
        String line = entries.get(date);
        if (line != null || !date.isBefore(since)) elapsed++;
        if (line != null) {
          count++;
          totalMinutes += LocalTime.parse(time(line)).toSecondOfDay() / 60;
        }
      }
    }

    String percent() {
      return elapsed == 0 ? "—" : Math.round(count * 100f / elapsed) + "%";
    }

    String average() {
      if (count == 0) return "—";
      return Plan.CLOCK.format(
          LocalTime.ofSecondOfDay(Math.round(totalMinutes / (float) count) * 60L));
    }
  }
}
