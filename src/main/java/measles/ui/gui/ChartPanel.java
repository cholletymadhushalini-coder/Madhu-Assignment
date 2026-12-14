package measles.ui.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.JPanel;

/**
 * A small hand-drawn chart (no third-party libraries): either line series over
 * days, or labelled bars with optional error whiskers. Pure presentation.
 */
public final class ChartPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    static final Color INK = new Color(0x26, 0x32, 0x38);
    static final Color GRID = new Color(0xE3, 0xE8, 0xEC);
    static final Color[] SERIES = {new Color(0x0B, 0x6E, 0x8A), new Color(0xE0, 0x7A, 0x2E), new Color(0x6A, 0x4C, 0x93)};

    /** One named line. */
    record Series(String name, double[] values) { }

    /** One bar, with an optional interval. */
    record Bar(String label, double value, double low, double high) { }

    private String title = "";
    private String xLabel = "";
    private String yLabel = "";
    private final transient List<Series> lines = new ArrayList<>();
    private final transient List<Bar> bars = new ArrayList<>();
    private boolean percent;
    private String emptyMessage = "Press Run to see results";

    public ChartPanel() {
        setBackground(Color.WHITE);
    }

    public void showLines(String title, String xLabel, String yLabel, List<Series> data) {
        this.title = title;
        this.xLabel = xLabel;
        this.yLabel = yLabel;
        lines.clear();
        bars.clear();
        lines.addAll(data);
        repaint();
    }

    public void showBars(String title, String yLabel, List<Bar> data, boolean asPercent) {
        this.title = title;
        this.xLabel = "";
        this.yLabel = yLabel;
        this.percent = asPercent;
        lines.clear();
        bars.clear();
        bars.addAll(data);
        repaint();
    }

    public void setEmptyMessage(String text) {
        emptyMessage = text;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        int left = 70;
        int right = 24;
        int top = 46;
        int bottom = bars.isEmpty() ? 50 : 92;
        g.setColor(INK);
        g.setFont(getFont().deriveFont(Font.BOLD, 15f));
        g.drawString(title, left, 28);
        if (lines.isEmpty() && bars.isEmpty()) {
            g.setFont(getFont().deriveFont(Font.PLAIN, 14f));
            g.setColor(Color.GRAY);
            g.drawString(emptyMessage, w / 2 - 90, h / 2);
            g.dispose();
            return;
        }
        double max = 0;
        int n = 0;
        for (Series s : lines) {
            for (double v : s.values()) {
                max = Math.max(max, v);
            }
            n = Math.max(n, s.values().length);
        }
        for (Bar b : bars) {
            max = Math.max(max, Math.max(b.value(), b.high()));
        }
        max = niceMax(max);
        int pw = w - left - right;
        int ph = h - top - bottom;
        g.setFont(getFont().deriveFont(Font.PLAIN, 11f));
        FontMetrics fm = g.getFontMetrics();
        for (int i = 0; i <= 5; i++) {
            int y = top + ph - (int) (ph * i / 5.0);
            g.setColor(GRID);
            g.drawLine(left, y, left + pw, y);
            g.setColor(INK);
            double v = max * i / 5.0;
            String t = percent ? String.format(Locale.ROOT, "%.0f%%", 100 * v) : format(v);
            g.drawString(t, left - 8 - fm.stringWidth(t), y + 4);
        }
        g.drawLine(left, top + ph, left + pw, top + ph);
        if (!lines.isEmpty()) {
            drawLines(g, left, top, pw, ph, n, max, fm);
        } else {
            drawBars(g, left, top, pw, ph, max, fm);
        }
        g.setColor(INK);
        g.drawString(xLabel, left + pw / 2 - fm.stringWidth(xLabel) / 2, h - 12);
        g.rotate(-Math.PI / 2);
        g.drawString(yLabel, -(top + ph / 2 + fm.stringWidth(yLabel) / 2), 16);
        g.dispose();
    }

    private void drawLines(Graphics2D g, int left, int top, int pw, int ph, int n, double max, FontMetrics fm) {
        int step = n > 200 ? 50 : n > 80 ? 20 : 10;
        for (int d = 0; d < n; d += step) {
            int x = left + (int) ((double) pw * d / Math.max(1, n - 1));
            g.setColor(INK);
            String t = Integer.toString(d);
            g.drawString(t, x - fm.stringWidth(t) / 2, top + ph + 16);
        }
        for (int s = 0; s < lines.size(); s++) {
            double[] v = lines.get(s).values();
            g.setColor(SERIES[s % SERIES.length]);
            g.setStroke(new BasicStroke(2f));
            for (int d = 1; d < v.length; d++) {
                int x1 = left + (int) ((double) pw * (d - 1) / Math.max(1, n - 1));
                int x2 = left + (int) ((double) pw * d / Math.max(1, n - 1));
                int y1 = top + ph - (int) (ph * v[d - 1] / max);
                int y2 = top + ph - (int) (ph * v[d] / max);
                g.drawLine(x1, y1, x2, y2);
            }
            int lx = left + pw - 210;
            int ly = top + 6 + 18 * s;
            g.fillRect(lx, ly, 14, 4);
            g.setColor(INK);
            g.drawString(lines.get(s).name(), lx + 20, ly + 6);
        }
        g.setStroke(new BasicStroke(1f));
    }

    private void drawBars(Graphics2D g, int left, int top, int pw, int ph, double max, FontMetrics fm) {
        int count = bars.size();
        double slot = (double) pw / count;
        int bw = (int) (slot * 0.6);
        for (int i = 0; i < count; i++) {
            Bar b = bars.get(i);
            int x = left + (int) (slot * i + (slot - bw) / 2);
            int y = top + ph - (int) (ph * b.value() / max);
            g.setColor(SERIES[0]);
            g.fillRoundRect(x, y, bw, top + ph - y, 6, 6);
            if (b.high() > b.low()) {
                int yl = top + ph - (int) (ph * b.low() / max);
                int yh = top + ph - (int) (ph * b.high() / max);
                g.setColor(SERIES[1]);
                g.setStroke(new BasicStroke(2f));
                g.drawLine(x + bw / 2, yl, x + bw / 2, yh);
                g.drawLine(x + bw / 2 - 6, yl, x + bw / 2 + 6, yl);
                g.drawLine(x + bw / 2 - 6, yh, x + bw / 2 + 6, yh);
                g.setStroke(new BasicStroke(1f));
            }
            g.setColor(INK);
            String v = percent ? String.format(Locale.ROOT, "%.0f%%", 100 * b.value()) : format(b.value());
            g.drawString(v, x + bw / 2 - fm.stringWidth(v) / 2, y - 5);
            String[] words = b.label().replace(" UHB", "").split(" ");
            String l1 = words[0];
            String l2 = words.length > 1 ? String.join(" ", java.util.Arrays.copyOfRange(words, 1, words.length)) : "";
            g.drawString(l1, x + bw / 2 - fm.stringWidth(l1) / 2, top + ph + 16);
            g.drawString(l2, x + bw / 2 - fm.stringWidth(l2) / 2, top + ph + 30);
        }
    }

    private static double niceMax(double v) {
        if (v <= 0) {
            return 1;
        }
        double mag = Math.pow(10, Math.floor(Math.log10(v)));
        for (double m : new double[] {1, 1.2, 1.5, 2, 2.5, 3, 4, 5, 6, 8, 10}) {
            if (m * mag >= v) {
                return m * mag;
            }
        }
        return 10 * mag;
    }

    private static String format(double v) {
        return v >= 100 || v == Math.rint(v) ? String.format(Locale.ROOT, "%,.0f", v) : String.format(Locale.ROOT, "%.2f", v);
    }
}
