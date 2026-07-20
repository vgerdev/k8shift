package com.zappapps.k8shift.ui.content;

import com.zappapps.k8shift.commons.model.ClusterInfo;
import com.zappapps.k8shift.commons.model.NamespaceInfo;
import com.zappapps.k8shift.commons.model.ResourceKind;
import com.zappapps.k8shift.commons.model.ResourceSummary;
import com.zappapps.k8shift.ui.theme.ThemeManager;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;

import java.util.List;
import java.util.Map;

/**
 * Hierarchical view: Cluster → Namespace → Kind → Resource.
 */
public final class ResourceTreePage {

    private final ThemeManager theme;
    private final Composite root;
    private final Tree tree;

    public ResourceTreePage(Composite parent, ThemeManager theme) {
        this.theme = theme;
        root = new Composite(parent, SWT.NONE);
        root.setBackground(theme.getBgContent());
        GridLayout layout = new GridLayout(1, true);
        layout.marginWidth = 16;
        layout.marginHeight = 12;
        root.setLayout(layout);

        Label title = new Label(root, SWT.NONE);
        title.setText("Resource Tree");
        title.setFont(theme.getFontTitle());
        title.setForeground(theme.getTextPrimary());
        title.setBackground(theme.getBgContent());

        tree = new Tree(root, SWT.BORDER | SWT.V_SCROLL | SWT.H_SCROLL | SWT.SINGLE);
        tree.setBackground(theme.getBgTable());
        tree.setForeground(theme.getTextPrimary());
        tree.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
    }

    public Control getControl() {
        return root;
    }

    public void setLoading() {
        tree.removeAll();
        TreeItem item = new TreeItem(tree, SWT.NONE);
        item.setText("Loading…");
        item.setForeground(theme.getTextMuted());
    }

    public void setError(String message) {
        tree.removeAll();
        TreeItem item = new TreeItem(tree, SWT.NONE);
        item.setText(message != null ? message : "Error");
        item.setForeground(theme.getStatusDanger());
    }

    public void populate(
            ClusterInfo cluster,
            List<NamespaceInfo> namespaces,
            Map<String, List<ResourceSummary>> podsByNs,
            Map<String, List<ResourceSummary>> deploymentsByNs,
            Map<String, List<ResourceSummary>> servicesByNs,
            Map<String, List<ResourceSummary>> routesByNs) {
        tree.removeAll();

        TreeItem clusterItem = new TreeItem(tree, SWT.NONE);
        String clusterName = cluster != null ? cluster.getDisplayName() : "Cluster";
        clusterItem.setText("Cluster: " + clusterName
                + (cluster != null && cluster.getServerUrl() != null ? " (" + cluster.getServerUrl() + ")" : ""));
        clusterItem.setForeground(theme.getAccentRed());
        clusterItem.setExpanded(true);

        if (namespaces == null || namespaces.isEmpty()) {
            TreeItem empty = new TreeItem(clusterItem, SWT.NONE);
            empty.setText("No namespaces");
            empty.setForeground(theme.getTextMuted());
            return;
        }

        for (NamespaceInfo ns : namespaces) {
            TreeItem nsItem = new TreeItem(clusterItem, SWT.NONE);
            nsItem.setText("Namespace: " + ns.getName()
                    + (ns.getStatus() != null ? " [" + ns.getStatus() + "]" : ""));
            nsItem.setForeground(theme.getTextPrimary());

            addKindBranch(nsItem, ResourceKind.POD, podsByNs != null ? podsByNs.get(ns.getName()) : null);
            addKindBranch(nsItem, ResourceKind.DEPLOYMENT, deploymentsByNs != null ? deploymentsByNs.get(ns.getName()) : null);
            addKindBranch(nsItem, ResourceKind.SERVICE, servicesByNs != null ? servicesByNs.get(ns.getName()) : null);
            addKindBranch(nsItem, ResourceKind.ROUTE, routesByNs != null ? routesByNs.get(ns.getName()) : null);
        }

        clusterItem.setExpanded(true);
    }

    private void addKindBranch(TreeItem parent, ResourceKind kind, List<ResourceSummary> resources) {
        TreeItem kindItem = new TreeItem(parent, SWT.NONE);
        int count = resources != null ? resources.size() : 0;
        kindItem.setText(kind.getPlural() + " (" + count + ")");
        kindItem.setForeground(theme.getTextSecondary());
        if (resources == null || resources.isEmpty()) {
            return;
        }
        for (ResourceSummary r : resources) {
            TreeItem res = new TreeItem(kindItem, SWT.NONE);
            String status = r.getStatus() != null ? " — " + r.getStatus() : "";
            res.setText(r.getName() + status);
            res.setForeground(theme.colorForStatus(r.getStatus()));
        }
    }
}
