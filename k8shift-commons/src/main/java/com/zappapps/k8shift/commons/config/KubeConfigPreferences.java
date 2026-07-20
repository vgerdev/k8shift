package com.zappapps.k8shift.commons.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;

/**
 * Persists the last-used kubeconfig path under {@code ~/.k8shift/settings.properties}.
 */
public final class KubeConfigPreferences {

    public static final String KEY_KUBECONFIG_PATH = "kubeconfig.path";

    private static final String DIR_NAME = ".k8shift";
    private static final String FILE_NAME = "settings.properties";

    private KubeConfigPreferences() {
    }

    public static Path getSettingsFile() {
        return Path.of(System.getProperty("user.home"), DIR_NAME, FILE_NAME);
    }

    public static Optional<String> getLastKubeConfigPath() {
        Path file = getSettingsFile();
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            props.load(in);
        } catch (IOException ex) {
            return Optional.empty();
        }
        String path = props.getProperty(KEY_KUBECONFIG_PATH);
        if (path == null || path.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(path.trim());
    }

    public static void saveLastKubeConfigPath(String path) throws IOException {
        if (path == null || path.isBlank()) {
            return;
        }
        Path file = getSettingsFile();
        Files.createDirectories(file.getParent());
        Properties props = new Properties();
        if (Files.isRegularFile(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                props.load(in);
            }
        }
        props.setProperty(KEY_KUBECONFIG_PATH, path.trim());
        try (OutputStream out = Files.newOutputStream(file)) {
            props.store(out, "k8shift settings");
        }
    }

    /**
     * Best-effort save; swallows IO errors (callers may log).
     */
    public static boolean saveLastKubeConfigPathQuietly(String path) {
        try {
            saveLastKubeConfigPath(path);
            return true;
        } catch (IOException ex) {
            return false;
        }
    }
}
