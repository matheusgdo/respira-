package br.respira.lembrete;

import android.content.*;
import android.content.res.Configuration;

final class Palette {
  static final String[] COLORS = {"Jade", "Oceano", "Íris", "Terracota"};
  static final String[] THEMES = {"Sistema", "Claro", "Escuro"};
  static final int[] DEEP = {0xff103f40, 0xff153c65, 0xff3b336e, 0xff66352b};
  static final int[] PALE = {0xffaff2d6, 0xffb5e0ff, 0xffded0ff, 0xffffd6bb};
  static final int[] ACCENT = {0xff00685b, 0xff13599c, 0xff6351ae, 0xff92432b};
  final boolean dark;
  final int ink, base, sheet, soft, sub, accent, deep, pale, accentText, warning;

  Palette(Context c) {
    SharedPreferences s = Engine.prefs(c);
    int theme = s.getInt("theme", 0), tone = s.getInt("accent", 0);
    boolean night =
        (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
            == Configuration.UI_MODE_NIGHT_YES;
    dark = theme == 2 || theme == 0 && night;
    deep = DEEP[tone];
    pale = PALE[tone];
    ink = dark ? 0xfff3f8fa : 0xff142f32;
    base = dark ? 0xff0d151b : 0xfff2f5f4;
    sheet = dark ? 0xff19242c : 0xffffffff;
    soft = dark ? 0xff25333c : 0xffedf2f2;
    sub = dark ? 0xffb5c6ce : 0xff4e6268;
    accent = dark ? pale : ACCENT[tone];
    accentText = dark ? deep : 0xffffffff;
    warning = dark ? 0xffffcc94 : 0xff934318;
  }
}
