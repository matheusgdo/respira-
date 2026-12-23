package br.respira.lembrete;

import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;

public class Widget extends AppWidgetProvider {
  @Override
  public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
    Engine.sync(c);
  }

  static void update(Context c, Plan p) {
    updateSize(c, p, false);
    updateSize(c, p, true);
  }

  static void updateSize(Context c, Plan p, boolean mini) {
    AppWidgetManager m = AppWidgetManager.getInstance(c);
    if (m == null) return;
    int[] ids = m.getAppWidgetIds(new ComponentName(c, mini ? Compact.class : Widget.class));
    if (ids.length == 0) return;
    SharedPreferences s = Engine.prefs(c);
    int tone = s.getInt("accent", 0);
    int[] shells = {
      R.drawable.shell, R.drawable.shell_blue, R.drawable.shell_purple, R.drawable.shell_rust
    };
    int[] pills = {
      R.drawable.pill, R.drawable.pill_blue, R.drawable.pill_purple, R.drawable.pill_rust
    };
    RemoteViews w = new RemoteViews(c.getPackageName(), mini ? R.layout.mini : R.layout.widget);
    w.setOnClickPendingIntent(R.id.shell, Engine.open(c));
    w.setInt(R.id.shell, "setBackgroundResource", shells[tone]);
    w.setInt(R.id.action, "setBackgroundResource", pills[tone]);
    w.setTextColor(R.id.action, Palette.DEEP[tone]);
    w.setTextColor(R.id.status, Palette.PALE[tone]);
    w.setTextViewText(R.id.name, s.getString("name", "Bombinha"));
    String status =
        !p.active
            ? "Avisos pausados"
            : p.done
                ? "✓  " + Plan.DATE.format(p.now) + "  ·  " + History.at(s, p.day)
                : !Engine.allowed(c)
                    ? "Sem notificações"
                    : p.snoozed
                        ? "Adiado · " + Plan.CLOCK.format(p.next)
                        : Plan.DATE.format(p.now) + "  ·  " + (p.due ? "Pendente" : p.startLabel());
    if (new Inhaler(s, Inhaler.DAILY).expired(p.now.toLocalDate())) status = "Validade vencida";
    w.setTextViewText(R.id.status, status);
    boolean can = p.active && !p.done;
    w.setTextViewText(R.id.action, can ? "Já usei hoje" : p.active ? "Abrir" : "Configurar");
    w.setOnClickPendingIntent(R.id.action, can ? Engine.check(c, p) : Engine.open(c));
    m.updateAppWidget(ids, w);
  }
}
