package br.respira.lembrete;

import android.content.*;
import android.widget.Toast;

public final class Alarm extends BroadcastReceiver {
  @Override
  public void onReceive(Context c, Intent i) {
    if (Engine.CONFIRM.equals(i.getAction())) {
      if (Engine.confirm(c, i.getStringExtra("day")))
        Toast.makeText(c, "Confirmado. Avisos encerrados por hoje.", Toast.LENGTH_SHORT).show();
      return;
    }
    if (Engine.LATER.equals(i.getAction())) {
      boolean ok = Engine.snooze(c, i.getStringExtra("day"));
      Toast.makeText(
              c,
              ok ? "Aviso adiado por 15 minutos." : "Confira o lembrete de hoje no Respira.",
              Toast.LENGTH_SHORT)
          .show();
      return;
    }
    if (Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())) {
      Engine.prefs(c).edit().remove("sent").apply();
    }
    Engine.sync(c);
  }
}
