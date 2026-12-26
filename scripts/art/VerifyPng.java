import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;

/** Compare artwork after lossless palette or compression changes, using the build JDK. */
final class VerifyPng {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        ImageIO.setUseCache(false);
        var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        String line;
        while ((line = input.readLine()) != null && !line.isEmpty()) {
            String[] pair = line.split("\\t", 2);
            byte[] rendered = Base64.getDecoder().decode(pair[1]);
            var expected = ImageIO.read(new ByteArrayInputStream(rendered));
            var existing = ImageIO.read(root.resolve(pair[0]).toFile());
            if (!samePixels(expected, existing)) System.out.println("Changed " + pair[0]);
        }
    }

    private static boolean samePixels(BufferedImage expected, BufferedImage existing) {
        if (existing == null || expected.getWidth() != existing.getWidth()
                || expected.getHeight() != existing.getHeight()) return false;
        for (int y = 0; y < expected.getHeight(); y++) {
            for (int x = 0; x < expected.getWidth(); x++) {
                if (expected.getRGB(x, y) != existing.getRGB(x, y)) return false;
            }
        }
        return true;
    }
}
