package br.respira.lembrete;

import java.time.*;
import java.util.*;

public class PlanTest {
  static final ZonedDateTime zero =
      ZonedDateTime.of(2026, 12, 21, 0, 0, 0, 0, ZoneId.of("America/Sao_Paulo"));
  static int cases;

  static void check(boolean v) {
    cases++;
    if (!v) throw new AssertionError("Falha " + cases);
  }

  static Plan at(int m, String done, String sent) {
    return new Plan(zero.plusMinutes(m), true, 480, 60, done, sent);
  }

  public static void main(String[] args) {
    String day = zero.toLocalDate().toString();
    check(!at(479, "", "").alert);
    check(at(480, "", "").alert);
    check(!at(530, "", at(480, "", "").slot).alert);
    check(at(540, "", at(480, "", "").slot).alert);
    check(!at(541, day, "").alert);
    check(at(1439, day, "").next.equals(zero.plusDays(1)));
    check(!at(1440, day, "").done);
    check(!at(1440, day, "").alert);
    check(at(1440, day, "").next.equals(zero.plusDays(1).plusHours(8)));
    check(!at(1440, day, "").accepts(day));
    check(at(1920, day, "").alert);
    check(!at(1439, day, "").accepts(day));
    check(at(0, "", "").accepts(day));
    check(!new Plan(zero.plusHours(10), false, 480, 60, "", "").alert);
    check(!new Plan(zero.plusHours(10), false, 480, 60, "", "").accepts(day));
    for (int start : new int[] {0, 1, 433, 480, 720, 1380, 1439})
      for (int interval : new int[] {15, 30, 60, 120}) {
        String sent = "";
        int alerts = 0;
        for (int m = 0; m < 1440; m++) {
          Plan p = new Plan(zero.plusMinutes(m), true, start, interval, "", sent);
          check(p.alert == (m >= start && (m - start) % interval == 0));
          if (p.alert) {
            sent = p.slot;
            alerts++;
          }
          check(p.next.isAfter(p.now) && !p.next.isAfter(zero.plusDays(1)));
          check(!new Plan(p.now, true, start, interval, day, sent).alert);
        }
        check(alerts == 1 + (1439 - start) / interval);
      }
    long until = zero.plusMinutes(545).toInstant().toEpochMilli();
    Plan waiting = new Plan(zero.plusMinutes(544), true, 480, 60, "", "", until);
    check(waiting.snoozed && !waiting.alert && waiting.next.equals(zero.plusMinutes(545)));
    Plan released = new Plan(zero.plusMinutes(545), true, 480, 60, "", "", until);
    check(released.alert && released.next.equals(zero.plusMinutes(605)));
    check(!at(1425, "", "").canSnooze());
    check(at(1424, "", "").canSnooze());
    check(!new Plan(zero.plusDays(1).plusHours(8), true, 480, 60, "", "", until).snoozed);
    System.out.println("OK — " + cases + " verificações");
  }
}
