package com.foodfinda.resources;

import javax.swing.ImageIcon;
import java.awt.Image;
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
        Image image = new ImageIcon(resource).getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH);
        return new ImageIcon(image);
    }

    private static String normalize(String path) {
        if (path == null || path.isBlank()) throw new IllegalArgumentException("Resource path is required");
        return path.startsWith("/") ? path : "/" + path;
    }
}
