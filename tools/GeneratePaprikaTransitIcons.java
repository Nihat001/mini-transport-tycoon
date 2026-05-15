import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/**
 * Generates the official Paprika Transit app PNG icons.
 *
 * <p>The mark is intentionally simple at small sizes: red paprika body,
 * green stem, cream route stripe, and dark outline.</p>
 */
public final class GeneratePaprikaTransitIcons {
    private static final int[] ICON_SIZES = {16, 32, 64, 128, 256};
    private static final Path OUTPUT_DIR = Path.of("src", "main", "resources", "icons");

    private GeneratePaprikaTransitIcons() {
    }

    public static void main(String[] args) throws IOException {
        Files.createDirectories(OUTPUT_DIR);
        for (int size : ICON_SIZES) {
            BufferedImage image = renderIcon(size);
            Path output = OUTPUT_DIR.resolve("paprika-transit-" + size + ".png");
            ImageIO.write(image, "png", output.toFile());
            System.out.println("Wrote " + output.toAbsolutePath());
        }
    }

    private static BufferedImage renderIcon(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            double s = size / 128.0;
            drawStem(graphics, s);
            drawPepper(graphics, s);
            drawRoad(graphics, s, size);
            if (size >= 48) {
                drawHighlight(graphics, s);
            }
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private static void drawStem(Graphics2D graphics, double s) {
        Shape stem = new RoundRectangle2D.Double(55 * s, 9 * s, 19 * s, 28 * s, 9 * s, 9 * s);
        graphics.setColor(new Color(31, 54, 31, 255));
        graphics.setStroke(new BasicStroke((float) (6 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        graphics.draw(stem);
        graphics.setColor(new Color(90, 138, 68, 255));
        graphics.fill(stem);
    }

    private static void drawPepper(Graphics2D graphics, double s) {
        Path2D pepper = new Path2D.Double();
        pepper.moveTo(64 * s, 27 * s);
        pepper.curveTo(91 * s, 27 * s, 104 * s, 50 * s, 97 * s, 78 * s);
        pepper.curveTo(92 * s, 103 * s, 75 * s, 116 * s, 58 * s, 111 * s);
        pepper.curveTo(38 * s, 105 * s, 27 * s, 85 * s, 29 * s, 61 * s);
        pepper.curveTo(31 * s, 40 * s, 45 * s, 28 * s, 64 * s, 27 * s);
        pepper.closePath();

        graphics.setColor(new Color(31, 23, 20, 255));
        graphics.setStroke(new BasicStroke((float) (7 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        graphics.draw(pepper);
        graphics.setColor(new Color(179, 54, 42, 255));
        graphics.fill(pepper);

        Shape innerLobe = new Ellipse2D.Double(43 * s, 34 * s, 34 * s, 69 * s);
        graphics.setColor(new Color(216, 79, 58, 230));
        graphics.fill(innerLobe);
    }

    private static void drawRoad(Graphics2D graphics, double s, int size) {
        Shape route = new QuadCurve2D.Double(29 * s, 75 * s, 56 * s, 53 * s, 94 * s, 67 * s);

        graphics.setColor(new Color(245, 225, 184, 255));
        graphics.setStroke(new BasicStroke((float) (Math.max(2.5, 13 * s)), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        graphics.draw(route);

        graphics.setColor(new Color(87, 49, 42, 210));
        graphics.setStroke(new BasicStroke((float) (Math.max(0.75, 2.2 * s)), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (size >= 32) {
            graphics.draw(route);
        }
    }

    private static void drawHighlight(Graphics2D graphics, double s) {
        graphics.setColor(new Color(238, 128, 91, 135));
        graphics.setStroke(new BasicStroke((float) (5 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        graphics.draw(new QuadCurve2D.Double(53 * s, 39 * s, 47 * s, 61 * s, 50 * s, 88 * s));
    }
}
