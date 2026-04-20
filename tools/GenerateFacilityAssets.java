import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class GenerateFacilityAssets {
    private static final Path BUILDINGS_DIR = Path.of("src/main/resources/assets/buildings");

    private GenerateFacilityAssets() {
    }

    public static void main(String[] args) throws IOException {
        Files.createDirectories(BUILDINGS_DIR);
        writeMine();
        writeFarm();
    }

    private static void writeMine() throws IOException {
        BufferedImage image = new BufferedImage(160, 118, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            configure(g);

            fill(g, polygon(18, 73, 80, 105, 143, 72, 80, 40), new Color(0, 0, 0, 42), null);
            fill(g, polygon(14, 61, 80, 95, 146, 61, 80, 28), new Color(112, 87, 59), new Color(70, 54, 38));
            fill(g, polygon(24, 60, 80, 88, 136, 60, 80, 32), new Color(94, 82, 72), new Color(57, 52, 48));
            fill(g, polygon(45, 57, 78, 73, 112, 56, 79, 41), new Color(45, 45, 45), new Color(26, 28, 29));
            fill(g, polygon(54, 56, 79, 68, 103, 56, 79, 45), new Color(29, 30, 31), null);

            drawOrePile(g, 35, 70, new Color(67, 68, 67));
            drawOrePile(g, 111, 69, new Color(73, 69, 62));
            drawMineShed(g);
            drawConveyor(g);

            g.setColor(new Color(52, 52, 48));
            g.setStroke(new BasicStroke(2.0f));
            g.drawLine(61, 42, 80, 31);
            g.drawLine(99, 42, 80, 31);
            g.drawLine(63, 43, 98, 43);
            g.setStroke(new BasicStroke(1.0f));
            g.drawLine(70, 43, 80, 31);
            g.drawLine(90, 43, 80, 31);
        } finally {
            g.dispose();
        }
        ImageIO.write(image, "png", BUILDINGS_DIR.resolve("mine.png").toFile());
    }

    private static void writeFarm() throws IOException {
        BufferedImage image = new BufferedImage(160, 118, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            configure(g);

            fill(g, polygon(18, 73, 80, 105, 143, 72, 80, 40), new Color(0, 0, 0, 34), null);
            fill(g, polygon(14, 61, 80, 95, 146, 61, 80, 28), new Color(104, 153, 65), new Color(70, 99, 48));

            fill(g, polygon(20, 60, 51, 76, 80, 60, 49, 45), new Color(186, 149, 69), new Color(112, 86, 42));
            fill(g, polygon(51, 76, 80, 92, 111, 76, 80, 60), new Color(138, 171, 67), new Color(81, 112, 48));
            fill(g, polygon(80, 60, 111, 76, 140, 60, 110, 45), new Color(196, 176, 83), new Color(120, 105, 45));

            g.setColor(new Color(229, 202, 105));
            for (int i = 0; i < 5; i++) {
                g.drawLine(27 + i * 6, 59 + i * 3, 51 + i * 6, 71 + i * 3);
            }

            g.setColor(new Color(102, 137, 55));
            for (int i = 0; i < 5; i++) {
                g.drawLine(57 + i * 6, 75 + i * 3, 82 + i * 6, 62 + i * 3);
            }

            g.setColor(new Color(225, 205, 98));
            for (int i = 0; i < 5; i++) {
                g.drawLine(88 + i * 6, 61 + i * 3, 112 + i * 6, 49 + i * 3);
            }

            drawBarn(g);
            drawSilo(g);
            drawHay(g, 105, 70);
            drawHay(g, 118, 65);
        } finally {
            g.dispose();
        }
        ImageIO.write(image, "png", BUILDINGS_DIR.resolve("farm.png").toFile());
    }

    private static void drawMineShed(Graphics2D g) {
        fill(g, polygon(90, 51, 116, 64, 136, 54, 110, 42), new Color(88, 91, 88), new Color(46, 49, 48));
        fill(g, polygon(90, 51, 116, 64, 116, 78, 90, 65), new Color(93, 84, 72), new Color(48, 43, 38));
        fill(g, polygon(116, 64, 136, 54, 136, 67, 116, 78), new Color(70, 67, 62), new Color(44, 42, 40));
        fill(g, polygon(98, 58, 109, 63, 109, 73, 98, 68), new Color(39, 45, 49), new Color(23, 26, 29));
        g.setColor(new Color(190, 150, 54));
        g.drawLine(119, 63, 133, 56);
        g.drawLine(119, 67, 133, 60);
    }

    private static void drawConveyor(Graphics2D g) {
        fill(g, polygon(69, 69, 109, 88, 117, 84, 77, 65), new Color(48, 49, 50), new Color(29, 29, 30));
        g.setColor(new Color(121, 118, 107));
        g.drawLine(75, 68, 114, 86);
        g.drawLine(70, 71, 108, 89);
    }

    private static void drawOrePile(Graphics2D g, int x, int y, Color base) {
        fill(g, polygon(x, y, x + 14, y - 8, x + 28, y, x + 14, y + 7), base, new Color(38, 38, 36));
        fill(g, polygon(x + 6, y, x + 15, y - 5, x + 22, y, x + 15, y + 4), scale(base, 1.18), null);
    }

    private static void drawBarn(Graphics2D g) {
        fill(g, polygon(42, 46, 64, 57, 85, 46, 63, 36), new Color(161, 41, 38), new Color(83, 31, 30));
        fill(g, polygon(42, 46, 64, 57, 64, 79, 42, 67), new Color(180, 55, 47), new Color(86, 35, 31));
        fill(g, polygon(64, 57, 85, 46, 85, 67, 64, 79), new Color(134, 42, 38), new Color(78, 31, 30));
        fill(g, polygon(50, 63, 58, 67, 58, 76, 50, 72), new Color(84, 51, 39), new Color(45, 31, 27));
        g.setColor(new Color(241, 230, 201));
        g.drawLine(46, 49, 61, 56);
        g.drawLine(67, 57, 82, 49);
    }

    private static void drawSilo(Graphics2D g) {
        fill(g, polygon(86, 41, 96, 46, 106, 41, 96, 36), new Color(210, 215, 203), new Color(102, 106, 100));
        fill(g, polygon(86, 41, 96, 46, 96, 67, 86, 62), new Color(190, 197, 188), new Color(96, 101, 96));
        fill(g, polygon(96, 46, 106, 41, 106, 62, 96, 67), new Color(158, 166, 160), new Color(91, 96, 92));
    }

    private static void drawHay(Graphics2D g, int x, int y) {
        fill(g, polygon(x, y, x + 8, y + 4, x + 16, y, x + 8, y - 4), new Color(218, 178, 63), new Color(132, 101, 38));
        fill(g, polygon(x, y, x + 8, y + 4, x + 8, y + 10, x, y + 6), new Color(195, 151, 54), new Color(132, 101, 38));
        fill(g, polygon(x + 8, y + 4, x + 16, y, x + 16, y + 6, x + 8, y + 10), new Color(173, 130, 48), new Color(132, 101, 38));
    }

    private static void configure(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setStroke(new BasicStroke(1.0f));
    }

    private static Polygon polygon(int... points) {
        Polygon polygon = new Polygon();
        for (int i = 0; i < points.length; i += 2) {
            polygon.addPoint(points[i], points[i + 1]);
        }
        return polygon;
    }

    private static void fill(Graphics2D g, Polygon polygon, Color fill, Color stroke) {
        g.setColor(fill);
        g.fillPolygon(polygon);
        if (stroke != null) {
            g.setColor(stroke);
            g.drawPolygon(polygon);
        }
    }

    private static Color scale(Color color, double factor) {
        return new Color(
                clamp((int) Math.round(color.getRed() * factor)),
                clamp((int) Math.round(color.getGreen() * factor)),
                clamp((int) Math.round(color.getBlue() * factor)),
                color.getAlpha());
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }
}
