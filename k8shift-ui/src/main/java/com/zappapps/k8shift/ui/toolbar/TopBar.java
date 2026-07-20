package com.zappapps.k8shift.ui.toolbar;

import com.zappapps.k8shift.commons.model.ClusterInfo;
import com.zappapps.k8shift.commons.model.ConnectionStatus;
import com.zappapps.k8shift.commons.model.NamespaceInfo;
import com.zappapps.k8shift.ui.theme.ThemeManager;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;

import java.util.List;
import java.util.function.Consumer;

/**
 * Top masthead: cluster context, namespace selector, kubeconfig, refresh, connection status.
 */
public final class TopBar {

    public static final int HEIGHT = 52;

    private final ThemeManager theme;
    private final Composite root;
    private final Label clusterLabel;
    private final Label kubeConfigLabel;
    private final Label statusDot;
    private final Label statusLabel;
    private final Combo namespaceCombo;
    private final Button kubeConfigButton;
    private final Button refreshButton;

    private Consumer<String> namespaceListener;
    private Runnable refreshListener;
    private Runnable changeKubeConfigListener;

    public TopBar(Composite parent, ThemeManager theme) {
        this.theme = theme;
        root = new Composite(parent, SWT.NONE);
        root.setBackground(theme.getBgTopbar());
        GridLayout layout = new GridLayout(10, false);
        layout.marginWidth = 12;
        layout.marginHeight = 8;
        layout.horizontalSpacing = 10;
        root.setLayout(layout);

        Label logo = new Label(root, SWT.NONE);
        logo.setText("●");
        logo.setForeground(theme.getAccentRed());
        logo.setBackground(theme.getBgTopbar());
        logo.setFont(theme.getFontTitle());

        Label title = new Label(root, SWT.NONE);
        title.setText("OpenShift / Kubernetes");
        title.setFont(theme.getFontBold());
        title.setForeground(theme.getTextPrimary());
        title.setBackground(theme.getBgTopbar());

        Label sep = new Label(root, SWT.NONE);
        sep.setText("|");
        sep.setForeground(theme.getBorder());
        sep.setBackground(theme.getBgTopbar());

        Composite clusterCol = new Composite(root, SWT.NONE);
        clusterCol.setBackground(theme.getBgTopbar());
        clusterCol.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        GridLayout clusterLayout = new GridLayout(1, true);
        clusterLayout.marginWidth = 0;
        clusterLayout.marginHeight = 0;
        clusterLayout.verticalSpacing = 2;
        clusterCol.setLayout(clusterLayout);

        clusterLabel = new Label(clusterCol, SWT.NONE);
        clusterLabel.setText("No cluster");
        clusterLabel.setForeground(theme.getTextSecondary());
        clusterLabel.setBackground(theme.getBgTopbar());
        clusterLabel.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        kubeConfigLabel = new Label(clusterCol, SWT.NONE);
        kubeConfigLabel.setText("kubeconfig: (none)");
        kubeConfigLabel.setFont(theme.getFontSmall());
        kubeConfigLabel.setForeground(theme.getTextMuted());
        kubeConfigLabel.setBackground(theme.getBgTopbar());
        kubeConfigLabel.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        kubeConfigLabel.setToolTipText("Path to the active kubeconfig file");

        Label nsLabel = new Label(root, SWT.NONE);
        nsLabel.setText("Project");
        nsLabel.setForeground(theme.getTextMuted());
        nsLabel.setBackground(theme.getBgTopbar());

        namespaceCombo = new Combo(root, SWT.DROP_DOWN | SWT.READ_ONLY);
        namespaceCombo.setBackground(theme.getBgContent());
        namespaceCombo.setForeground(theme.getTextPrimary());
        GridData comboData = new GridData(SWT.RIGHT, SWT.CENTER, false, false);
        comboData.widthHint = 180;
        namespaceCombo.setLayoutData(comboData);
        namespaceCombo.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                if (namespaceListener != null) {
                    namespaceListener.accept(namespaceCombo.getText());
                }
            }
        });

        kubeConfigButton = new Button(root, SWT.PUSH);
        kubeConfigButton.setText("Kubeconfig…");
        kubeConfigButton.setToolTipText("Select or change the kubeconfig file");
        kubeConfigButton.setBackground(theme.getBgHover());
        kubeConfigButton.setForeground(theme.getTextPrimary());
        kubeConfigButton.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                if (changeKubeConfigListener != null) {
                    changeKubeConfigListener.run();
                }
            }
        });

        refreshButton = new Button(root, SWT.PUSH);
        refreshButton.setText("Refresh");
        refreshButton.setBackground(theme.getBgHover());
        refreshButton.setForeground(theme.getTextPrimary());
        refreshButton.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                if (refreshListener != null) {
                    refreshListener.run();
                }
            }
        });

        Composite statusRow = new Composite(root, SWT.NONE);
        statusRow.setBackground(theme.getBgTopbar());
        GridLayout statusLayout = new GridLayout(2, false);
        statusLayout.marginWidth = 0;
        statusLayout.marginHeight = 0;
        statusLayout.horizontalSpacing = 6;
        statusRow.setLayout(statusLayout);

        statusDot = new Label(statusRow, SWT.NONE);
        statusDot.setText("●");
        statusDot.setForeground(theme.getTextMuted());
        statusDot.setBackground(theme.getBgTopbar());

        statusLabel = new Label(statusRow, SWT.NONE);
        statusLabel.setText("Disconnected");
        statusLabel.setForeground(theme.getTextMuted());
        statusLabel.setBackground(theme.getBgTopbar());
    }

    public Control getControl() {
        return root;
    }

    public void setNamespaceListener(Consumer<String> listener) {
        this.namespaceListener = listener;
    }

    public void setRefreshListener(Runnable listener) {
        this.refreshListener = listener;
    }

    public void setChangeKubeConfigListener(Runnable listener) {
        this.changeKubeConfigListener = listener;
    }

    public void setClusterInfo(ClusterInfo info) {
        if (info == null) {
            clusterLabel.setText("No cluster");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(info.getDisplayName());
        if (info.getServerUrl() != null) {
            sb.append("  ·  ").append(info.getServerUrl());
        }
        if (info.getKubernetesVersion() != null) {
            sb.append("  ·  ").append(info.getKubernetesVersion());
        }
        if (info.isOpenShift()) {
            sb.append("  ·  OpenShift");
        }
        clusterLabel.setText(sb.toString());
    }

    public void setKubeConfigPath(String path) {
        if (path == null || path.isBlank()) {
            kubeConfigLabel.setText("kubeconfig: (none)");
            kubeConfigLabel.setToolTipText("No kubeconfig selected");
        } else {
            kubeConfigLabel.setText("kubeconfig: " + shortenPath(path));
            kubeConfigLabel.setToolTipText(path);
        }
        root.layout(true, true);
    }

    public void setNamespaces(List<NamespaceInfo> namespaces, String selected) {
        namespaceCombo.removeAll();
        namespaceCombo.add("All Namespaces");
        if (namespaces != null) {
            for (NamespaceInfo ns : namespaces) {
                if (ns.getName() != null) {
                    namespaceCombo.add(ns.getName());
                }
            }
        }
        if (selected != null && !selected.isBlank()) {
            int idx = namespaceCombo.indexOf(selected);
            if (idx >= 0) {
                namespaceCombo.select(idx);
            } else {
                namespaceCombo.select(0);
            }
        } else {
            namespaceCombo.select(0);
        }
    }

    public String getSelectedNamespace() {
        return namespaceCombo.getText();
    }

    public void setConnectionStatus(ConnectionStatus status, String message) {
        String text = message != null ? message : status.name();
        statusLabel.setText(text);
        switch (status) {
            case CONNECTED -> statusDot.setForeground(theme.getStatusSuccess());
            case CONNECTING -> statusDot.setForeground(theme.getStatusWarning());
            case ERROR -> statusDot.setForeground(theme.getStatusDanger());
            default -> statusDot.setForeground(theme.getTextMuted());
        }
        statusLabel.setForeground(theme.getTextSecondary());
        root.layout(true, true);
    }

    private static String shortenPath(String path) {
        if (path.length() <= 64) {
            return path;
        }
        return "…" + path.substring(path.length() - 60);
    }
}
