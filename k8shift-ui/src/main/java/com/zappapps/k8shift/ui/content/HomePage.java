package com.zappapps.k8shift.ui.content;

import com.zappapps.k8shift.commons.model.ClusterInfo;
import com.zappapps.k8shift.commons.model.ConnectionStatus;
import com.zappapps.k8shift.ui.theme.ThemeManager;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;

/**
 * Dashboard-style home page with cluster overview cards.
 */
public final class HomePage {

    private final ThemeManager theme;
    private final Composite root;
    private final Label welcomeLabel;
    private final Label clusterNameLabel;
    private final Label serverLabel;
    private final Label versionLabel;
    private final Label openShiftLabel;
    private final Label kubeConfigLabel;
    private final Label statusLabel;
    private final Label hintLabel;

    public HomePage(Composite parent, ThemeManager theme) {
        this.theme = theme;
        root = new Composite(parent, SWT.NONE);
        root.setBackground(theme.getBgContent());
        GridLayout layout = new GridLayout(1, true);
        layout.marginWidth = 24;
        layout.marginHeight = 20;
        layout.verticalSpacing = 12;
        root.setLayout(layout);

        welcomeLabel = new Label(root, SWT.WRAP);
        welcomeLabel.setText("Welcome to k8shift");
        welcomeLabel.setFont(theme.getFontTitle());
        welcomeLabel.setForeground(theme.getTextPrimary());
        welcomeLabel.setBackground(theme.getBgContent());
        welcomeLabel.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        Label subtitle = new Label(root, SWT.WRAP);
        subtitle.setText("A desktop console for Kubernetes and OpenShift — uses your kubeconfig (including Cygwin paths).");
        subtitle.setForeground(theme.getTextSecondary());
        subtitle.setBackground(theme.getBgContent());
        subtitle.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        Composite card = new Composite(root, SWT.BORDER);
        card.setBackground(theme.getBgTable());
        card.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
        GridLayout cardLayout = new GridLayout(2, false);
        cardLayout.marginWidth = 16;
        cardLayout.marginHeight = 16;
        cardLayout.horizontalSpacing = 16;
        cardLayout.verticalSpacing = 10;
        card.setLayout(cardLayout);

        addField(card, "Cluster");
        clusterNameLabel = addValue(card, "—");

        addField(card, "API server");
        serverLabel = addValue(card, "—");

        addField(card, "Kubernetes");
        versionLabel = addValue(card, "—");

        addField(card, "OpenShift");
        openShiftLabel = addValue(card, "—");

        addField(card, "Kubeconfig");
        kubeConfigLabel = addValue(card, "—");

        addField(card, "Status");
        statusLabel = addValue(card, "Disconnected");

        hintLabel = new Label(root, SWT.WRAP);
        hintLabel.setText("Use the left navigation to browse workloads, networking, and the full resource tree. "
                + "Click “Kubeconfig…” in the top bar to change the config file at any time.");
        hintLabel.setForeground(theme.getTextMuted());
        hintLabel.setBackground(theme.getBgContent());
        hintLabel.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, true));
    }

    public Control getControl() {
        return root;
    }

    public void update(ClusterInfo info, ConnectionStatus status, String message) {
        if (info != null) {
            clusterNameLabel.setText(info.getDisplayName());
            serverLabel.setText(info.getServerUrl() != null ? info.getServerUrl() : "—");
            versionLabel.setText(info.getKubernetesVersion() != null ? info.getKubernetesVersion() : "—");
            openShiftLabel.setText(info.isOpenShift()
                    ? (info.getOpenShiftVersion() != null ? info.getOpenShiftVersion() : "Yes")
                    : "No");
        } else {
            clusterNameLabel.setText("—");
            serverLabel.setText("—");
            versionLabel.setText("—");
            openShiftLabel.setText("—");
        }
        statusLabel.setText(message != null ? message : (status != null ? status.name() : "—"));
        if (status == ConnectionStatus.CONNECTED) {
            statusLabel.setForeground(theme.getStatusSuccess());
        } else if (status == ConnectionStatus.ERROR) {
            statusLabel.setForeground(theme.getStatusDanger());
        } else {
            statusLabel.setForeground(theme.getTextSecondary());
        }
        root.layout(true, true);
    }

    public void setKubeConfigPath(String path) {
        if (path == null || path.isBlank()) {
            kubeConfigLabel.setText("—");
            kubeConfigLabel.setToolTipText(null);
        } else {
            kubeConfigLabel.setText(path);
            kubeConfigLabel.setToolTipText(path);
        }
        root.layout(true, true);
    }

    private void addField(Composite parent, String text) {
        Label label = new Label(parent, SWT.NONE);
        label.setText(text);
        label.setForeground(theme.getTextMuted());
        label.setBackground(theme.getBgTable());
        label.setFont(theme.getFontBold());
    }

    private Label addValue(Composite parent, String text) {
        Label label = new Label(parent, SWT.NONE);
        label.setText(text);
        label.setForeground(theme.getTextPrimary());
        label.setBackground(theme.getBgTable());
        label.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        return label;
    }
}
