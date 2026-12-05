package cohorthub.android;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/**
 * Bar chart drawn by hand on a Canvas: the Android twin of the desktop BarChart (which uses Graphics2D).
 * Light grid lines, rounded gradient bars, the value above each bar and a label under it.
 */
public class BarChartView extends View {

    private String[] labels = new String[0];
    private double[] values = new double[0];
    private int[] colors;
    private String unit = "";
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public BarChartView(Context c, AttributeSet a) {
        super(c, a);
    }

    public void setData(String[] labels, double[] values, int[] colors, String unit) {
        this.labels = labels;
        this.values = values;
        this.colors = colors;
        this.unit = unit;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        Context c = getContext();
        float d = getResources().getDisplayMetrics().density;
        float left = 30 * d, top = 26 * d, bottom = 30 * d;
        float width = getWidth() - left, height = getHeight() - top - bottom, baseY = top + height;

        double max = 0;
        for (double v : values) {
            max = Math.max(max, v);
        }
        max = niceMax(max);

        // grid lines and the scale on the left
        paint.setTextSize(11 * d);
        for (int i = 0; i <= 4; i++) {
            float y = baseY - height * i / 4f;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(d);
            paint.setColor(Ui.color(c, R.color.border));
            paint.setPathEffect(i == 0 ? null : new DashPathEffect(new float[]{4 * d, 4 * d}, 0));
            canvas.drawLine(left, y, left + width, y, paint);
            paint.setPathEffect(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Ui.color(c, R.color.muted));
            String n = format(max * i / 4);
            canvas.drawText(n, left - 8 * d - paint.measureText(n), y + 4 * d, paint);
        }
        if (values.length == 0) {
            return;
        }

        float slot = width / values.length;
        float barW = Math.max(12 * d, Math.min(40 * d, slot - 16 * d));
        for (int i = 0; i < values.length; i++) {
            float h = (float) (values[i] / max * height);
            float x = left + i * slot + (slot - barW) / 2;
            float y = baseY - h;
            int color = colors != null ? colors[i] : Ui.color(c, R.color.accent);
            if (h > 0) {
                paint.setShader(new LinearGradient(0, y, 0, baseY, color, blend(color, 0.45f), Shader.TileMode.CLAMP));
                canvas.drawRoundRect(new RectF(x, y, x + barW, baseY), 8 * d, 8 * d, paint);
                canvas.drawRect(x, baseY - Math.min(h, 8 * d), x + barW, baseY, paint);   // square bottom corners
                paint.setShader(null);
            }
            paint.setColor(Ui.color(c, R.color.text));
            paint.setTextSize(12 * d);
            paint.setFakeBoldText(true);
            String value = format(values[i]) + unit;
            canvas.drawText(value, x + (barW - paint.measureText(value)) / 2, y - 6 * d, paint);
            paint.setFakeBoldText(false);
            paint.setColor(Ui.color(c, R.color.muted));
            String label = labels[i];
            canvas.drawText(label, left + i * slot + (slot - paint.measureText(label)) / 2, baseY + 18 * d, paint);
        }
    }

    /** Rounds the top of the scale up to a tidy number. */
    private static double niceMax(double max) {
        if (max <= 0) {
            return 1;
        }
        double[] steps = {1, 2, 4, 5, 6, 8, 10};
        double scale = Math.pow(10, Math.floor(Math.log10(max)));
        for (double s : steps) {
            if (s * scale >= max) {
                return s * scale;
            }
        }
        return 10 * scale;
    }

    private static int blend(int color, float toWhite) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        r += (255 - r) * toWhite;
        g += (255 - g) * toWhite;
        b += (255 - b) * toWhite;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static String format(double v) {
        return v == Math.floor(v) ? String.valueOf((int) v) : String.format(java.util.Locale.ENGLISH, "%.1f", v);
    }
}
