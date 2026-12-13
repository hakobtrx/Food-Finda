package com.foodfinda.resources;

import javax.swing.ImageIcon;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.InputStream;
import java.net.URL;

/** Classpath access for bundled application assets. */
public final class Resources {
    private Resources() { }

    public static URL url(String path) {
        String normalized = normalize(path);
        return Resources.class.getResource(normalized);
    }

    public static InputStream open(String path) {
        String normalized = normalize(path);
        return Resources.class.getResourceAsStream(normalized);
    }

    public static ImageIcon icon(String path, int width, int height) {
        URL resource = url(path);
        if (resource == null) return null;
        try {
            BufferedImage source = ImageIO.read(resource);
            if (source == null) return null;
            BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = scaled.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(source, 0, 0, width, height, null);
            graphics.dispose();
            return new ImageIcon(scaled);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String normalize(String path) {
        if (path == null || path.isBlank()) throw new IllegalArgumentException("Resource path is required");
        return path.startsWith("/") ? path : "/" + path;
    }
}
