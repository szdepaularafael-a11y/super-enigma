package br.nexus.aether;
import android.content.Context;
import android.graphics.*;
import android.view.View;

public class Orb extends View {
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final float[] level = new float[48];
  private float spin;
  public Orb(Context c) { super(c); }
  protected void onDraw(Canvas c) {
    float cx = getWidth() / 2f, cy = getHeight() / 2f, R = Math.min(cx, cy) * 0.5f, energy = 0;
    spin += 0.15f;
    p.setStrokeCap(Paint.Cap.ROUND);
    for (int b = 0; b < 48; b++) {
      // Goertzel em 48 bandas logarítmicas
      double f = 60 * Math.pow(100, b / 47.0), k = 2 * Math.cos(2 * Math.PI * f / 48000), s0, s1 = 0, s2 = 0;
      for (float x : Engine.scope) { s0 = x + k * s1 - s2; s2 = s1; s1 = s0; }
      float mag = Engine.playing ? (float) Math.min(1, Math.sqrt(Math.max(0, s1 * s1 + s2 * s2 - k * s1 * s2)) / 14) : 0;
      level[b] = Math.max(mag, level[b] * 0.9f);
      energy += level[b] / 48;
    }
    p.setStyle(Paint.Style.FILL);
    p.setShader(new RadialGradient(cx, cy, R * (1.1f + energy), 0xAA00E5FF, 0x00000000, Shader.TileMode.CLAMP));
    c.drawCircle(cx, cy, R * (1.1f + energy), p);
    p.setShader(null);
    p.setStyle(Paint.Style.STROKE);
    for (int j = 0; j < 96; j++) {
      float v = level[j < 48 ? j : 95 - j];
      double a = Math.toRadians(j * 3.75 + spin);
      float x = (float) Math.cos(a), y = (float) Math.sin(a), out = R * (1.05f + 0.85f * v);
      p.setColor(j % 8 == 0 ? 0xFFFFC857 : 0xFF00E5FF);
      p.setStrokeWidth(6);
      c.drawLine(cx + x * R, cy + y * R, cx + x * out, cy + y * out, p);
    }
    p.setStrokeWidth(2);
    for (int j = 0; j < 3; j++) {
      p.setColor(j == 1 ? 0x88FFC857 : 0x6600E5FF);
      float rr = R * (0.35f + j * 0.22f + energy * 0.3f);
      c.drawArc(cx - rr, cy - rr, cx + rr, cy + rr, spin * (j + 1) * (j == 1 ? -3 : 2), 250, false, p);
    }
    postInvalidateDelayed(33);
  }
}
