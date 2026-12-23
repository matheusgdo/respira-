package br.respira.lembrete;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;

public final class Widget extends AppWidgetProvider {
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){Engine.sync(c);}
    static void update(Context c,Plan p) {
        AppWidgetManager m=AppWidgetManager.getInstance(c);
        if(m==null)return;
        ComponentName provider=new ComponentName(c,Widget.class);
        RemoteViews w=new RemoteViews(c.getPackageName(),R.layout.widget);
        w.setOnClickPendingIntent(R.id.shell,Engine.open(c));
        String status=!p.active ? "Avisos desligados" : p.done ? "✓  "+Plan.DATE.format(p.now)+"  ·  "+Engine.prefs(c).getString("at","") :
            !Engine.allowed(c) ? "Sem notificações" : Plan.DATE.format(p.now)+"  ·  "+(p.due?"Pendente":p.startLabel());
        w.setTextViewText(R.id.status,status);
        boolean can=p.active && !p.done;
        w.setTextViewText(R.id.action,can?"Já usei hoje":p.active?"Abrir":"Configurar");
        w.setOnClickPendingIntent(R.id.action,can?Engine.check(c,p):Engine.open(c));
        int[] ids=m.getAppWidgetIds(provider);
        if(ids.length>0)m.updateAppWidget(ids,w);
    }
}
