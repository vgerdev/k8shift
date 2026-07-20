package com.zappapps.k8shift.logic.k8s;

import com.zappapps.k8shift.commons.config.KubeConfigPreferences;
import lombok.extern.log4j.Log4j2;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Resolves which kubeconfig file to use, without requiring a live cluster.
 * <p>
 * Order:
 * <ol>
 *   <li>Explicit path argument (if readable)</li>
 *   <li>Last path saved in {@link KubeConfigPreferences}</li>
 *   <li>{@code KUBECONFIG} env (first entry if path-separated)</li>
 *   <li>{@code ~/.kube/config}</li>
 * </ol>
 * When none are found, the UI should prompt the user to pick a file
 * (common for Cygwin kubectl layouts).
 */
@Log4j2
public final class KubeConfigResolver {

    private KubeConfigResolver() {
    }

    /**
     * Finds a usable kubeconfig path, or empty if the user must choose one.
     */
    public static Optional<Path> resolve() {
        return resolve(null);
    }

    public static Optional<Path> resolve(String preferredPath) {
        for (Path candidate : candidates(preferredPath)) {
            if (isReadableConfig(candidate)) {
                log.debug("Resolved kubeconfig: {}", candidate.toAbsolutePath());
                return Optional.of(candidate.toAbsolutePath().normalize());
            }
        }
        log.info("No kubeconfig found at default locations; user selection required");
        return Optional.empty();
    }

    /**
     * Suggested starting directories for a file picker (Windows + Cygwin-friendly).
     */
    public static List<Path> suggestedBrowseDirectories() {
        Set<Path> dirs = new LinkedHashSet<>();
        addParentIfExists(dirs, KubeConfigPreferences.getLastKubeConfigPath().orElse(null));
        addParentIfExists(dirs, firstKubeConfigEnvEntry());
        Path homeKube = Path.of(System.getProperty("user.home"), ".kube");
        if (Files.isDirectory(homeKube)) {
            dirs.add(homeKube);
        }
        // Common Cygwin installs on Windows
        for (String root : List.of("C:\\cygwin64", "C:\\cygwin", "C:\\tools\\cygwin")) {
            Path homeRoot = Path.of(root, "home");
            if (Files.isDirectory(homeRoot)) {
                dirs.add(homeRoot);
                try (var stream = Files.list(homeRoot)) {
                    stream.filter(Files::isDirectory)
                            .map(p -> p.resolve(".kube"))
                            .filter(Files::isDirectory)
                            .forEach(dirs::add);
                } catch (Exception ignored) {
                    // best-effort
                }
            }
        }
        Path userHome = Path.of(System.getProperty("user.home"));
        if (Files.isDirectory(userHome)) {
            dirs.add(userHome);
        }
        return new ArrayList<>(dirs);
    }

    public static boolean isReadableConfig(Path path) {
        return path != null && Files.isRegularFile(path) && Files.isReadable(path);
    }

    public static boolean isReadableConfig(String path) {
        if (path == null || path.isBlank()) {
            return false;
        }
        return isReadableConfig(Path.of(path.trim()));
    }

    private static List<Path> candidates(String preferredPath) {
        List<Path> list = new ArrayList<>();
        if (preferredPath != null && !preferredPath.isBlank()) {
            list.add(Path.of(preferredPath.trim()));
        }
        KubeConfigPreferences.getLastKubeConfigPath()
                .ifPresent(p -> list.add(Path.of(p)));
        String envEntry = firstKubeConfigEnvEntry();
        if (envEntry != null) {
            list.add(Path.of(envEntry));
        }
        list.add(Path.of(System.getProperty("user.home"), ".kube", "config"));
        return list;
    }

    private static String firstKubeConfigEnvEntry() {
        String env = System.getenv("KUBECONFIG");
        if (env == null || env.isBlank()) {
            return null;
        }
        // Windows uses ';', Unix ':' — split on both
        String[] parts = env.split("[;:]");
        for (String part : parts) {
            if (part != null && !part.isBlank()) {
                return part.trim();
            }
        }
        return null;
    }

    private static void addParentIfExists(Set<Path> dirs, String pathStr) {
        if (pathStr == null || pathStr.isBlank()) {
            return;
        }
        try {
            Path p = Path.of(pathStr.trim());
            Path parent = Files.isDirectory(p) ? p : p.getParent();
            if (parent != null && Files.isDirectory(parent)) {
                dirs.add(parent);
            }
        } catch (Exception ignored) {
            // ignore invalid paths
        }
    }
}
