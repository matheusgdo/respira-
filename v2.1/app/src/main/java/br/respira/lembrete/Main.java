package br.respira.lembrete;

import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.text.method.DigitsKeyListener;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

public final class Main extends Activity {
  Palette ui;
  SharedPreferences prefs;
  LinearLayout root, nav;
  int tab = 0;
  YearMonth month = YearMonth.now();
  boolean animate;
  final String[] tabs = {"Hoje", "Bombinhas", "Ajustes", "Dados"};
  static final String SUPPLY = "br.respira.lembrete.SUPPLY";
  ScrollView scroll;
  LinearLayout page;

  int dp(int x) {
    return Math.round(x * getResources().getDisplayMetrics().density);
  }

  GradientDrawable bg(int color, int r) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(dp(r));
    return d;
  }

  <T extends View> T add(LinearLayout parent, T v, int h, int top) {
    LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, h);
    l.topMargin = dp(top);
    parent.addView(v, l);
    return v;
  }

  LinearLayout block(int color, int margin) {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setBackground(bg(color, 24));
    l.setPadding(dp(18), dp(18), dp(18), dp(18));
    return add(page, l, -2, margin);
  }

  TextView label(LinearLayout parent, String t, int size, int color, boolean bold, int gap) {
    TextView v = new TextView(this);
    v.setText(t);
    v.setTextSize(size);
    v.setTextColor(color);
    v.setTypeface(Typeface.create("sans-serif" + (bold ? "-medium" : ""), Typeface.NORMAL));
    v.setLineSpacing(0, 1.07f);
    return add(parent, v, -2, gap);
  }

  Button button(
      LinearLayout parent, String title, int color, int text, int top, View.OnClickListener fn) {
    Button b = new Button(this);
    b.setAllCaps(false);
    b.setText(title);
    b.setTextSize(16);
    b.setTextColor(text);
    b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    b.setMinHeight(dp(51));
    b.setPadding(dp(10), dp(10), dp(10), dp(10));
    b.setStateListAnimator(null);
    b.setBackground(
        new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x33007766), bg(color, 16), null));
    b.setOnClickListener(fn);
    return add(parent, b, -2, top);
  }

  void toast(String t) {
    Toast.makeText(this, t, Toast.LENGTH_LONG).show();
  }

  @Override
  protected void onCreate(Bundle saved) {
    super.onCreate(saved);
    if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
    prefs = Engine.prefs(this);
    if (saved != null) {
      expanded = saved.getString("expanded", "");
      tab = saved.getInt("tab");
      month = YearMonth.parse(saved.getString("month", YearMonth.now().toString()));
    } else if (SUPPLY.equals(getIntent().getAction())) tab = 1;
    root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    scroll = new ScrollView(this);
    scroll.setClipToPadding(false);
    if (Build.VERSION.SDK_INT >= 30)
      root.setOnApplyWindowInsetsListener(
          (v, i) -> {
            Insets s =
                i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(s.left, s.top, s.right, s.bottom);
            return i;
          });
    page = new LinearLayout(this);
    page.setOrientation(LinearLayout.VERTICAL);
    page.setPadding(dp(20), dp(20), dp(20), dp(32));
    scroll.addView(page, new ScrollView.LayoutParams(-1, -2));
    root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    nav = new LinearLayout(this);
    nav.setPadding(dp(6), dp(7), dp(6), dp(9));
    root.addView(nav, new LinearLayout.LayoutParams(-1, -2));
    setContentView(root);
  }

  @Override
  protected void onNewIntent(Intent i) {
    super.onNewIntent(i);
    setIntent(i);
    select(SUPPLY.equals(i.getAction()) ? 1 : 0);
  }

  @Override
  protected void onSaveInstanceState(Bundle b) {
    super.onSaveInstanceState(b);
    b.putString("month", month.toString());
    b.putInt("tab", tab);
    b.putString("expanded", expanded);
  }

  private final SharedPreferences.OnSharedPreferenceChangeListener listener =
      (s, k) -> {
        if (k != null
            && (k.startsWith(History.PREFIX) || "sent".equals(k) || "postponed".equals(k)))
          scroll.post(
              () -> {
                if (!isFinishing() && !isDestroyed()) render();
              });
      };
  final Runnable tick =
      new Runnable() {
        public void run() {
          if (!isFinishing() && !isDestroyed()) {
            render();
            scroll.postDelayed(this, 60000L);
          }
        }
      };

  @Override
  protected void onResume() {
    super.onResume();
    Engine.prefs(this).registerOnSharedPreferenceChangeListener(listener);
    render();
    scroll.postDelayed(tick, 60000L - System.currentTimeMillis() % 60000L);
  }

  @Override
  protected void onPause() {
    scroll.removeCallbacks(tick);
    Engine.prefs(this).unregisterOnSharedPreferenceChangeListener(listener);
    super.onPause();
  }

  void enable() {
    if (Build.VERSION.SDK_INT >= 33
        && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
            != android.content.pm.PackageManager.PERMISSION_GRANTED) {
      if (Engine.prefs(this).getBoolean("requested", false)
          && !shouldShowRequestPermissionRationale(
              android.Manifest.permission.POST_NOTIFICATIONS)) {
        Engine.prefs(this).edit().putBoolean("active", true).apply();
        notifications();
        return;
      }
      Engine.prefs(this).edit().putBoolean("requested", true).apply();
      requestPermissions(new String[] {android.Manifest.permission.POST_NOTIFICATIONS}, 8);
      return;
    }
    Engine.prefs(this).edit().putBoolean("active", true).apply();
    render();
    if (!Engine.allowed(this)) notifications();
  }

  @Override
  public void onRequestPermissionsResult(int code, String[] perm, int[] results) {
    super.onRequestPermissionsResult(code, perm, results);
    if (code == 8) {
      Engine.prefs(this).edit().putBoolean("active", true).apply();
      render();
      if (!Engine.allowed(this))
        toast("Notificações bloqueadas. Libere os avisos nos ajustes do app.");
    }
  }

  void settings(Intent intent) {
    try {
      startActivity(intent);
    } catch (ActivityNotFoundException | SecurityException e) {
      toast("Abra as configurações do Android e procure por Respira.");
    }
  }

  void notifications() {
    Intent i =
        new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
    if (Engine.nm(this).areNotificationsEnabled())
      i.setAction(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
          .putExtra(Settings.EXTRA_CHANNEL_ID, Engine.CHANNEL);
    settings(i);
  }

  void chooseTime(Plan p) {
    new TimePickerDialog(
            dialogContext(),
            (v, h, m) -> {
              Engine.prefs(this).edit().putInt("start", 60 * h + m).remove("postponed").apply();
              render();
            },
            p.start / 60,
            p.start % 60,
            true)
        .show();
  }

  void select(int index) {
    tab = index;
    animate = true;
    scroll.scrollTo(0, 0);
    if (index == 0) month = YearMonth.now();
    render();
  }

  LinearLayout row(LinearLayout parent, int top) {
    LinearLayout r = add(parent, new LinearLayout(this), -2, top);
    r.setGravity(Gravity.CENTER_VERTICAL);
    return r;
  }

  <T extends View> T fill(T view, int gap) {
    LinearLayout.LayoutParams par = new LinearLayout.LayoutParams(0, -2, 1f);
    par.leftMargin = dp(gap);
    view.setLayoutParams(par);
    return view;
  }

  TextView centered(LinearLayout parent, String t, int size, int color, boolean bold) {
    TextView v = fill(label(parent, t, size, color, bold, 0), 0);
    v.setGravity(Gravity.CENTER);
    return v;
  }

  void heading(String title, String description) {
    label(page, title, 30, ui.ink, true, 0);
    label(page, description, 15, ui.sub, false, 4);
  }

  LinearLayout section(String text) {
    LinearLayout card = block(ui.sheet, 14);
    label(card, text, 19, ui.ink, true, 0);
    return card;
  }

  Button option(LinearLayout parent, String text, View.OnClickListener fn) {
    return button(parent, text, ui.soft, ui.accent, 9, fn);
  }

  void render() {
    if (isDestroyed() || isFinishing()) return;
    ui = new Palette(this);
    Plan p = Engine.sync(this);
    root.setBackgroundColor(ui.base);
    nav.setBackgroundColor(ui.sheet);
    if (Build.VERSION.SDK_INT >= 30) {
      WindowInsetsController system = getWindow().getInsetsController();
      int light =
          WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
              | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
      if (system != null) system.setSystemBarsAppearance(ui.dark ? 0 : light, light);
    } else {
      getWindow().setStatusBarColor(ui.base);
      getWindow().setNavigationBarColor(ui.sheet);
      root.setSystemUiVisibility(
          ui.dark
              ? 0
              : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    }
    page.removeAllViews();
    nav.removeAllViews();
    for (int i = 0; i < tabs.length; i++) {
      final int n = i;
      TextView b = centered(nav, tabs[i], 13, tab == i ? ui.accent : ui.sub, tab == i);
      b.setPadding(0, dp(14), 0, dp(14));
      b.setMinHeight(dp(48));
      b.setSelected(tab == i);
      if (i == tab) b.setBackground(bg(ui.soft, 16));
      b.setOnClickListener(v -> select(n));
    }
    if (tab == 0) {
      today(p);
      calendar(p);
    } else if (tab == 1) medicine(p);
    else if (tab == 2) settingsPage(p);
    else files();
    if (animate) {
      animate = false;
      page.setAlpha(.45f);
      page.setTranslationY(dp(7));
      page.animate().alpha(1).translationY(0).setDuration(190).start();
    }
  }

  void today(Plan p) {
    LinearLayout header = row(page, 0);
    TextView title = fill(label(header, "Respira", 30, ui.ink, true, 0), 0);
    title.setGravity(Gravity.CENTER_VERTICAL);
    title.setCompoundDrawablePadding(dp(9));
    android.graphics.drawable.Drawable icon = getDrawable(R.drawable.icon);
    icon.setBounds(0, 0, dp(36), dp(36));
    title.setCompoundDrawables(icon, null, null, null);
    TextView date =
        label(
            header,
            DateTimeFormatter.ofPattern("EEE, dd MMM", History.PT)
                .format(p.now)
                .toUpperCase(History.PT),
            12,
            ui.sub,
            true,
            0);
    date.setLayoutParams(new LinearLayout.LayoutParams(-2, -2));
    Inhaler med = new Inhaler(prefs, Inhaler.DAILY);
    LinearLayout card = block(ui.deep, 14);
    label(card, prefs.getString("name", "Bombinha").toUpperCase(History.PT), 13, ui.pale, true, 0);
    label(
        card,
        p.done
            ? "Confirmado às " + History.at(prefs, p.day)
            : !p.active ? "Lembretes pausados" : p.snoozed ? "Aviso adiado" : "Já usou hoje?",
        26,
        Color.WHITE,
        true,
        5);
    boolean later = p.next.toLocalDate().equals(p.now.toLocalDate());
    String info =
        !p.active
            ? "Ative os avisos em um toque."
            : !Engine.allowed(this)
                ? "As notificações estão bloqueadas."
                : p.done
                    ? "Próximo lembrete amanhã às " + p.startLabel() + "."
                    : !p.due
                        ? "Primeiro aviso às " + p.startLabel() + "."
                        : later
                            ? "Próximo aviso às " + Plan.CLOCK.format(p.next) + "."
                            : "Avisos encerrados à meia-noite.";
    label(card, info, 15, 0xfff1f7fa, false, 5);
    if (med.expired(p.now.toLocalDate()))
      label(
          card,
          "Validade vencida. Confira a embalagem e atualize o cadastro.",
          15,
          0xffffd6bb,
          true,
          10);
    if (!p.done && med.stock < 0)
      label(card, "Saldo não informado · Complete em Bombinhas", 13, ui.pale, false, 7);
    if (med.stock >= 0)
      label(
          card,
          med.balance()
              + (p.done
                  ? ""
                  : "  ·  " + Inhaler.jets(prefs.getInt("jets", 1)) + " por confirmação"),
          13,
          ui.pale,
          true,
          7);
    if (!p.active) button(card, "Ativar lembretes", ui.pale, ui.deep, 14, v -> enable());
    else if (!p.done) {
      button(
          card,
          "Já usei hoje",
          ui.pale,
          ui.deep,
          14,
          v -> {
            if (!Engine.confirm(this, p.day)) toast("Confira o registro de hoje.");
            animate = true;
            month = YearMonth.now();
            render();
          });
      if (p.canSnooze())
        button(
            card,
            "Lembrar em 15 minutos",
            ui.deep,
            ui.pale,
            2,
            v -> {
              if (!Engine.snooze(this, p.day)) toast("O horário de hoje mudou.");
              render();
            });
      label(card, Engine.last(this), 13, ui.pale, false, 6);
    } else
      button(
          card,
          "Desfazer confirmação",
          ui.deep,
          ui.pale,
          6,
          v ->
              new AlertDialog.Builder(dialogContext())
                  .setTitle("Desfazer a confirmação de hoje?")
                  .setMessage(
                      "Os avisos de hoje serão retomados. "
                          + ((History.PREFIX + p.day).equals(prefs.getString("debit", ""))
                              ? "O desconto será devolvido ao estoque."
                              : "O saldo atual será mantido."))
                  .setPositiveButton(
                      "Desfazer",
                      (d, n) -> {
                        Engine.undo(this, p.day);
                        render();
                      })
                  .setNegativeButton("Cancelar", null)
                  .show());
    if (p.active && !Engine.allowed(this))
      option(page, "Liberar notificações", v -> notifications());
    int unset = 0;
    for (Inhaler m : Inhaler.all(prefs)) if (m.expiry.isEmpty()) unset++;
    if (unset > 0)
      button(
          page,
          unset == 1
              ? "Falta cadastrar 1 validade  ›"
              : "Faltam cadastrar " + unset + " validades  ›",
          ui.sheet,
          ui.accent,
          10,
          v -> select(1));
    String warning = Supply.warning(prefs, p.now.toLocalDate());
    if (!warning.isEmpty()) button(page, warning + "  ›", ui.sheet, ui.warning, 12, v -> select(1));
  }

  void calendar(Plan p) {
    History h = new History(prefs);
    LocalDate now = p.now.toLocalDate();
    if (month.isAfter(YearMonth.from(now))) month = YearMonth.from(now);
    History.Month stats = h.new Month(month, now);
    LinearLayout card = block(ui.sheet, 14);
    LinearLayout header = row(card, 0);
    TextView prev =
        arrow(
            header,
            "‹",
            "Mês anterior",
            v -> {
              month = month.minusMonths(1);
              render();
            });
    String name = DateTimeFormatter.ofPattern("MMMM yyyy", History.PT).format(month);
    centered(header, Character.toUpperCase(name.charAt(0)) + name.substring(1), 18, ui.ink, true);
    TextView next =
        arrow(
            header,
            "›",
            "Próximo mês",
            v -> {
              month = month.plusMonths(1);
              render();
            });
    if (!month.isBefore(YearMonth.from(now))) next.setVisibility(View.INVISIBLE);
    YearMonth first = YearMonth.from(h.since);
    if (!h.entries.isEmpty() && h.entries.firstKey().isBefore(h.since))
      first = YearMonth.from(h.entries.firstKey());
    if (!month.isAfter(first)) prev.setVisibility(View.INVISIBLE);
    LinearLayout values = row(card, 9);
    centered(values, stats.percent(), 22, ui.accent, true);
    centered(values, stats.average(), 22, ui.ink, true);
    centered(values, String.valueOf(h.streak(now)), 22, ui.ink, true);
    LinearLayout keys = row(card, 2);
    centered(keys, "No mês", 12, ui.sub, false);
    centered(keys, "Hora média", 12, ui.sub, false);
    centered(keys, "Dias seguidos", 12, ui.sub, false);
    LinearLayout days = row(card, 19);
    for (String d : new String[] {"D", "S", "T", "Q", "Q", "S", "S"})
      centered(days, d, 12, ui.sub, true);
    int offset = month.atDay(1).getDayOfWeek().getValue() % 7;
    LinearLayout week = null;
    for (int i = 0; i < ((offset + month.lengthOfMonth() + 6) / 7) * 7; i++) {
      if (i % 7 == 0) week = row(card, 4);
      int day = i - offset + 1;
      TextView cell = centered(week, "", 15, ui.sub, false);
      cell.setMinHeight(dp(36));
      if (day < 1 || day > month.lengthOfMonth()) continue;
      LocalDate d = month.atDay(day);
      boolean logged = h.entries.containsKey(d), future = d.isAfter(now);
      cell.setText("" + day);
      if (logged) {
        cell.setBackground(bg(ui.accent, 13));
        cell.setTextColor(ui.accentText);
      } else if (d.equals(now)) {
        GradientDrawable circle = bg(ui.sheet, 13);
        circle.setStroke(dp(2), ui.accent);
        cell.setBackground(circle);
        cell.setTextColor(ui.accent);
      } else if (future || d.isBefore(h.since)) cell.setAlpha(.42f);
      String desc =
          History.FULL.format(d)
              + "  ·  "
              + (logged
                  ? "Confirmado às " + History.time(h.entries.get(d))
                  : d.isBefore(h.since) ? "Sem dados" : "Sem confirmação");
      cell.setContentDescription(future ? History.FULL.format(d) : desc);
      if (!future) cell.setOnClickListener(v -> toast(desc));
      LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) cell.getLayoutParams();
      lp.leftMargin = lp.rightMargin = dp(1);
    }
    label(
        card,
        stats.elapsed == 0
            ? "Nenhum dia acompanhado neste mês"
            : stats.count + " de " + stats.elapsed + " dias com confirmação",
        14,
        ui.ink,
        true,
        12);
    label(
        card,
        "O calendário e as estatísticas mostram só o uso diário. Os usos eventuais aparecem na"
            + " lista abaixo.",
        13,
        ui.sub,
        false,
        5);
    label(
        card,
        "O percentual considera os dias acompanhados até hoje. A sequência atual inclui ontem se"
            + " hoje ainda estiver em aberto.",
        13,
        ui.sub,
        false,
        6);
    LinearLayout list = section("Registros do mês");
    int shown = 0;
    for (Inhaler.Entry r : h.records) {
      if (!YearMonth.from(r.when).equals(month)) continue;
      shown++;
      label(
          list,
          Plan.DATE.format(r.when) + "   " + Plan.CLOCK.format(r.when) + "   ·   " + r.name,
          15,
          ui.ink,
          true,
          14);
      label(
          list,
          r.type() + (r.count > 0 ? "   ·   " + Inhaler.jets(r.count) : ""),
          14,
          ui.sub,
          false,
          2);
    }
    if (shown == 0) label(list, "Nenhum registro neste mês.", 15, ui.sub, false, 9);
    option(list, "Exportar histórico", v -> select(3));
  }

  TextView arrow(LinearLayout parent, String mark, String desc, View.OnClickListener click) {
    TextView v = label(parent, mark, 26, ui.accent, true, 0);
    v.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(46)));
    v.setGravity(Gravity.CENTER);
    v.setOnClickListener(click);
    v.setContentDescription(desc);
    v.setBackground(bg(ui.soft, 15));
    return v;
  }

  // Diálogos acompanham o tema escolhido no app.
  Context dialogContext() {
    return new ContextThemeWrapper(
        this,
        ui.dark
            ? android.R.style.Theme_Material_Dialog_Alert
            : android.R.style.Theme_Material_Light_Dialog_Alert);
  }

  void prompt(String title, String value, int limit, int min, int max, Consumer<String> save) {
    EditText edit = new EditText(dialogContext());
    edit.setSingleLine(true);
    edit.setFilters(new InputFilter[] {new InputFilter.LengthFilter(limit)});
    if (min >= 0) edit.setKeyListener(DigitsKeyListener.getInstance("0123456789"));
    edit.setText(value);
    edit.selectAll();
    LinearLayout frame = new LinearLayout(this);
    frame.setPadding(dp(22), dp(8), dp(22), 0);
    add(frame, edit, -2, 0);
    AlertDialog dialog =
        new AlertDialog.Builder(dialogContext())
            .setTitle(title)
            .setView(frame)
            .setPositiveButton("Salvar", null)
            .setNegativeButton("Cancelar", null)
            .create();
    dialog.setOnShowListener(
        x ->
            dialog
                .getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(
                    v -> {
                      String t = edit.getText().toString().trim();
                      if (t.isEmpty() || t.matches("(?s).*\\p{Cc}.*")) {
                        edit.setError("Preencha este campo.");
                        return;
                      }
                      if (min >= 0
                          && (!t.matches("[0-9]+")
                              || Integer.parseInt(t) < min
                              || Integer.parseInt(t) > max)) {
                        edit.setError("Informe um valor entre " + min + " e " + max + ".");
                        return;
                      }
                      dialog.dismiss();
                      save.accept(t);
                      render();
                    }));
    dialog.show();
  }

  void textSetting(String key, String title, String current, int limit) {
    prompt(title, current, limit, -1, -1, t -> prefs.edit().putString(key, t).apply());
  }

  void numberSetting(String key, String title, int current) {
    prompt(
        title,
        current < 0 ? "" : "" + current,
        4,
        0,
        9999,
        t -> prefs.edit().putInt(key, Integer.parseInt(t)).apply());
  }

  void medicine(Plan p) {
    heading("Bombinhas", "Acompanhe a validade e o saldo de cada uma.");
    History h = new History(prefs);
    LocalDate today = p.now.toLocalDate();
    for (Inhaler m : Inhaler.all(prefs)) {
      LinearLayout card = block(ui.sheet, 14);
      label(card, m.daily ? "USO DIÁRIO" : "USO EVENTUAL", 12, ui.accent, true, 0);
      label(card, m.name, 23, ui.ink, true, 3);
      boolean urgent = Supply.days(m, today) <= 30;
      label(card, Supply.dateLabel(m, today), 16, urgent ? ui.warning : ui.sub, urgent, 5);
      label(card, m.balance(), 15, m.stock >= 0 && m.stock <= m.low ? ui.warning : ui.sub, true, 5);
      if (m.daily) {
        label(
            card,
            Inhaler.jets(prefs.getInt("jets", 1)) + " por confirmação diária",
            14,
            ui.sub,
            false,
            6);
      } else {
        Inhaler.Entry recent = null;
        for (Inhaler.Entry event : h.records)
          if (event.id.equals(m.id)) {
            recent = event;
            break;
          }
        if (recent != null)
          label(
              card,
              "Último registro em "
                  + History.FULL.format(recent.when)
                  + " às "
                  + Plan.CLOCK.format(recent.when)
                  + " · "
                  + Inhaler.jets(recent.count),
              14,
              ui.sub,
              false,
              6);
        button(card, "Registrar uso eventual", ui.accent, ui.accentText, 12, v -> recordUse(m));
      }
      if (m.expiry.isEmpty()) option(card, "Informar validade", v -> chooseExpiry(m));
      option(
          card,
          m.id.equals(expanded) ? "Fechar detalhes" : "Editar e ver detalhes",
          v -> {
            expanded = m.id.equals(expanded) ? "" : m.id;
            render();
          });
      if (m.id.equals(expanded)) details(card, m, h);
    }
    button(
        page,
        "+  Adicionar bombinha eventual",
        ui.accent,
        ui.accentText,
        14,
        v ->
            prompt(
                "Nome da bombinha eventual",
                "",
                40,
                -1,
                -1,
                t -> {
                  if (uniqueName(t, "")) {
                    expanded = Inhaler.add(prefs, t);
                    toast("Cadastro criado. Informe a validade e o saldo.");
                  }
                }));
    LinearLayout alerts = section("Estoque e validade");
    label(
        alerts,
        "Alertas com 30, 14, 7 e 1 dia de antecedência, no vencimento e após vencer. A primeira"
            + " verificação do dia é às "
            + p.startLabel()
            + ".",
        14,
        ui.sub,
        false,
        8);
    boolean enabled = Supply.enabled(prefs);
    option(
        alerts,
        enabled ? "Pausar alertas de estoque e validade" : "Ativar alertas de estoque e validade",
        v -> {
          prefs.edit().putBoolean("monitor", !enabled).apply();
          if (!enabled && !Engine.nm(this).areNotificationsEnabled())
            settings(
                new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
          render();
        });
    if (enabled) {
      NotificationChannel ch = Engine.nm(this).getNotificationChannel(Supply.CHANNEL);
      if (!Engine.nm(this).areNotificationsEnabled()
          || ch != null && ch.getImportance() == NotificationManager.IMPORTANCE_NONE) {
        label(
            alerts,
            "O Android está bloqueando os alertas de estoque e validade.",
            14,
            ui.warning,
            true,
            10);
        option(
            alerts,
            "Abrir notificações",
            v ->
                settings(
                    new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())));
      }
    }
    label(
        page,
        "O saldo é uma estimativa em jatos. Confira o contador físico quando disponível. Os"
            + " registros não definem doses.",
        14,
        ui.sub,
        false,
        16);
  }

  String expanded = "";

  boolean uniqueName(String name, String omit) {
    for (Inhaler existing : Inhaler.all(prefs)) {
      if (!existing.id.equals(omit) && existing.name.equalsIgnoreCase(name)) {
        toast("Já existe esse nome. Use um identificador diferente.");
        return false;
      }
    }
    return true;
  }

  void chooseExpiry(Inhaler m) {
    LocalDate old = m.expiry.isEmpty() ? LocalDate.now() : LocalDate.parse(m.expiry);
    DatePickerDialog d =
        new DatePickerDialog(
            dialogContext(),
            (picker, y, mo, day) -> {
              LocalDate date = LocalDate.of(y, mo + 1, day);
              prefs.edit().putString(m.key("expiry"), date.toString()).apply();
              render();
            },
            old.getYear(),
            old.getMonthValue() - 1,
            old.getDayOfMonth());
    d.setTitle("Validade de " + m.name);
    d.show();
  }

  void recordUse(Inhaler m) {
    prompt(
        m.name + " · Quantos jatos você já usou?",
        "",
        4,
        1,
        9999,
        t -> {
          int n = Integer.parseInt(t);
          new AlertDialog.Builder(dialogContext())
              .setTitle("Registrar " + Inhaler.jets(n) + "?")
              .setMessage(
                  m.name
                      + " · Uso eventual. Este registro não confirma a rotina diária."
                      + (m.stock < 0
                          ? " O saldo ainda não foi informado."
                          : n > m.stock
                              ? " A quantidade supera o saldo. O contador ficará em zero."
                              : " O saldo ficará em " + Inhaler.jets(m.stock - n) + "."))
              .setNegativeButton("Cancelar", null)
              .setPositiveButton(
                  "Registrar",
                  (d, b) -> {
                    m.record(n);
                    render();
                    toast("Uso eventual registrado.");
                  })
              .show();
        });
  }

  void details(LinearLayout card, Inhaler m, History h) {
    if (m.daily) {
      option(
          card,
          "Jatos por confirmação  ·  " + prefs.getInt("jets", 1),
          v ->
              prompt(
                  "Jatos por confirmação",
                  String.valueOf(prefs.getInt("jets", 1)),
                  4,
                  1,
                  9999,
                  t -> prefs.edit().putInt("jets", Integer.parseInt(t)).apply()));
      label(
          card,
          "A quantidade serve para dar baixa no estoque. Alterações valem para as próximas"
              + " confirmações.",
          14,
          ui.sub,
          false,
          9);
    } else {
      label(
          card,
          "Sem lembretes de uso. Informe os jatos ao registrar cada uso.",
          14,
          ui.sub,
          false,
          10);
      for (Inhaler.Entry r : h.records)
        if (r.id.equals(m.id)) {
          option(
              card,
              "Desfazer último registro",
              v ->
                  new AlertDialog.Builder(dialogContext())
                      .setTitle("Remover o último registro?")
                      .setMessage(
                          m.name
                              + " · "
                              + Inhaler.jets(r.count)
                              + " em "
                              + History.FULL.format(r.when)
                              + " às "
                              + Plan.CLOCK.format(r.when)
                              + ". "
                              + (prefs.contains(m.key("credit." + r.key))
                                  ? "O desconto será devolvido."
                                  : "O saldo não será alterado. Confira o contador."))
                      .setNegativeButton("Cancelar", null)
                      .setPositiveButton(
                          "Desfazer",
                          (d, b) -> {
                            m.undoEvent(r.key);
                            render();
                          })
                      .show());
          break;
        }
    }
    option(
        card,
        m.stock < 0 ? "Informar saldo em jatos" : "Ajustar saldo  ·  " + m.stock,
        v ->
            prompt(
                "Jatos restantes",
                m.stock < 0 ? "" : "" + m.stock,
                4,
                0,
                9999,
                t -> m.setStock(Integer.parseInt(t))));
    if (m.stock >= 0) {
      LinearLayout adjust = row(card, 8);
      fill(
              button(
                  adjust,
                  "− 1",
                  ui.soft,
                  ui.accent,
                  0,
                  v -> {
                    m.setStock(m.stock - 1);
                    render();
                  }),
              0)
          .setEnabled(m.stock > 0);
      fill(
              button(
                  adjust,
                  "+ 1",
                  ui.soft,
                  ui.accent,
                  0,
                  v -> {
                    m.setStock(m.stock + 1);
                    render();
                  }),
              10)
          .setEnabled(m.stock < 9999);
      option(
          card,
          "Parar de contar jatos",
          v ->
              new AlertDialog.Builder(dialogContext())
                  .setTitle("Remover o saldo?")
                  .setMessage("A validade e os registros de uso continuam salvos.")
                  .setNegativeButton("Cancelar", null)
                  .setPositiveButton(
                      "Remover",
                      (d, n) -> {
                        m.setStock(-1);
                        render();
                      })
                  .show());
    }
    option(
        card,
        "Avisar com " + m.low + " jatos ou menos",
        v -> numberSetting(m.key("low"), "Alerta de estoque baixo", m.low));
    if (!m.expiry.isEmpty()) {
      option(card, "Editar validade", v -> chooseExpiry(m));
      option(
          card,
          "Remover validade",
          v ->
              new AlertDialog.Builder(dialogContext())
                  .setTitle("Remover a validade?")
                  .setMessage("Os alertas de validade desta bombinha serão interrompidos.")
                  .setNegativeButton("Cancelar", null)
                  .setPositiveButton(
                      "Remover",
                      (d, n) -> {
                        prefs.edit().remove(m.key("expiry")).apply();
                        render();
                      })
                  .show());
    }
    option(
        card,
        "Editar nome",
        v ->
            prompt(
                "Nome da bombinha",
                m.name,
                40,
                -1,
                -1,
                t -> {
                  if (uniqueName(t, m.id)) prefs.edit().putString(m.key("name"), t).apply();
                }));
    if (!m.daily)
      option(
          card,
          "Excluir cadastro",
          v ->
              new AlertDialog.Builder(dialogContext())
                  .setTitle("Excluir " + m.name + "?")
                  .setMessage(
                      "O estoque e os alertas desta bombinha serão removidos. Os usos anteriores"
                          + " continuam no histórico.")
                  .setNegativeButton("Cancelar", null)
                  .setPositiveButton(
                      "Excluir",
                      (d, i) -> {
                        m.remove();
                        expanded = "";
                        render();
                      })
                  .show());
  }

  void pick(String key, String title, String[] options) {
    new AlertDialog.Builder(dialogContext())
        .setTitle(title)
        .setSingleChoiceItems(
            options,
            prefs.getInt(key, 0),
            (dialog, i) -> {
              prefs.edit().putInt(key, i).apply();
              dialog.dismiss();
              animate = true;
              render();
            })
        .setNegativeButton("Cancelar", null)
        .show();
  }

  void pin(boolean compact) {
    AppWidgetManager m = getSystemService(AppWidgetManager.class);
    Class<?> type = compact ? Compact.class : Widget.class;
    if (m != null
        && m.isRequestPinAppWidgetSupported()
        && m.requestPinAppWidget(new ComponentName(this, type), null, null)) return;
    toast("Na tela inicial, segure um espaço vazio e toque em Widgets. Procure Respira.");
  }

  void settingsPage(Plan p) {
    heading("Ajustes", "Personalize o Respira.");
    LinearLayout routine = section("Lembretes diários");
    option(routine, "Primeiro aviso  ·  " + p.startLabel(), v -> chooseTime(p));
    option(
        routine,
        "Repetir a cada  ·  " + p.intervalLabel(),
        v ->
            prompt(
                "Intervalo em minutos",
                "" + p.interval,
                3,
                15,
                720,
                t ->
                    prefs
                        .edit()
                        .putInt("interval", Integer.parseInt(t))
                        .remove("postponed")
                        .apply()));
    label(
        routine,
        "Os avisos se referem ao mesmo uso diário e param quando você confirma ou à meia-noite.",
        14,
        ui.sub,
        false,
        12);
    if (!p.active) button(routine, "Ativar lembretes", ui.accent, ui.accentText, 12, v -> enable());
    else {
      if (!Engine.allowed(this)) option(routine, "Liberar notificações", v -> notifications());
      if (!Engine.precise(this)) {
        label(
            routine,
            "O Android pode atrasar os avisos. Para melhorar a pontualidade, permita alarmes e"
                + " lembretes.",
            14,
            ui.sub,
            false,
            10);
        option(
            routine,
            "Permitir alarmes e lembretes",
            v ->
                settings(
                    new Intent(
                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:" + getPackageName()))));
      }
      option(
          routine,
          "Desativar lembretes",
          v ->
              new AlertDialog.Builder(dialogContext())
                  .setTitle("Pausar a rotina diária?")
                  .setMessage(
                      "Os alertas de estoque e validade têm um controle separado em Bombinhas.")
                  .setPositiveButton(
                      "Desativar",
                      (d, n) -> {
                        prefs
                            .edit()
                            .putBoolean("monitor", Supply.enabled(prefs))
                            .putBoolean("active", false)
                            .remove("sent")
                            .remove("postponed")
                            .apply();
                        render();
                      })
                  .setNegativeButton("Cancelar", null)
                  .show());
    }
    LinearLayout alerts = section("Notificações");
    String msg = prefs.getString("message", "Já usou a bombinha hoje?");
    label(alerts, msg, 16, ui.sub, false, 10);
    option(
        alerts, "Editar mensagem", v -> textSetting("message", "Título do próximo aviso", msg, 96));
    option(alerts, "Som e vibração no Android", v -> notifications());
    option(
        alerts,
        "Testar notificação",
        v -> {
          if (!Engine.send(this, Engine.plan(this), true)) notifications();
        });
    label(
        alerts,
        "A mensagem e o nome exibido no widget podem ficar visíveis para outras pessoas.",
        13,
        ui.sub,
        false,
        10);
    LinearLayout style = section("Aparência");
    option(
        style,
        "Tema  ·  " + Palette.THEMES[prefs.getInt("theme", 0)],
        v -> pick("theme", "Tema", Palette.THEMES));
    option(
        style,
        "Cor  ·  " + Palette.COLORS[prefs.getInt("accent", 0)],
        v -> pick("accent", "Cor do app e dos widgets", Palette.COLORS));
    LinearLayout widgets = section("Tela inicial");
    option(widgets, "Adicionar widget  ·  4 × 1", v -> pin(false));
    option(widgets, "Adicionar mini  ·  2 × 2", v -> pin(true));
    label(
        page,
        "Siga sua prescrição. O app registra confirmações e não calcula doses.",
        14,
        ui.sub,
        false,
        16);
  }

  void files() {
    heading("Seus dados", "O Respira funciona offline.");
    LinearLayout report = section("Histórico completo");
    int count = new History(prefs).records.size();
    label(
        report,
        count == 0 ? "Sem registros até agora." : count + (count == 1 ? " registro" : " registros"),
        16,
        ui.sub,
        false,
        9);
    option(report, "Salvar relatório em PDF", v -> chooseFile(Archive.PDF));
    option(report, "Salvar planilha em CSV", v -> chooseFile(Archive.CSV));
    LinearLayout copy = section("Backup local");
    label(
        copy,
        "Inclui as bombinhas, os registros e as preferências. Guarde o arquivo em um lugar privado."
            + " Os arquivos exportados não têm senha.",
        15,
        ui.sub,
        false,
        8);
    option(copy, "Criar backup em JSON", v -> chooseFile(Archive.COPY));
    option(copy, "Restaurar backup", v -> chooseFile(Archive.RESTORE));
    LinearLayout about = section("Como ler os registros");
    label(
        about,
        "Cada horário corresponde ao momento do registro. Um dia sem registro não indica se"
            + " você usou a bombinha.",
        15,
        ui.sub,
        false,
        10);
    label(
        about,
        "O histórico completo começa em "
            + History.FULL.format(new History(prefs).since)
            + ". A versão 1.0 guardava apenas a última confirmação.",
        15,
        ui.sub,
        false,
        10);
    label(page, "Respira   ·   Versão 2.1", 14, ui.sub, true, 20);
  }

  void chooseFile(int code) {
    boolean read = code == Archive.RESTORE;
    Intent i =
        new Intent(read ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE);
    String ext = code == Archive.PDF ? "pdf" : code == Archive.CSV ? "csv" : "json";
    i.setType(
        read
            ? "*/*"
            : code == Archive.PDF
                ? "application/pdf"
                : code == Archive.CSV ? "text/csv" : "application/json");
    if (!read) i.putExtra(Intent.EXTRA_TITLE, "Respira-" + LocalDate.now() + "." + ext);
    try {
      startActivityForResult(i, code);
    } catch (ActivityNotFoundException e) {
      toast("Não foi possível abrir o seletor de arquivos.");
    }
  }

  @Override
  protected void onActivityResult(int code, int result, Intent data) {
    super.onActivityResult(code, result, data);
    if (result != RESULT_OK || data == null || data.getData() == null || code < 71 || code > 74)
      return;
    Uri uri = data.getData();
    new Thread(
            () -> {
              try {
                if (code == Archive.RESTORE) {
                  Archive a;
                  try (InputStream stream = getContentResolver().openInputStream(uri)) {
                    a = new Archive(stream);
                  }
                  runOnUiThread(
                      () -> {
                        if (!isDestroyed() && !isFinishing()) preview(a);
                      });
                } else {
                  try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                    Archive.write(code, prefs, out);
                  }
                  runOnUiThread(() -> toast("Arquivo salvo."));
                }
              } catch (Exception e) {
                runOnUiThread(
                    () ->
                        toast(
                            code == Archive.RESTORE
                                ? "Não foi possível ler este backup do Respira. Nada foi"
                                    + " alterado."
                                : "Falha ao salvar. Confira o local e o espaço disponível."));
              }
            },
            "Respira-arquivo")
        .start();
  }

  void preview(Archive a) {
    int added = 0;
    for (LocalDate date : a.rows.keySet()) if (!prefs.contains(History.PREFIX + date)) added++;
    for (String k : a.extras.keySet()) if (k.startsWith("use.") && !prefs.contains(k)) added++;
    String state = a.values.optBoolean("active") ? "ativados" : "desativados";
    new AlertDialog.Builder(dialogContext())
        .setTitle("Restaurar dados?")
        .setMessage(
            "O backup acrescentará "
                + added
                + " registro(s). Em datas repetidas, a confirmação diária local é mantida. Os"
                + " cadastros, o estoque e os ajustes serão substituídos. Os lembretes ficarão "
                + state
                + ". O som e as permissões continuam sob controle do Android.")
        .setNegativeButton("Cancelar", null)
        .setPositiveButton(
            "Restaurar",
            (d, n) -> {
              try {
                a.merge(prefs);
                Engine.nm(this).cancel(Engine.NOTICE);
                select(0);
                toast("Backup restaurado. Confira o estoque e os horários.");
              } catch (Exception e) {
                toast("Não foi possível restaurar os dados.");
              }
            })
        .show();
  }
}
