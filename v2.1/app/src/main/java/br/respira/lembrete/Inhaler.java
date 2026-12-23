package br.respira.lembrete;

import android.content.SharedPreferences;
import java.time.*;
import java.util.*;

/** A rotina usa as chaves da versão 2.0. Cada cadastro eventual tem seu próprio identificador. */
final class Inhaler {
  static final String DAILY = "daily", FIRST = "aerolin";
  final String id, prefix, name, expiry;
  final int stock, low;
  final boolean daily;
  final SharedPreferences s;

  Inhaler(SharedPreferences s, String id) {
    this.s = s;
    this.id = id;
    daily = DAILY.equals(id);
    prefix = daily ? "" : "med." + id + ".";
    name = s.getString(key("name"), daily ? "Diária" : "");
    stock = s.getInt(key("stock"), -1);
    low = s.getInt(key("low"), 10);
    expiry = s.getString(key("expiry"), "");
  }

  static void init(SharedPreferences s) {
    if (s.contains("jets")) return;
    SharedPreferences.Editor e = s.edit().putInt("jets", 1);
    if (!s.contains("name") || "Bombinha".equals(s.getString("name", "")))
      e.putString("name", "Diária");
    if (!s.getString("name", "").equalsIgnoreCase("Eventual"))
      e.putString("med." + FIRST + ".name", "Eventual");
    e.remove("warned").apply();
  }

  static List<Inhaler> all(SharedPreferences s) {
    List<Inhaler> items = new ArrayList<>();
    for (String k : s.getAll().keySet()) {
      if (k.startsWith("med.") && k.endsWith(".name"))
        items.add(new Inhaler(s, k.substring(4, k.length() - 5)));
    }
    items.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
    items.add(0, new Inhaler(s, DAILY));
    return items;
  }

  static String add(SharedPreferences s, String name) {
    String id = UUID.randomUUID().toString();
    s.edit().putString("med." + id + ".name", name).apply();
    return id;
  }

  String key(String k) {
    return prefix + k;
  }

  static String jets(int n) {
    return n + (n == 1 ? " jato" : " jatos");
  }

  boolean expired(LocalDate day) {
    return !expiry.isEmpty() && LocalDate.parse(expiry).isBefore(day);
  }

  String balance() {
    return stock < 0 ? "Saldo não informado" : jets(stock) + " em estoque";
  }

  void setStock(int n) {
    SharedPreferences.Editor e =
        s.edit().putInt(key("stock"), n).remove(key("debit")).remove(key("delta"));
    if (!daily) for (String k : s.getAll().keySet()) if (k.startsWith(key("credit."))) e.remove(k);
    e.apply();
  }

  void remove() {
    if (daily) return;
    SharedPreferences.Editor e = s.edit();
    for (String k : s.getAll().keySet()) if (k.startsWith(prefix)) e.remove(k);
    e.apply();
  }

  // Guarda o desconto efetivo, inclusive quando o saldo é menor que a quantidade registrada.
  void debit(SharedPreferences.Editor e, String entry, int amount) {
    int available = s.getInt(key("stock"), -1);
    if (available < 0) return;
    int used = Math.min(amount, available);
    e.putInt(key("stock"), available - used);
    if (daily) e.putString(key("debit"), entry).putInt(key("delta"), used);
    else e.putInt(key("credit." + entry), used);
  }

  void reverse(SharedPreferences.Editor e, String entry) {
    if (!daily) {
      int amount = s.getInt(key("credit." + entry), -1), balance = s.getInt(key("stock"), -1);
      if (amount >= 0 && balance >= 0) e.putInt(key("stock"), Math.min(9999, balance + amount));
      e.remove(key("credit." + entry));
      return;
    }
    if (!entry.equals(s.getString(key("debit"), ""))) return;
    int current = s.getInt(key("stock"), -1);
    if (current >= 0) e.putInt(key("stock"), Math.min(9999, current + s.getInt(key("delta"), 0)));
    e.remove(key("debit")).remove(key("delta"));
  }

  static void confirm(SharedPreferences s, Plan p) {
    Inhaler daily = new Inhaler(s, DAILY);
    int count = s.getInt("jets", 1);
    SharedPreferences.Editor e =
        s.edit()
            .putString(History.PREFIX + p.day, Plan.CLOCK.format(p.now) + "|" + daily.name)
            .putInt("qty." + p.day, count)
            .remove("postponed");
    daily.debit(e, History.PREFIX + p.day, count);
    e.apply();
  }

  static void undoDay(SharedPreferences s, String date) {
    SharedPreferences.Editor e =
        s.edit().remove(History.PREFIX + date).remove("qty." + date).remove("sent");
    new Inhaler(s, DAILY).reverse(e, History.PREFIX + date);
    e.apply();
  }

  String record(int n) {
    if (daily || !s.contains(key("name")) || n < 1 || n > 9999)
      throw new IllegalArgumentException();
    String event = "use." + UUID.randomUUID().toString();
    String row = LocalDateTime.now().toString() + "|" + id + "|" + n + "|" + name;
    SharedPreferences.Editor e = s.edit().putString(event, row);
    debit(e, event, n);
    e.apply();
    return event;
  }

  boolean undoEvent(String k) {
    if (daily || !k.startsWith("use.") || !s.contains(k)) return false;
    Entry r = new Entry(k, s.getString(k, ""));
    if (!id.equals(r.id)) return false;
    SharedPreferences.Editor e = s.edit().remove(k);
    reverse(e, k);
    e.apply();
    return true;
  }

  static final class Entry {
    final String key, id, name;
    final LocalDateTime when;
    final int count;

    Entry(String k, String row) {
      String[] parts = row.split("[|]", 4);
      key = k;
      when = LocalDateTime.parse(parts[0]);
      id = parts[1];
      count = Integer.parseInt(parts[2]);
      name = parts[3];
    }

    Entry(LocalDate date, String line, int qty) {
      key = History.PREFIX + date;
      id = DAILY;
      count = qty;
      name = History.medicine(line);
      when = date.atTime(LocalTime.parse(History.time(line)));
    }

    String type() {
      return DAILY.equals(id) ? "Diário" : "Eventual";
    }

    String quantity() {
      return count == 0 ? "" : Integer.toString(count);
    }
  }
}
