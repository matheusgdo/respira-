package br.respira.lembrete;

import android.content.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import org.json.*;

/** Formato explícito. Nunca restaura alarmes passageiros, permissões ou chaves arbitrárias. */
final class Archive {
  static final int CSV = 71, PDF = 72, COPY = 73, RESTORE = 74;
  static final String[] KEYS = {
    "active",
    "start",
    "interval",
    "name",
    "stock",
    "low",
    "expiry",
    "message",
    "theme",
    "accent",
    "since"
  };
  static final Object[] DEFAULTS = {
    false, 480, 60, "Bombinha", -1, 10, "", "Já usou a bombinha hoje?", 0, 0, ""
  };
  static final int LIMIT = 4 * 1024 * 1024;
  final JSONObject values;
  final Map<String, Object> extras;
  final TreeMap<LocalDate, String> rows = new TreeMap<>();

  static byte[] encode(SharedPreferences s) throws Exception {
    JSONObject doc = new JSONObject(), settings = new JSONObject(), data = new JSONObject();
    doc.put("format", "respira-2.1");
    Map<String, ?> map = s.getAll();
    for (int i = 0; i < KEYS.length; i++)
      settings.put(KEYS[i], map.containsKey(KEYS[i]) ? map.get(KEYS[i]) : DEFAULTS[i]);
    for (Map.Entry<LocalDate, String> line : new History(s).entries.entrySet())
      data.put(line.getKey().toString(), line.getValue());
    doc.put("inhalers", Extras.snapshot(map));
    doc.put("settings", settings).put("days", data);
    byte[] out = doc.toString(2).getBytes(StandardCharsets.UTF_8);
    require(out.length <= LIMIT);
    return out;
  }

  static void require(boolean valid) throws IOException {
    if (!valid) throw new IOException("Arquivo incompatível ou inválido.");
  }

  static void checkText(String text, int length) throws IOException {
    require(text.length() <= length && !text.trim().isEmpty() && !text.matches("(?s).*\\p{Cc}.*"));
  }

  static LocalDate date(String d) throws Exception {
    LocalDate parsed = LocalDate.parse(d);
    require(parsed.toString().equals(d) && parsed.getYear() >= 1900 && parsed.getYear() <= 9999);
    return parsed;
  }

  int number(String k, int min, int max) throws Exception {
    int n = values.getInt(k);
    require(n >= min && n <= max);
    return n;
  }

  Archive(InputStream in) throws Exception {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    byte[] buffer = new byte[8192];
    int n;
    while ((n = in.read(buffer)) != -1) {
      require(bytes.size() + n <= LIMIT);
      bytes.write(buffer, 0, n);
    }
    String json = bytes.toString("UTF-8");
    // Limita a profundidade antes da leitura de um arquivo escolhido pelo usuário.
    int depth = 0;
    boolean quoted = false, escape = false;
    for (int j = 0; j < json.length(); j++) {
      char ch = json.charAt(j);
      if (escape) {
        escape = false;
        continue;
      }
      if (quoted && ch == 92) {
        escape = true;
        continue;
      }
      if (ch == '"') quoted = !quoted;
      if (!quoted) {
        if (ch == '{') depth++;
        if (ch == '}') depth--;
        require(depth >= 0 && depth <= 2 && ch != '[' && ch != ']' && ch != 39 && ch != '/');
      }
    }
    require(depth == 0 && !quoted);
    JSONObject doc = new JSONObject(json);
    boolean legacy = "respira-2".equals(doc.getString("format"));
    require(legacy || "respira-2.1".equals(doc.getString("format")));
    values = doc.getJSONObject("settings");
    for (int i = 0; i < KEYS.length; i++)
      require(DEFAULTS[i].getClass().isInstance(values.get(KEYS[i])));
    number("start", 0, 1439);
    number("interval", 15, 720);
    number("stock", -1, 9999);
    number("low", 0, 9999);
    number("theme", 0, 2);
    number("accent", 0, 3);
    checkText(values.getString("name"), 40);
    checkText(values.getString("message"), 96);
    if (!values.getString("expiry").isEmpty()) date(values.getString("expiry"));
    require(!date(values.getString("since")).isAfter(LocalDate.now()));
    JSONObject days = doc.getJSONObject("days");
    require(days.length() <= 36525);
    Iterator<String> it = days.keys();
    while (it.hasNext()) {
      String k = it.next(), line = days.getString(k);
      LocalDate when = date(k);
      require(!when.isAfter(LocalDate.now()) && line.length() >= 7 && line.charAt(5) == '|');
      require(Plan.CLOCK.format(LocalTime.parse(History.time(line))).equals(History.time(line)));
      checkText(History.medicine(line), 40);
      rows.put(when, line);
    }
    extras = legacy ? Collections.emptyMap() : Extras.validate(doc.getJSONObject("inhalers"), rows);
  }

  void merge(SharedPreferences s) throws Exception {
    History old = new History(s);
    SharedPreferences.Editor e = s.edit();
    for (String k : KEYS) {
      Object v = values.get(k);
      if (v instanceof Integer) e.putInt(k, (Integer) v);
      else if (v instanceof Boolean) e.putBoolean(k, (Boolean) v);
      else e.putString(k, (String) v);
    }
    if (old.since.isBefore(date(values.getString("since"))))
      e.putString("since", old.since.toString());
    for (Map.Entry<LocalDate, String> line : rows.entrySet()) {
      if (!old.entries.containsKey(line.getKey()))
        e.putString(History.PREFIX + line.getKey(), line.getValue());
    }
    Extras.restore(extras, s, e, old);
    e.remove("sent").remove("postponed").remove("warned").apply();
  }

  static String csv(History h) {
    StringBuilder b = new StringBuilder("\uFEFFData;Hora do registro;Medicamento;Uso;Jatos\r\n");
    for (Inhaler.Entry line : h.records) {
      String name = line.name;
      if (name.trim().matches("^[=+@-].*")) name = "'" + name;
      b.append(History.FULL.format(line.when))
          .append(';')
          .append(Plan.CLOCK.format(line.when))
          .append(";\"")
          .append(name.replace("\"", "\"\""))
          .append("\";")
          .append(line.type())
          .append(";")
          .append(line.quantity())
          .append("\r\n");
    }
    return b.toString();
  }

  static void pdf(History h, OutputStream out) throws IOException {
    new Report(out).write(h);
  }

  static void write(int code, SharedPreferences s, OutputStream out) throws Exception {
    if (code == COPY) out.write(encode(s));
    else if (code == CSV) out.write(csv(new History(s)).getBytes(StandardCharsets.UTF_8));
    else if (code == PDF) pdf(new History(s), out);
    else throw new IOException();
  }
}
