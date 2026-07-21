package com.zappapps.k8shift.commons.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.Properties;

/**
 * Remembers whether a cluster needs an interactive OAuth token prompt.
 * <p>
 * Identity is the kubeconfig API server URL (master URL). On first encounter the UI
 * prompts once; empty token means "no OAuth needed" (e.g. DigitalOcean), a non-empty
 * token means "always prompt" (e.g. AWS EKS). Preferences are stored under
 * {@code ~/.k8shift/cluster-auth.properties}.
 */
public final class ClusterAuthPreferences {

    private static final String DIR_NAME = ".k8shift";
    private static final String FILE_NAME = "cluster-auth.properties";

    /** Property prefix: {@code oauth.required.<sha256(server)> = true|false} */
    private static final String KEY_REQUIRED_PREFIX = "oauth.required.";

    /** Optional human-readable server for debugging: {@code oauth.server.<sha256> = url} */
    private static final String KEY_SERVER_PREFIX = "oauth.server.";

    private ClusterAuthPreferences() {
    }

    public static Path getPreferencesFile() {
        return Path.of(System.getProperty("user.home"), DIR_NAME, FILE_NAME);
    }

    /**
     * @return empty if this cluster has never been classified; otherwise whether an OAuth
     *         prompt is required on connect
     */
    public static Optional<Boolean> getOauthPromptRequired(String serverUrl) {
        String id = clusterId(serverUrl);
        if (id == null) {
            return Optional.empty();
        }
        Properties props = load();
        String value = props.getProperty(KEY_REQUIRED_PREFIX + id);
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(Boolean.parseBoolean(value.trim()));
    }

    /**
     * Records whether future connects to this cluster should prompt for an OAuth token.
     */
    public static void saveOauthPromptRequired(String serverUrl, boolean oauthPromptRequired)
            throws IOException {
        String id = clusterId(serverUrl);
        if (id == null) {
            return;
        }
        Path file = getPreferencesFile();
        Files.createDirectories(file.getParent());
        Properties props = load();
        props.setProperty(KEY_REQUIRED_PREFIX + id, Boolean.toString(oauthPromptRequired));
        String normalized = normalizeServerUrl(serverUrl);
        if (normalized != null) {
            props.setProperty(KEY_SERVER_PREFIX + id, normalized);
        }
        try (OutputStream out = Files.newOutputStream(file)) {
            props.store(out, "k8shift cluster auth (oauth prompt per API server URL)");
        }
    }

    public static boolean saveOauthPromptRequiredQuietly(String serverUrl, boolean oauthPromptRequired) {
        try {
            saveOauthPromptRequired(serverUrl, oauthPromptRequired);
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

    /**
     * Stable id for property keys: SHA-256 hex of the normalized server URL.
     */
    public static String clusterId(String serverUrl) {
        String normalized = normalizeServerUrl(serverUrl);
        if (normalized == null) {
            return null;
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(normalized.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            // SHA-256 is required by the JRE; fall back to a sanitized form
            return Integer.toHexString(normalized.hashCode());
        }
    }

    /**
     * Normalizes API server URL for identity comparison (trim, strip trailing slash).
     */
    public static String normalizeServerUrl(String serverUrl) {
        if (serverUrl == null || serverUrl.isBlank()) {
            return null;
        }
        String s = serverUrl.trim();
        while (s.endsWith("/") && s.length() > 1) {
            s = s.substring(0, s.length() - 1);
        }
        return s.isEmpty() ? null : s;
    }

    private static Properties load() {
        Properties props = new Properties();
        Path file = getPreferencesFile();
        if (!Files.isRegularFile(file)) {
            return props;
        }
        try (InputStream in = Files.newInputStream(file)) {
            props.load(in);
        } catch (IOException ignored) {
            // treat as empty
        }
        return props;
    }
}
