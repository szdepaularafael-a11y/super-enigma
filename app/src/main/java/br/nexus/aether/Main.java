package br.nexus.aether;
import android.app.Activity;
import android.content.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.Random;

public class Main extends Activity {
  private final String[] names = {"Chuva", "Vento", "Drone", "Cristais", "Coração", "Pulsar", "Rádio", "Binaural 10 Hz", "Densidade", "Altura"};
  private final SeekBar[] bars = new SeekBar[10];
  private final Random r = new Random();
  private SharedPreferences mem;
  private LinearLayout box;
  private TextView status;
  private float[] champion, rival;
  private boolean championIsA, control;

  public void onCreate(Bundle s) {
    super.onCreate(s);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    mem = getSharedPreferences("evo", 0);
    champion = Engine.genes.clone();
    for (int i = 0; i < 10; i++) champion[i] = mem.getFloat("g" + i, champion[i]);
    LinearLayout root = column();
    root.setBackgroundColor(0xFF03060B);
    root.setPadding(36, 80, 36, 80);
    ScrollView scroll = new ScrollView(this);
    scroll.setBackgroundColor(0xFF03060B);
    scroll.addView(root);
    setContentView(scroll);
    box = root;
    text("A E T H E R  //  2.0", 24, 0xFF00E5FF);
    text("paisagem sonora generativa e evolutiva", 12, 0xFFFFC857);
    box.addView(new Orb(this), new LinearLayout.LayoutParams(-1, getResources().getDisplayMetrics().widthPixels * 9 / 10));
    button("▶  ATIVAR", v -> play(champion));
    button("■  SILENCIAR", v -> startService(new Intent(this, Engine.class).setAction("stop")));

    card(root);
    text("DUELO EVOLUTIVO CEGO", 16, 0xFF00E5FF);
    status = text("", 13, 0xFFB8C7D9);
    button("Novo duelo", v -> duel());
    button("Ouvir A", v -> { if (rival != null) play(championIsA ? champion : rival); });
    button("Ouvir B", v -> { if (rival != null) play(championIsA ? rival : champion); });
    button("Prefiro A", v -> vote(championIsA));
    button("Prefiro B", v -> vote(!championIsA));
    score();

    card(root);
    text("MESA DE CAMADAS", 16, 0xFF00E5FF);
    for (int i = 0; i < 10; i++) slider(i);
    text("Volume", 13, 0xFFB8C7D9);
    SeekBar vol = bar(50, (int) (Engine.volume * 100));
    vol.setOnSeekBarChangeListener(on(p -> Engine.volume = p / 100f));
    box = root;
    text("Volume baixo protege a audição. Não é tratamento médico. Não use dirigindo. Para o binaural, use fones. O movimento do celular reduz a densidade das notas.", 11, 0xFF6B7C93);
  }
  private void play(float[] g) {
    Engine.genes = g.clone();
    startForegroundService(new Intent(this, Engine.class));
  }
  private void duel() {
    control = r.nextInt(4) == 0;
    rival = champion.clone();
    for (int i = 0; i < 10; i++) {
      if (control) rival[i] = r.nextFloat() * 0.7f;
      else if (r.nextInt(3) == 0) rival[i] = (float) Math.max(0, Math.min(1, rival[i] + r.nextGaussian() * 0.25));
    }
    rival[7] = control ? champion[7] : rival[7];
    championIsA = r.nextBoolean();
    status.setText("Duelo pronto. Ouça A e B e escolha. A identidade de cada um fica oculta.");
    play(championIsA ? champion : rival);
  }
  private void vote(boolean keptChampion) {
    if (rival == null) return;
    SharedPreferences.Editor e = mem.edit();
    if (control) {
      e.putInt("tests", mem.getInt("tests", 0) + 1);
      if (keptChampion) e.putInt("wins", mem.getInt("wins", 0) + 1);
    } else {
      e.putInt("gen", mem.getInt("gen", 0) + 1);
      if (!keptChampion) champion = rival;
    }
    for (int i = 0; i < 10; i++) e.putFloat("g" + i, champion[i]);
    e.apply();
    rival = null;
    for (int i = 0; i < 10; i++) bars[i].setProgress((int) (champion[i] * 100));
    play(champion);
    score();
  }
  private void score() {
    status.setText("Gerações: " + mem.getInt("gen", 0) + "\nControle (sua paisagem vs. sorteada): "
        + mem.getInt("wins", 0) + " vitórias em " + mem.getInt("tests", 0)
        + "\nPerto de metade = ainda sem preferência clara.");
  }
  private void slider(int i) {
    text(names[i], 13, 0xFFB8C7D9);
    bars[i] = bar(100, (int) (champion[i] * 100));
    bars[i].setOnSeekBarChangeListener(on(p -> {
      champion[i] = p / 100f;
      mem.edit().putFloat("g" + i, champion[i]).apply();
      Engine.genes = champion.clone();
    }));
  }
  private SeekBar.OnSeekBarChangeListener on(java.util.function.IntConsumer f) {
    return new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar b, int p, boolean user) { if (user) f.accept(p); }
      public void onStartTrackingTouch(SeekBar b) { }
      public void onStopTrackingTouch(SeekBar b) { }
    };
  }
  private SeekBar bar(int max, int value) {
    SeekBar b = new SeekBar(this);
    b.setMax(max);
    b.setProgress(value);
    b.setPadding(30, 12, 30, 24);
    box.addView(b);
    return b;
  }
  private LinearLayout column() {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    return l;
  }
  private GradientDrawable shape(int fill, int line) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(fill);
    d.setStroke(2, line);
    d.setCornerRadius(28);
    return d;
  }
  private void card(LinearLayout root) {
    box = column();
    box.setPadding(28, 28, 28, 28);
    box.setBackground(shape(0xFF08111D, 0xFF123A4A));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.topMargin = 32;
    root.addView(box, p);
  }
  private TextView text(String s, int size, int color) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextSize(size);
    t.setTextColor(color);
    t.setTypeface(Typeface.MONOSPACE);
    t.setGravity(Gravity.CENTER_HORIZONTAL);
    t.setPadding(0, 10, 0, 6);
    box.addView(t);
    return t;
  }
  private void button(String s, View.OnClickListener l) {
    Button b = new Button(this);
    b.setText(s);
    b.setTextColor(0xFFE8FBFF);
    b.setTypeface(Typeface.MONOSPACE);
    b.setBackground(shape(0xFF0B1B2B, 0xFF00E5FF));
    b.setOnClickListener(l);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.topMargin = 16;
    box.addView(b, p);
  }
}
