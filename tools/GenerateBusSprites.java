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

public final class GenerateBusSprites {
    private static final int CANVAS_WIDTH = 48;
    private static final int CANVAS_HEIGHT = 40;
    private static final int FRAME_COUNT = 16;

    private GenerateBusSprites() {
    }

    public static void main(String[] args) throws IOException {
        Path truckDir = Path.of("src/main/resources/assets/vehicles/Civilian/Red/Truck 1");
        Path busDir = Path.of("src/main/resources/assets/vehicles/Civilian/Red/Bus 1");
        Files.createDirectories(busDir);

        Palette palette = sampleTruckPalette(truckDir);
        for (int frame = 0; frame < FRAME_COUNT; frame++) {
            BufferedImage image = new BufferedImage(CANVAS_WIDTH, CANVAS_HEIGHT, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
                drawBus(g, frame, palette);
            } finally {
                g.dispose();
            }
            ImageIO.write(image, "png", busDir.resolve(String.format("busRed1_%03d.png", frame)).toFile());
        }
    }

    private static Palette sampleTruckPalette(Path truckDir) throws IOException {
        long redR = 0;
        long redG = 0;
        long redB = 0;
        int redCount = 0;

        for (int frame = 0; frame < FRAME_COUNT; frame++) {
            BufferedImage image = ImageIO.read(truckDir.resolve(String.format("carRed6_%03d.png", frame)).toFile());
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int argb = image.getRGB(x, y);
                    int alpha = (argb >>> 24) & 0xff;
                    int r = (argb >>> 16) & 0xff;
                    int g = (argb >>> 8) & 0xff;
                    int b = argb & 0xff;
                    if (alpha > 180 && r > 90 && r > g + 35 && r > b + 35) {
                        redR += r;
                        redG += g;
                        redB += b;
                        redCount++;
                    }
                }
            }
        }

        Color base = redCount == 0 ? new Color(173, 41, 45) : new Color(
                clamp((int) (redR / redCount)),
                clamp((int) (redG / redCount)),
                clamp((int) (redB / redCount)));

        return new Palette(
                base,
                scale(base, 1.18),
                scale(base, 0.72),
                scale(base, 0.48),
                new Color(42, 55, 64),
                new Color(111, 138, 145),
                new Color(28, 30, 33),
                new Color(112, 111, 107));
    }

    private static void drawBus(Graphics2D g, int frame, Palette palette) {
        double angle = Math.toRadians(225.0 + frame * 22.5);
        double ux = Math.cos(angle);
        double uy = Math.sin(angle) * 0.55;
        double uLen = Math.hypot(ux, uy);
        ux /= uLen;
        uy /= uLen;

        double vx = -Math.sin(angle);
        double vy = Math.cos(angle) * 0.55;
        double vLen = Math.hypot(vx, vy);
        vx /= vLen;
        vy /= vLen;

        double cx = CANVAS_WIDTH / 2.0;
        double cy = 27.0;
        double length = 31.0;
        double width = 12.5;
        double height = 9.0;

        Point p0 = point(cx - ux * length / 2 - vx * width / 2, cy - uy * length / 2 - vy * width / 2);
        Point p1 = point(cx + ux * length / 2 - vx * width / 2, cy + uy * length / 2 - vy * width / 2);
        Point p2 = point(cx + ux * length / 2 + vx * width / 2, cy + uy * length / 2 + vy * width / 2);
        Point p3 = point(cx - ux * length / 2 + vx * width / 2, cy - uy * length / 2 + vy * width / 2);
        Point t0 = p0.up(height);
        Point t1 = p1.up(height);
        Point t2 = p2.up(height);
        Point t3 = p3.up(height);

        g.setColor(new Color(0, 0, 0, 62));
        g.fillPolygon(poly(p0.shift(-1, 2), p1.shift(0, 2), p2.shift(1, 2), p3.shift(0, 2)));

        boolean sideAFront = averageY(p0, p1, t1, t0) >= averageY(p3, p2, t2, t3);
        if (sideAFront) {
            drawFace(g, poly(p3, p2, t2, t3), palette.darkRed, palette.outline);
            drawFace(g, poly(p0, p1, t1, t0), palette.baseRed, palette.outline);
            drawWindows(g, p0, p1, t1, t0, ux, uy, palette, true);
            drawDoor(g, p0, p1, t1, t0, palette, true);
        } else {
            drawFace(g, poly(p0, p1, t1, t0), palette.darkRed, palette.outline);
            drawFace(g, poly(p3, p2, t2, t3), palette.baseRed, palette.outline);
            drawWindows(g, p3, p2, t2, t3, ux, uy, palette, false);
            drawDoor(g, p3, p2, t2, t3, palette, false);
        }

        drawFace(g, poly(t0, t1, t2, t3), palette.lightRed, palette.outline);

        drawEnd(g, p1, p2, t2, t1, palette, ux > 0.0);
        drawEnd(g, p3, p0, t0, t3, palette, ux <= 0.0);
        drawWheels(g, p0, p1, p2, p3, palette);
        drawHighlights(g, t0, t1, t2, t3, palette);
    }

    private static void drawFace(Graphics2D g, Polygon polygon, Color fill, Color outline) {
        g.setColor(fill);
        g.fillPolygon(polygon);
        g.setColor(outline);
        g.drawPolygon(polygon);
    }

    private static void drawWindows(Graphics2D g, Point bottomA, Point bottomB, Point topB, Point topA,
                                    double ux, double uy, Palette palette, boolean reverse) {
        Point windowBaseA = lerp(bottomA, topA, 0.55);
        Point windowBaseB = lerp(bottomB, topB, 0.55);
        Point windowTopA = lerp(bottomA, topA, 0.86);
        Point windowTopB = lerp(bottomB, topB, 0.86);

        int panels = 4;
        for (int i = 0; i < panels; i++) {
            double a = 0.12 + i * 0.19;
            double b = a + 0.13;
            if (reverse) {
                a = 1.0 - b;
                b = a + 0.13;
            }
            Point wa = lerp(windowBaseA, windowBaseB, a).shift(-uy * 0.45, ux * 0.25);
            Point wb = lerp(windowBaseA, windowBaseB, b).shift(-uy * 0.45, ux * 0.25);
            Point wtB = lerp(windowTopA, windowTopB, b).shift(-uy * 0.25, ux * 0.15);
            Point wtA = lerp(windowTopA, windowTopB, a).shift(-uy * 0.25, ux * 0.15);

            g.setColor(palette.windowDark);
            g.fillPolygon(poly(wa, wb, wtB, wtA));
            g.setColor(palette.windowLight);
            g.drawLine(wtA.x, wtA.y, wtB.x, wtB.y);
        }
    }

    private static void drawDoor(Graphics2D g, Point bottomA, Point bottomB, Point topB, Point topA,
                                 Palette palette, boolean nearFront) {
        double start = nearFront ? 0.70 : 0.17;
        double end = start + 0.12;
        Point da = lerp(bottomA, bottomB, start);
        Point db = lerp(bottomA, bottomB, end);
        Point dtb = lerp(lerp(bottomA, topA, 0.78), lerp(bottomB, topB, 0.78), end);
        Point dta = lerp(lerp(bottomA, topA, 0.78), lerp(bottomB, topB, 0.78), start);

        g.setColor(palette.deepRed);
        g.drawPolygon(poly(da, db, dtb, dta));
        Point midBottom = lerp(da, db, 0.5);
        Point midTop = lerp(dta, dtb, 0.5);
        g.drawLine(midBottom.x, midBottom.y, midTop.x, midTop.y);
    }

    private static void drawEnd(Graphics2D g, Point bottomA, Point bottomB, Point topB, Point topA,
                                Palette palette, boolean windshield) {
        Polygon end = poly(bottomA, bottomB, topB, topA);
        g.setColor(palette.darkRed);
        g.fillPolygon(end);
        g.setColor(palette.outline);
        g.drawPolygon(end);

        Point wa = lerp(bottomA, topA, 0.54);
        Point wb = lerp(bottomB, topB, 0.54);
        Point wtB = lerp(bottomB, topB, 0.86);
        Point wtA = lerp(bottomA, topA, 0.86);
        g.setColor(windshield ? palette.windowLight : palette.windowDark);
        g.fillPolygon(poly(lerp(wa, wb, 0.18), lerp(wa, wb, 0.82), lerp(wtA, wtB, 0.78), lerp(wtA, wtB, 0.22)));
    }

    private static void drawWheels(Graphics2D g, Point p0, Point p1, Point p2, Point p3, Palette palette) {
        drawWheel(g, lerp(p0, p1, 0.25), palette);
        drawWheel(g, lerp(p0, p1, 0.78), palette);
        drawWheel(g, lerp(p3, p2, 0.25), palette);
        drawWheel(g, lerp(p3, p2, 0.78), palette);
    }

    private static void drawWheel(Graphics2D g, Point p, Palette palette) {
        g.setColor(palette.tire);
        g.fillOval(p.x - 2, p.y - 3, 5, 5);
        g.setColor(palette.hub);
        g.fillOval(p.x - 1, p.y - 2, 2, 2);
    }

    private static void drawHighlights(Graphics2D g, Point t0, Point t1, Point t2, Point t3, Palette palette) {
        g.setColor(new Color(255, 205, 190, 118));
        g.setStroke(new BasicStroke(1.0f));
        Point a = lerp(t0, t1, 0.20);
        Point b = lerp(t0, t1, 0.78);
        g.drawLine(a.x, a.y, b.x, b.y);
        Point c = lerp(t3, t2, 0.18);
        Point d = lerp(t3, t2, 0.72);
        g.drawLine(c.x, c.y, d.x, d.y);
        g.setColor(palette.outline);
    }

    private static double averageY(Point... points) {
        double sum = 0.0;
        for (Point point : points) {
            sum += point.y;
        }
        return sum / points.length;
    }

    private static Point point(double x, double y) {
        return new Point((int) Math.round(x), (int) Math.round(y));
    }

    private static Polygon poly(Point... points) {
        Polygon polygon = new Polygon();
        for (Point point : points) {
            polygon.addPoint(point.x, point.y);
        }
        return polygon;
    }

    private static Point lerp(Point a, Point b, double t) {
        return point(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t);
    }

    private static Color scale(Color color, double scale) {
        return new Color(
                clamp((int) Math.round(color.getRed() * scale)),
                clamp((int) Math.round(color.getGreen() * scale)),
                clamp((int) Math.round(color.getBlue() * scale)));
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private record Palette(
            Color baseRed,
            Color lightRed,
            Color darkRed,
            Color deepRed,
            Color windowDark,
            Color windowLight,
            Color tire,
            Color hub) {
        private static final Color outline = new Color(33, 26, 28, 190);
    }

    private record Point(int x, int y) {
        Point up(double amount) {
            return new Point(x, (int) Math.round(y - amount));
        }

        Point shift(double dx, double dy) {
            return new Point((int) Math.round(x + dx), (int) Math.round(y + dy));
        }
    }
}
