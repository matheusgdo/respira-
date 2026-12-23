package br.respira.lembrete;

import android.content.SharedPreferences;
import java.time.*;
import java.util.*;
import org.json.*;

/** Extensão do backup 2.0 com lista explícita de tipos permitidos. */
final class Extras {
  static boolean included(String k) {
    return k.startsWith("qty.")
        || k.startsWith("use.")
        || k.equals("jets")
        || k.equals("monitor")
        || k.startsWith("med.")
            && !k.contains(".credit.")
            && !(k.endsWith(".delta") || k.endsWith(".debit"));
  }

  static JSONObject snapshot(Map<String, ?> raw) throws Exception {
    JSONObject obj = new JSONObject();
    for (Map.Entry<String, ?> field : raw.entrySet())
      if (included(field.getKey())) obj.put(field.getKey(), field.getValue());
    if (!obj.has("jets")) {
      obj.put("jets", 1);
      obj.put("med.aerolin.name", "Eventual");
    }
    return obj;
  }

  static boolean validId(String id) {
    return id.equals("aerolin")
        || id.matches("[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}");
  }

  static void checkNumber(Object v, int min) throws Exception {
    Archive.require(v instanceof Integer && (int) v >= min && (int) v <= 9999);
  }

  static Map<String, Object> validate(JSONObject obj, Map<LocalDate, String> rows)
      throws Exception {
    Map<String, Object> result = new HashMap<>();
    Iterator<String> it = obj.keys();
    Archive.require(obj.has("jets"));
    while (it.hasNext()) {
      String k = it.next();
      Object v = obj.get(k);
      if (k.equals("jets")) checkNumber(v, 1);
      else if (k.equals("monitor")) Archive.require(v instanceof Boolean);
      else if (k.startsWith("qty.")) {
        Archive.require(rows.containsKey(Archive.date(k.substring(4))));
        checkNumber(v, 1);
      } else if (k.startsWith("med.")) {
        String[] p = k.split("[.]", -1);
        Archive.require(p.length == 3 && validId(p[1]) && obj.has("med." + p[1] + ".name"));
        switch (p[2]) {
          case "name":
            Archive.checkText((String) v, 40);
            break;
          case "stock":
            checkNumber(v, -1);
            break;
          case "low":
            checkNumber(v, 0);
            break;
          case "expiry":
            Archive.date((String) v);
            break;
          default:
            Archive.require(false);
        }
      } else if (k.startsWith("use.")) {
        Archive.require(validId(k.substring(4)) && k.length() == 40);
        Inhaler.Entry event = new Inhaler.Entry(k, (String) v);
        Archive.require(validId(event.id) && !event.when.toLocalDate().isAfter(LocalDate.now()));
        Archive.date(event.when.toLocalDate().toString());
        Archive.checkText(event.name, 40);
        checkNumber(event.count, 1);
      } else Archive.require(false);
      result.put(k, v);
    }
    return result;
  }

  static void restore(
      Map<String, Object> values,
      SharedPreferences s,
      SharedPreferences.Editor editor,
      History old) {
    editor.remove("debit").remove("delta");
    if (values.isEmpty()) {
      if (!s.contains("jets")) editor.putInt("jets", 1).putString("med.aerolin.name", "Eventual");
      return;
    }
    for (String k : s.getAll().keySet())
      if (k.startsWith("med.") || k.equals("monitor")) editor.remove(k);
    for (Map.Entry<String, Object> field : values.entrySet()) {
      String k = field.getKey();
      Object v = field.getValue();
      if (k.startsWith("qty.") && old.entries.containsKey(LocalDate.parse(k.substring(4))))
        continue;
      if (k.startsWith("use.") && s.contains(k)) continue;
      if (v instanceof Integer) editor.putInt(k, (Integer) v);
      else if (v instanceof Boolean) editor.putBoolean(k, (Boolean) v);
      else editor.putString(k, (String) v);
    }
  }
}
