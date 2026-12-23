package br.respira.lembrete;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class Plan {
  static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);
  static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM", Locale.ROOT);
  final boolean active, done, due, alert, snoozed;
  final ZonedDateTime now, next, first;
  final String day, slot;
  final int start, interval;

  Plan(ZonedDateTime now, boolean active, int start, int interval, String confirmed, String sent) {
    this(now, active, start, interval, confirmed, sent, 0L);
  }

  Plan(
      ZonedDateTime now,
      boolean active,
      int start,
      int interval,
      String confirmed,
      String sent,
      long postponed) {
    this.now = now;
    this.active = active;
    this.start = start;
    this.interval = interval;
    LocalDate date = now.toLocalDate();
    day = date.toString();
    done = day.equals(confirmed);
    first = date.atTime(LocalTime.ofSecondOfDay(start * 60L)).atZone(now.getZone());
    ZonedDateTime midnight = date.plusDays(1).atStartOfDay(now.getZone());
    due = active && !done && !now.isBefore(first);
    ZonedDateTime target = done ? midnight : first;
    ZonedDateTime anchor = Instant.ofEpochMilli(postponed).atZone(now.getZone());
    boolean shifted = due && anchor.toLocalDate().equals(date) && anchor.isAfter(first);
    snoozed = shifted && now.isBefore(anchor);
    if (snoozed) {
      target = anchor;
      slot = "";
    } else if (due) {
      ZonedDateTime base = shifted ? anchor : first;
      long n = Duration.between(base, now).toMinutes() / interval;
      ZonedDateTime tick = base.plusMinutes(n * interval);
      slot = day + "." + CLOCK.format(tick);
      target = tick.plusMinutes(interval);
    } else slot = "";
    next = target.isAfter(midnight) ? midnight : target;
    alert = due && !snoozed && !slot.equals(sent);
  }

  boolean canSnooze() {
    return due && !snoozed && now.plusMinutes(15).toLocalDate().equals(now.toLocalDate());
  }

  boolean accepts(String stamp) {
    return active && !done && day.equals(stamp);
  }

  String startLabel() {
    return CLOCK.format(LocalTime.ofSecondOfDay(start * 60L));
  }

  String intervalLabel() {
    return interval == 60 ? "1 hora" : interval == 120 ? "2 horas" : interval + " min";
  }
}
