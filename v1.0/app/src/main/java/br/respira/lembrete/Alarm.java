package br.respira.lembrete;
import android.content.*;
import android.widget.Toast;
import java.time.ZonedDateTime;

public final class Alarm extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (Engine.CONFIRM.equals(i.getAction())) {
            if (Engine.confirm(c, i.getStringExtra("day")))
                Toast.makeText(c,"Confirmado. Avisos encerrados por hoje.",Toast.LENGTH_SHORT).show();
            return;
        }
        Engine.sync(c);
    }
}
