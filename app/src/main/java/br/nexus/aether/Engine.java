package br.nexus.aether;
import android.app.*;
import android.content.*;
import android.hardware.*;
import android.media.*;
import android.os.*;
import java.util.Random;

public class Engine extends Service implements SensorEventListener {
  // 0-7: camadas, 8: densidade, 9: oitava
  static volatile float[] genes = {.4f, .3f, .35f, .5f, .2f, .2f, .1f, 0f, .5f, .5f};
  static final float[] scope = new float[1024];
  static volatile boolean playing;
  static volatile float motion;
  static volatile float volume = 0.3f;
  private volatile int generation;
  private Thread thread;
  private AudioFocusRequest focus;
  private final BroadcastReceiver unplug = new BroadcastReceiver() {
    public void onReceive(Context c, Intent i) { generation++; stopSelf(); }
  };
  public IBinder onBind(Intent i) { return null; }
  public void onCreate() {
    registerReceiver(unplug, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
  }
  public int onStartCommand(Intent in, int flags, int id) {
    if (in == null || "stop".equals(in.getAction())) { generation++; stopSelf(); return START_NOT_STICKY; }
    NotificationManager nm = getSystemService(NotificationManager.class);
    nm.createNotificationChannel(new NotificationChannel("a", "Sessão", NotificationManager.IMPORTANCE_LOW));
    PendingIntent stop = PendingIntent.getService(this, 1,
        new Intent(this, Engine.class).setAction("stop"), PendingIntent.FLAG_IMMUTABLE);
    startForeground(1, new Notification.Builder(this, "a").setSmallIcon(android.R.drawable.ic_media_play)
        .setContentTitle("AETHER tocando (toque para parar)").setContentIntent(stop).build());
    int mine = ++generation;
    if (thread != null) try { thread.join(500); } catch (InterruptedException e) { }
    AudioManager am = getSystemService(AudioManager.class);
    if (focus != null) am.abandonAudioFocusRequest(focus);
    focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setOnAudioFocusChangeListener(f -> { if (f < 0) { generation++; stopSelf(); } }).build();
    am.requestAudioFocus(focus);
    SensorManager sm = getSystemService(SensorManager.class);
    sm.unregisterListener(this);
    sm.registerListener(this, sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_NORMAL);
    thread = new Thread(() -> play(mine));
    thread.start();
    playing = true;
    return START_NOT_STICKY;
  }
  public void onSensorChanged(SensorEvent e) {
    double g = Math.sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2]);
    motion = (float) (motion * 0.95 + Math.min(1, Math.abs(g - 9.81) / 3) * 0.05);
  }
  public void onAccuracyChanged(Sensor s, int a) { }

  private void play(int mine) {
    final int rate = 48000, n = 1024;
    final double tau = 2 * Math.PI;
    PowerManager.WakeLock lock = getSystemService(PowerManager.class)
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "aether:audio");
    lock.acquire(31 * 60000L);
    AudioTrack t = new AudioTrack.Builder()
        .setAudioFormat(new AudioFormat.Builder().setSampleRate(rate)
            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
        .setBufferSizeInBytes(n * 32).build();
    float[] buf = new float[n * 2], mix = new float[8];
    float[] echoL = new float[17513], echoR = new float[23041];
    int[] scale = {0, 2, 4, 7, 9, 12, 14, 16};
    Random r = new Random();
    double rain = 0, wind = 0, drop = 0, d1 = 0, d2 = 0, bell = 0, bellEnv = 0, bellF = 440,
        star = 0, starEnv = 0, starF = 220, radio = 0, rb = 0, bl = 0, br = 0, heart = 0;
    int note = 3;
    long i = 0, total = 30L * 60 * rate, nextBell = 0, nextStar = rate, beatPos = 0;
    float gain = 0, pan = 0.5f;
    t.play();
    while (true) {
      boolean ending = mine != generation || i >= total;
      if (ending && gain <= 0) break;
      float[] g = genes;
      double calm = 1 - 0.6 * motion, root = 55 * Math.pow(2, g[9]);
      for (int k = 0; k < n; k++, i++) {
        gain = ending ? Math.max(0, gain - 1f / 4800) : Math.min(1, gain + 1f / (2 * rate));
        for (int j = 0; j < 8; j++) mix[j] += (g[j] - mix[j]) * 0.0002f;
        double sec = i / (double) rate, w = r.nextDouble() * 2 - 1;
        // 1 chuva: ruído filtrado + gotas
        rain += (w - rain) * 0.25;
        if (r.nextInt(2400) == 0) drop = r.nextDouble();
        drop *= 0.996;
        double s1 = (w - rain) * 0.25 + drop * w * 0.6;
        // 2 vento: corte do filtro em períodos que não se alinham
        wind += (w - wind) * (0.008 + 0.006 * Math.sin(sec * 0.37) + 0.0015 * Math.sin(sec * 0.91));
        double s2 = wind * 3 * (0.7 + 0.3 * Math.sin(sec * 0.23));
        // 3 drone
        d1 += tau * root / rate;
        d2 += tau * root * 1.503 / rate;
        double s3 = (Math.sin(d1) + 0.6 * Math.sin(d2)) * 0.4;
        // 4 cristais: melodia por cadeia de Markov
        if (i >= nextBell) {
          note = Math.max(0, Math.min(7, note + new int[]{-2, -1, -1, 1, 1, 2}[r.nextInt(6)]));
          bellF = root * 8 * Math.pow(2, scale[note] / 12.0);
          bellEnv = 1;
          pan = r.nextFloat();
          nextBell = i + (long) (rate * (1 + r.nextDouble() * 4) / (calm * (0.4 + g[8])));
        }
        bell += tau * bellF / rate;
        bellEnv *= 0.99996;
        double s4 = Math.sin(bell + 1.4 * bellEnv * Math.sin(bell * 2.76)) * bellEnv * 0.4;
        // 5 coração
        if (++beatPos > rate * 60 / (50 + 30 * g[8])) beatPos = 0;
        double bt = beatPos / (double) rate, bt2 = bt - 0.28;
        heart += tau * 52 / rate;
        double s5 = Math.sin(heart) * (Math.exp(-bt * 18) + (bt2 > 0 ? 0.6 * Math.exp(-bt2 * 22) : 0));
        // 6 pulsar
        if (i >= nextStar) {
          starF = root * 4 * Math.pow(2, scale[r.nextInt(8)] / 12.0);
          starEnv = 1;
          nextStar = i + (long) (rate * (0.4 + r.nextDouble() * 2.5) / calm);
        }
        star += tau * starF / rate;
        starEnv *= 0.9992;
        double s6 = Math.sin(star) * starEnv * 0.5;
        // 7 rádio: ressonador varrendo
        double f = 2 * Math.sin(Math.PI * (900 + 600 * Math.sin(sec * 0.11)) / rate);
        radio += f * rb;
        rb += f * (w * 0.05 - radio - 0.08 * rb);
        double s7 = rb * 0.5;
        // 8 batimento binaural 10 Hz
        bl += tau * 400 / rate;
        br += tau * 410 / rate;
        double common = s1 * mix[0] + s2 * mix[1] + s3 * mix[2] + s5 * mix[4] + s7 * mix[6];
        double sp = s4 * mix[3] + s6 * mix[5];
        double left = common + sp * (1 - pan) * 1.4 + Math.sin(bl) * mix[7] * 0.2;
        double right = common + sp * pan * 1.4 + Math.sin(br) * mix[7] * 0.2;
        // espaço: ecos cruzados
        int a = (int) (i % echoL.length), b = (int) (i % echoR.length);
        float el = echoL[a], er = echoR[b];
        echoL[a] = (float) (sp * 0.5 + er * 0.45);
        echoR[b] = (float) (sp * 0.5 + el * 0.45);
        float v = gain * Math.min(volume, 0.5f);
        buf[2 * k] = (float) Math.tanh((left + el * 0.5) * 0.7) * v;
        buf[2 * k + 1] = (float) Math.tanh((right + er * 0.5) * 0.7) * v;
      }
      for (int k = 0; k < scope.length; k++) scope[k] = buf[2 * k] + buf[2 * k + 1];
      t.write(buf, 0, buf.length, AudioTrack.WRITE_BLOCKING);
    }
    t.stop();
    t.release();
    if (lock.isHeld()) lock.release();
    if (mine == generation) stopSelf();
  }
  public void onDestroy() {
    generation++;
    playing = false;
    getSystemService(SensorManager.class).unregisterListener(this);
    unregisterReceiver(unplug);
    if (focus != null) getSystemService(AudioManager.class).abandonAudioFocusRequest(focus);
  }
}
