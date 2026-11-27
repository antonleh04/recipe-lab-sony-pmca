package com.voxivoid.recipelab;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Renders a ColorChecker-like chart and a grey ramp through each film look (the app's own curve and matrix). */
public class LookPreview {
    static final int[][] CHART = {
        {115,82,68},{194,150,130},{98,122,157},{87,108,67},{133,128,177},{103,189,170},
        {214,126,44},{80,91,166},{193,90,99},{94,60,108},{157,188,64},{224,163,46},
        {56,61,150},{70,148,73},{175,54,60},{231,199,31},{187,86,149},{8,133,161},
        {243,243,242},{200,200,200},{160,160,160},{122,122,121},{85,85,85},{52,52,52}};
    static double lin(int v) { double c = v / 255.0; return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4); }

    static double table(int[] g, double r) {
        double x = r * IspProfiles.GREY_KNOT / 0.18; int[] k = IspProfiles.KNOTS;
        if (x <= k[0]) return g[0] * Math.max(0, x) / k[0];
        for (int i = 1; i < 96; i++) if (x <= k[i]) return g[i - 1] + (g[i] - g[i - 1]) * (x - k[i - 1]) / (k[i] - k[i - 1]);
        return g[95];
    }

    static int[] render(IspProfiles.Look l, double[] rgb) {
        int[] g = IspProfiles.gamma(l); int[] q = IspProfiles.matrixQ14(l);
        int[] out = new int[3];
        for (int i = 0; i < 3; i++) {
            double v = 0; for (int j = 0; j < 3; j++) v += q[i * 3 + j] / 16384.0 * rgb[j];
            out[i] = (int) Math.max(0, Math.min(255, Math.round(table(g, Math.max(0, v)) / 1023.0 * 255)));
        }
        return out;
    }

    public static void main(String[] a) throws Exception {
        int n = IspProfiles.FILMS.length + 1, cell = 40, ramp = 26, w = 6 * cell + 16, h = 4 * cell + ramp + 22;
        int cols = 4, rows = (n + cols - 1) / cols;
        BufferedImage img = new BufferedImage(cols * w, rows * h, BufferedImage.TYPE_INT_RGB);
        Graphics2D gr = img.createGraphics();
        gr.setColor(new Color(30, 30, 30)); gr.fillRect(0, 0, img.getWidth(), img.getHeight());
        gr.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        for (int t = 0; t < n; t++) {
            IspProfiles.Look l = t == 0 ? new IspProfiles.Look(IspProfiles.STILL, IspProfiles.CAMERA)
                    : new IspProfiles.Look(IspProfiles.FILM + t - 1, IspProfiles.FILM_COLOR + t - 1);
            String name = t == 0 ? "Camera (Still)" : IspProfiles.FILMS[t - 1].label;
            int ox = (t % cols) * w + 8, oy = (t / cols) * h + 18;
            gr.setColor(Color.WHITE); gr.drawString(name, ox, oy - 4);
            for (int p = 0; p < 24; p++) {
                double[] rgb = { lin(CHART[p][0]), lin(CHART[p][1]), lin(CHART[p][2]) };
                int[] c = render(l, rgb);
                gr.setColor(new Color(c[0], c[1], c[2])); gr.fillRect(ox + (p % 6) * cell, oy + (p / 6) * cell, cell - 2, cell - 2);
            }
            for (int x = 0; x < 6 * cell; x++) {                    // -6 .. +5 stops around 18% grey
                double r = 0.18 * Math.pow(2, -6 + 11.0 * x / (6 * cell));
                int[] c = render(l, new double[] { r, r, r });
                gr.setColor(new Color(c[0], c[1], c[2])); gr.drawLine(ox + x, oy + 4 * cell + 2, ox + x, oy + 4 * cell + ramp);
            }
        }
        ImageIO.write(img, "png", new File(a[0]));
    }
}
