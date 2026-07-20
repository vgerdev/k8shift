package com.zappapps.k8shift.ui.dialog;

import com.zappapps.k8shift.logic.k8s.KubeConfigResolver;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.MessageBox;
import org.eclipse.swt.widgets.Shell;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * SWT file picker for selecting a kubeconfig (e.g. Cygwin {@code ~/.kube/config}).
 */
public final class KubeConfigFileDialog {

    private KubeConfigFileDialog() {
    }

    /**
     * Opens a file dialog to choose a kubeconfig.
     *
     * @param shell       parent shell
     * @param currentPath optional current path (filter path / filename seed)
     * @return absolute path if the user selected a file; empty if cancelled
     */
    public static Optional<String> open(Shell shell, String currentPath) {
        FileDialog dialog = new FileDialog(shell, SWT.OPEN);
        dialog.setText("Select kubeconfig file");
        dialog.setFilterNames(new String[]{
                "Kubeconfig (config; *.yaml; *.yml)",
                "All files (*.*)"
        });
        dialog.setFilterExtensions(new String[]{
                "config;*.yaml;*.yml;*.conf",
                "*.*"
        });

        seedDialogPath(dialog, currentPath);

        String selected = dialog.open();
        if (selected == null || selected.isBlank()) {
            return Optional.empty();
        }
        Path path = Path.of(selected).toAbsolutePath().normalize();
        if (!Files.isRegularFile(path)) {
            MessageBox box = new MessageBox(shell, SWT.ICON_ERROR | SWT.OK);
            box.setText("Invalid kubeconfig");
            box.setMessage("The selected path is not a readable file:\n" + path);
            box.open();
            return Optional.empty();
        }
        return Optional.of(path.toString());
    }

    /**
     * Prompt explaining why a kubeconfig is needed, then open the file dialog.
     */
    public static Optional<String> promptRequired(Shell shell, String reason) {
        MessageBox box = new MessageBox(shell, SWT.ICON_INFORMATION | SWT.OK | SWT.CANCEL);
        box.setText("Kubeconfig required");
        StringBuilder msg = new StringBuilder();
        if (reason != null && !reason.isBlank()) {
            msg.append(reason).append("\n\n");
        }
        msg.append("No kubeconfig was found at ~/.kube/config (or KUBECONFIG).\n")
                .append("If you use kubectl from Cygwin, pick your Cygwin home config, e.g.:\n")
                .append("  C:\\cygwin64\\home\\<user>\\.kube\\config\n\n")
                .append("Click OK to browse for the file.");
        box.setMessage(msg.toString());
        int result = box.open();
        if (result != SWT.OK) {
            return Optional.empty();
        }
        return open(shell, null);
    }

    private static void seedDialogPath(FileDialog dialog, String currentPath) {
        if (currentPath != null && !currentPath.isBlank()) {
            try {
                Path p = Path.of(currentPath.trim());
                if (Files.isRegularFile(p)) {
                    dialog.setFilterPath(p.getParent() != null ? p.getParent().toString() : p.toString());
                    dialog.setFileName(p.getFileName().toString());
                    return;
                }
                if (Files.isDirectory(p)) {
                    dialog.setFilterPath(p.toString());
                    dialog.setFileName("config");
                    return;
                }
            } catch (Exception ignored) {
                // fall through to suggestions
            }
        }

        List<Path> suggestions = KubeConfigResolver.suggestedBrowseDirectories();
        for (Path dir : suggestions) {
            if (Files.isDirectory(dir)) {
                dialog.setFilterPath(dir.toString());
                Path config = dir.resolve("config");
                if (Files.isRegularFile(config)) {
                    dialog.setFileName("config");
                } else {
                    dialog.setFileName("config");
                }
                return;
            }
        }
        dialog.setFileName("config");
    }
}
