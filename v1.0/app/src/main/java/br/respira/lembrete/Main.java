package br.respira.lembrete;

import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class Main extends Activity {
    final int ink=0xff123e40, teal=0xff006c61, mint=0xffb5f2d7, paper=0xfff3f6f2, secondary=0xff486563;
    ScrollView scroll;
    LinearLayout page;
    int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    GradientDrawable bg(int color,int r){
        GradientDrawable d=new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(r)); return d;
    }
    <T extends View> T add(LinearLayout parent,T v,int h,int top) {
        LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,h);
        l.topMargin=dp(top); parent.addView(v,l); return v;
    }
    LinearLayout block(int color,int margin){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(bg(color,24));l.setPadding(dp(18),dp(18),dp(18),dp(18));
        return add(page,l,-2,margin);
    }
    TextView label(LinearLayout parent,String t,int size,int color,boolean bold,int gap){
        TextView v=new TextView(this); v.setText(t); v.setTextSize(size); v.setTextColor(color);
        v.setTypeface(Typeface.create("sans-serif"+(bold?"-medium":""),Typeface.NORMAL));
        v.setLineSpacing(0,1.07f); return add(parent,v,-2,gap);
    }
    Button button(LinearLayout parent,String title,int color,int text,int top,View.OnClickListener fn){
        Button b=new Button(this); b.setAllCaps(false); b.setText(title); b.setTextSize(16); b.setTextColor(text);
        b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setMinHeight(dp(51));
        b.setPadding(dp(10),dp(10),dp(10),dp(10));b.setStateListAnimator(null);
        b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33007766),bg(color,16),null));
        b.setOnClickListener(fn);return add(parent,b,-2,top);
    }
    void toast(String t){Toast.makeText(this,t,Toast.LENGTH_LONG).show();}
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        if(Build.VERSION.SDK_INT>=30) getWindow().setDecorFitsSystemWindows(false);
        scroll=new ScrollView(this);scroll.setClipToPadding(false);
        if(Build.VERSION.SDK_INT>=30)scroll.setOnApplyWindowInsetsListener((v,i)->{
            Insets s=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(s.left,s.top,s.right,s.bottom);return i;
        });
        page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20),dp(20),dp(20),dp(32));scroll.addView(page,new ScrollView.LayoutParams(-1,-2));
        setContentView(scroll);
    }
    private final SharedPreferences.OnSharedPreferenceChangeListener listener=(s,k)->{
        if("confirmed".equals(k)||"sent".equals(k))scroll.post(()->{if(!isFinishing() && !isDestroyed())render();});
    };
    final Runnable tick=new Runnable(){public void run(){
        if(!isFinishing() && !isDestroyed()){render();scroll.postDelayed(this,60000L);}
    }};
    @Override protected void onResume(){super.onResume(); Engine.prefs(this).registerOnSharedPreferenceChangeListener(listener); render();scroll.postDelayed(tick,60000L-System.currentTimeMillis()%60000L);}
    @Override protected void onPause(){scroll.removeCallbacks(tick);Engine.prefs(this).unregisterOnSharedPreferenceChangeListener(listener);super.onPause();}
    void enable(){
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            if(Engine.prefs(this).getBoolean("requested",false) && !shouldShowRequestPermissionRationale(android.Manifest.permission.POST_NOTIFICATIONS)){
                Engine.prefs(this).edit().putBoolean("active",true).apply();notifications();return;
            }
            Engine.prefs(this).edit().putBoolean("requested",true).apply();
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},8);return;
        }
        Engine.prefs(this).edit().putBoolean("active",true).apply();render();
        if(!Engine.allowed(this))notifications();
    }
    @Override public void onRequestPermissionsResult(int code,String[] perm,int[] results){
        super.onRequestPermissionsResult(code,perm,results);
        if(code==8) {
            Engine.prefs(this).edit().putBoolean("active",true).apply();
            render();
            if(!Engine.allowed(this))toast("Notificações bloqueadas. Libere os avisos nos ajustes do app.");
        }
    }
    void settings(Intent intent){
        try{startActivity(intent);}catch(ActivityNotFoundException|SecurityException e){toast("Abra as configurações do Android e procure por Respira.");}
    }
    void notifications(){
        Intent i=new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName());
        if(Engine.nm(this).areNotificationsEnabled())i.setAction(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_CHANNEL_ID,Engine.CHANNEL);
        settings(i);
    }
    void chooseTime(Plan p){
        new TimePickerDialog(this,(v,h,m)->{
            Engine.prefs(this).edit().putInt("start",60*h+m).apply();render();
        },p.start/60,p.start%60,true).show();
    }
    void chooseInterval(Plan p){
        int[] times={15,30,60,120};int cur=2;
        for(int i=0;i<times.length;i++)if(times[i]==p.interval)cur=i;
        new AlertDialog.Builder(this).setTitle("Repetir o mesmo aviso a cada…")
            .setSingleChoiceItems(new String[]{"15 minutos","30 minutos","1 hora","2 horas"},cur,(d,n)->{
                Engine.prefs(this).edit().putInt("interval",times[n]).apply();d.dismiss();render();
            }).setNegativeButton("Cancelar",null).show();
    }
    void pin(){
        AppWidgetManager m=getSystemService(AppWidgetManager.class);
        if(m!=null && m.isRequestPinAppWidgetSupported() && m.requestPinAppWidget(new ComponentName(this,Widget.class),null,null))return;
        toast("Na tela inicial, segure um espaço vazio e toque em Widgets. Procure Respira.");
    }
    void render(){
        Plan p=Engine.sync(this);
        page.removeAllViews();
        TextView title=label(page,"Respira",30,ink,true,0);
        title.setGravity(Gravity.CENTER_VERTICAL);title.setCompoundDrawablePadding(dp(10));
        android.graphics.drawable.Drawable icon=getDrawable(R.drawable.icon);icon.setBounds(0,0,dp(38),dp(38));title.setCompoundDrawables(icon,null,null,null);
        LinearLayout card=block(ink,16);
        Locale pt=new Locale("pt","BR");
        label(card,DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM",pt).format(p.now).toUpperCase(pt),12,mint,true,0);
        label(card,p.done?"Uso confirmado":p.active?"Bombinha de hoje":"Minha bombinha",26,Color.WHITE,true,7);
        String info=!p.active?"Ative os avisos e confirme aqui quando já tiver usado a bombinha.":
            p.done?"Você confirmou às "+Engine.prefs(this).getString("at","")+". Amanhã os avisos voltam às "+p.startLabel()+".":
            !Engine.allowed(this)?"O Android está bloqueando os avisos.":
            p.due?(p.next.toLocalDate().equals(p.now.toLocalDate())?"Sem confirmação. Próximo aviso previsto para "+Plan.CLOCK.format(p.next)+".":"Último aviso do dia. Você pode confirmar até a meia-noite."):
            "Primeiro aviso às "+p.startLabel()+". Se já usou hoje, pode confirmar agora.";
        label(card,info,16,0xffe1f3eb,false,6);
        if(!p.active)button(card,"Ativar lembretes",mint,ink,16,v->enable());
        else if(!p.done)button(card,"Já usei hoje",mint,ink,16,v->{if(!Engine.confirm(this,p.day))toast("O dia mudou. Confira o registro de hoje.");render();});
        else button(card,"Desfazer confirmação",0xff275456,Color.WHITE,14,v->new AlertDialog.Builder(this)
                .setTitle("Desfazer a confirmação?").setMessage("Use esta opção se tocou por engano. Os avisos de hoje serão retomados.")
                .setPositiveButton("Desfazer",(d,n)->{Engine.undo(this,p.day);render();}).setNegativeButton("Cancelar",null).show());
        if(!p.done)label(card,Engine.last(this),13,mint,false,12);
        if(p.active && !Engine.allowed(this))button(page,"Liberar notificações",0xffffe2bb,ink,12,v->notifications());
        LinearLayout routine=block(Color.WHITE,14);
        label(routine,"Horários dos avisos",19,ink,true,0);
        button(routine,"Primeiro aviso     ·     "+p.startLabel(),paper,ink,12,v->chooseTime(p));
        button(routine,"Repetir a cada     ·     "+p.intervalLabel(),paper,ink,8,v->chooseInterval(p));
        label(routine,"Os avisos param quando você confirma ou à meia-noite. Cada aviso se refere ao mesmo uso diário.",14,secondary,false,12);
        if(p.active && !Engine.precise(this)){
            label(routine,"O Android pode atrasar os avisos. Para melhorar a pontualidade, permita alarmes e lembretes.",14,secondary,false,10);
            button(routine,"Permitir alarmes e lembretes",0xffdef4eb,teal,8,v->settings(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName()))));
        }
        button(page,"Adicionar widget à tela inicial",teal,Color.WHITE,16,v->pin());
        if(p.active && Engine.allowed(this))button(page,"Testar notificação",Color.WHITE,teal,9,v->{
            if(!Engine.send(this,Engine.plan(this),true))notifications();
        });
        label(page,"Siga a prescrição. Se esqueceu um horário, confira a bula ou consulte um farmacêutico antes de decidir o que fazer.",14,secondary,false,16);
        label(page,"O horário da confirmação fica salvo apenas neste celular.",13,secondary,false,8);
        if(p.active)button(page,"Desativar lembretes",paper,secondary,8,v->new AlertDialog.Builder(this).setTitle("Desativar os avisos diários?")
            .setMessage("Eles só voltam quando você ativar os lembretes de novo.").setPositiveButton("Desativar",(d,n)->{
                Engine.prefs(this).edit().putBoolean("active",false).remove("sent").apply();render();
            }).setNegativeButton("Cancelar",null).show());
    }
}
