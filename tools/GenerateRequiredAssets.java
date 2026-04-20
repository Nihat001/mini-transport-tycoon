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

public final class GenerateRequiredAssets {
    private static final Path ASSET_ROOT = Path.of("src/main/resources/assets");

    private GenerateRequiredAssets() {
    }

    public static void main(String[] args) throws IOException {
        Files.createDirectories(ASSET_ROOT.resolve("vehicles"));
        Files.createDirectories(ASSET_ROOT.resolve("buildings"));
        Files.createDirectories(ASSET_ROOT.resolve("stops"));

        copyBusDefaultSprite();
        writeGarage();
        writePassengerStop();
        writeCargoStop();
    }

    private static void copyBusDefaultSprite() throws IOException {
        BufferedImage source = ImageIO.read(ASSET_ROOT.resolve("vehicles/Civilian/Red/Bus 1/busRed1_000.png").toFile());
        ImageIO.write(source, "png", ASSET_ROOT.resolve("vehicles/bus.png").toFile());
    }

    private static void writeGarage() throws IOException {
        BufferedImage image = new BufferedImage(100, 86, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            configure(g);

            fill(g, polygon(21, 63, 51, 75, 84, 59, 52, 48), new Color(0, 0, 0, 42), null);
            fill(g, polygon(16, 60, 50, 76, 87, 56, 52, 42), new Color(91, 91, 87), new Color(46, 49, 48, 160));

            Polygon leftWall = polygon(18, 42, 51, 58, 51, 74, 18, 58);
            Polygon rightWall = polygon(51, 58, 86, 40, 86, 55, 51, 74);
            Polygon roof = polygon(18, 42, 52, 25, 86, 40, 51, 58);

            fill(g, leftWall, new Color(188, 193, 184), new Color(74, 80, 76));
            fill(g, rightWall, new Color(154, 161, 154), new Color(74, 80, 76));
            fill(g, roof, new Color(210, 215, 203), new Color(95, 101, 96));
            fill(g, polygon(29, 42, 52, 31, 75, 41, 51, 52), new Color(178, 184, 174), new Color(120, 126, 119, 150));

            fill(g, polygon(30, 48, 47, 56, 47, 70, 30, 62), new Color(74, 86, 92), new Color(36, 42, 45));
            g.setColor(new Color(124, 138, 143));
            g.setStroke(new BasicStroke(1.0f));
            g.drawLine(32, 53, 45, 59);
            g.drawLine(32, 58, 45, 64);

            fill(g, polygon(60, 56, 77, 47, 77, 58, 60, 67), new Color(91, 104, 109), new Color(38, 45, 48));
            g.setColor(new Color(224, 172, 64));
            g.drawLine(61, 57, 76, 49);
            g.drawLine(61, 61, 76, 53);

            fill(g, polygon(40, 39, 55, 32, 67, 37, 52, 45), new Color(183, 55, 50), new Color(92, 35, 34));
            g.setColor(new Color(255, 225, 116));
            g.drawLine(46, 39, 57, 34);
            g.drawLine(50, 42, 61, 36);

            g.setColor(new Color(244, 245, 232, 120));
            g.drawLine(23, 42, 52, 28);
        } finally {
            g.dispose();
        }
        ImageIO.write(image, "png", ASSET_ROOT.resolve("buildings/garage.png").toFile());
    }

    private static void writePassengerStop() throws IOException {
        BufferedImage image = new BufferedImage(48, 44, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            configure(g);
            fill(g, polygon(8, 31, 24, 39, 41, 30, 24, 23), new Color(0, 0, 0, 38), null);
            fill(g, polygon(10, 28, 24, 35, 39, 27, 24, 20), new Color(94, 103, 105), new Color(48, 55, 55, 150));
            fill(g, polygon(14, 23, 25, 18, 36, 23, 25, 29), new Color(55, 122, 178), new Color(31, 73, 111));
            fill(g, polygon(14, 23, 25, 29, 25, 35, 14, 29), new Color(70, 141, 199), new Color(31, 73, 111));
            fill(g, polygon(25, 29, 36, 23, 36, 29, 25, 35), new Color(38, 93, 145), new Color(31, 73, 111));

            g.setColor(new Color(230, 242, 246));
            g.drawLine(17, 25, 24, 29);
            g.drawLine(27, 28, 33, 25);
            g.setColor(new Color(35, 43, 50));
            g.drawLine(18, 30, 18, 35);
            g.drawLine(33, 27, 33, 32);

            g.setColor(new Color(230, 242, 246));
            g.fillOval(15, 15, 7, 7);
            g.setColor(new Color(42, 89, 132));
            g.drawOval(15, 15, 7, 7);
            g.drawLine(19, 22, 19, 29);
        } finally {
            g.dispose();
        }
        ImageIO.write(image, "png", ASSET_ROOT.resolve("stops/passenger_stop.png").toFile());
    }

    private static void writeCargoStop() throws IOException {
        BufferedImage image = new BufferedImage(48, 44, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            configure(g);
            fill(g, polygon(7, 32, 24, 40, 42, 30, 24, 22), new Color(0, 0, 0, 42), null);
            fill(g, polygon(9, 29, 24, 36, 40, 28, 24, 21), new Color(104, 96, 82), new Color(52, 47, 41, 160));

            drawCrate(g, 15, 21, new Color(181, 119, 49), new Color(104, 69, 34));
            drawCrate(g, 25, 20, new Color(214, 154, 67), new Color(112, 75, 37));
            drawCrate(g, 22, 13, new Color(190, 128, 53), new Color(104, 69, 34));

            g.setColor(new Color(58, 58, 54));
            g.drawLine(35, 14, 35, 31);
            fill(g, polygon(35, 14, 43, 18, 35, 22), new Color(224, 171, 55), new Color(88, 73, 45));
        } finally {
            g.dispose();
        }
        ImageIO.write(image, "png", ASSET_ROOT.resolve("stops/cargo_stop.png").toFile());
    }

    private static void drawCrate(Graphics2D g, int x, int y, Color face, Color edge) {
        fill(g, polygon(x, y + 8, x + 8, y + 12, x + 16, y + 8, x + 8, y + 4), face, edge);
        fill(g, polygon(x, y + 8, x + 8, y + 12, x + 8, y + 20, x, y + 15), scale(face, 0.86), edge);
        fill(g, polygon(x + 8, y + 12, x + 16, y + 8, x + 16, y + 15, x + 8, y + 20), scale(face, 0.72), edge);
        g.setColor(new Color(102, 72, 39, 150));
        g.drawLine(x + 4, y + 10, x + 12, y + 7);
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
