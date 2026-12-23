package br.respira.lembrete;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import android.app.*;
import android.appwidget.*;
import android.widget.*;
import android.content.*;
import android.view.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk={34,35})
public class AndroidTest {
    @Test public void screenAndAction() throws Exception {
        Application context=RuntimeEnvironment.getApplication();
        shadowOf(context).grantPermissions("android.permission.POST_NOTIFICATIONS");
        Main m=Robolectric.buildActivity(Main.class).setup().get();
        assertFalse(Engine.plan(m).active);
        Engine.prefs(m).edit().putInt("start",0).commit();
        m.enable();
        assertTrue(Engine.plan(m).due);
        assertTrue(Engine.allowed(m));
        Notification n=shadowOf(Engine.nm(m)).getNotification(Engine.NOTICE);
        assertNotNull(n);
        assertEquals("Já usei hoje",n.actions[0].title.toString());
        n.actions[0].actionIntent.send();
        shadowOf(android.os.Looper.getMainLooper()).idle();
        assertTrue(Engine.plan(m).done);
        assertNull(shadowOf(Engine.nm(m)).getNotification(Engine.NOTICE));
        Engine.sync(m);
        assertNull(shadowOf(Engine.nm(m)).getNotification(Engine.NOTICE));
        Engine.undo(m,Engine.plan(m).day);
        assertNotNull(shadowOf(Engine.nm(m)).getNotification(Engine.NOTICE));
    }
    @Test public void widget() throws Exception {
        Application c=RuntimeEnvironment.getApplication();
        shadowOf(c).grantPermissions("android.permission.POST_NOTIFICATIONS");
        Engine.prefs(c).edit().putInt("start",0).putBoolean("active",true).commit();
        org.robolectric.shadows.ShadowAppWidgetManager w=shadowOf(AppWidgetManager.getInstance(c));
        int id=w.createWidget(Widget.class,R.layout.widget);
        Engine.sync(c);
        View widget=w.getViewFor(id);
        TextView b=widget.findViewById(R.id.action);
        assertEquals("Já usei hoje",b.getText().toString());
        b.performClick();
        shadowOf(android.os.Looper.getMainLooper()).idle();
        assertTrue(Engine.plan(c).done);
        assertEquals("Abrir",((TextView)w.getViewFor(id).findViewById(R.id.action)).getText().toString());
        assertNull(shadowOf(Engine.nm(c)).getNotification(Engine.NOTICE));
    }
}
