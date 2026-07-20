package com.zappapps.k8shift.ui.content;

import com.zappapps.k8shift.commons.model.ClusterInfo;
import com.zappapps.k8shift.commons.model.ConnectionStatus;
import com.zappapps.k8shift.commons.model.NamespaceInfo;
import com.zappapps.k8shift.commons.model.ResourceKind;
import com.zappapps.k8shift.commons.model.ResourceSummary;
import com.zappapps.k8shift.ui.navigation.NavItem;
import com.zappapps.k8shift.ui.theme.ThemeManager;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StackLayout;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;

import java.util.List;
import java.util.Map;

/**
 * Swaps content pages based on left-nav selection.
 */
public final class ContentArea {

    private final Composite root;
    private final StackLayout stack;
    private final HomePage homePage;
    private final ResourceTablePage tablePage;
    private final ResourceTreePage treePage;
    private final Composite workloadsHub;
    private final Composite networkingHub;

    public ContentArea(Composite parent, ThemeManager theme) {
        root = new Composite(parent, SWT.NONE);
        root.setBackground(theme.getBgGlobal());
        stack = new StackLayout();
        root.setLayout(stack);

        homePage = new HomePage(root, theme);
        tablePage = new ResourceTablePage(root, theme);
        treePage = new ResourceTreePage(root, theme);

        workloadsHub = createHub(root, theme, "Workloads",
                "Browse Pods and Deployments from the navigation, or open the Resource Tree.");
        networkingHub = createHub(root, theme, "Networking",
                "Browse Services and Routes (OpenShift) from the navigation.");

        show(NavItem.HOME);
    }

    public Control getControl() {
        return root;
    }

    public void show(NavItem item) {
        if (item == null) {
            item = NavItem.HOME;
        }
        Control top = switch (item) {
            case HOME, PROJECTS -> homePage.getControl();
            case WORKLOADS -> workloadsHub;
            case NETWORKING -> networkingHub;
            case PODS -> {
                tablePage.setKind(ResourceKind.POD);
                yield tablePage.getControl();
            }
            case DEPLOYMENTS -> {
                tablePage.setKind(ResourceKind.DEPLOYMENT);
                yield tablePage.getControl();
            }
            case SERVICES -> {
                tablePage.setKind(ResourceKind.SERVICE);
                yield tablePage.getControl();
            }
            case ROUTES -> {
                tablePage.setKind(ResourceKind.ROUTE);
                yield tablePage.getControl();
            }
            case TREE -> treePage.getControl();
        };
        stack.topControl = top;
        root.layout(true, true);
    }

    public HomePage getHomePage() {
        return homePage;
    }

    public ResourceTablePage getTablePage() {
        return tablePage;
    }

    public ResourceTreePage getTreePage() {
        return treePage;
    }

    public void updateHome(ClusterInfo info, ConnectionStatus status, String message) {
        homePage.update(info, status, message);
    }

    public void setKubeConfigPath(String path) {
        homePage.setKubeConfigPath(path);
    }

    public void setTableLoading() {
        tablePage.setLoading();
    }

    public void setTableResources(List<ResourceSummary> resources) {
        tablePage.setResources(resources);
    }

    public void setTableError(String message) {
        tablePage.setError(message);
    }

    public void setTreeLoading() {
        treePage.setLoading();
    }

    public void setTreeData(
            ClusterInfo cluster,
            List<NamespaceInfo> namespaces,
            Map<String, List<ResourceSummary>> podsByNs,
            Map<String, List<ResourceSummary>> deploymentsByNs,
            Map<String, List<ResourceSummary>> servicesByNs,
            Map<String, List<ResourceSummary>> routesByNs) {
        treePage.populate(cluster, namespaces, podsByNs, deploymentsByNs, servicesByNs, routesByNs);
    }

    public void setTreeError(String message) {
        treePage.setError(message);
    }

    private static Composite createHub(Composite parent, ThemeManager theme, String title, String body) {
        Composite hub = new Composite(parent, SWT.NONE);
        hub.setBackground(theme.getBgContent());
        GridLayout layout = new GridLayout(1, true);
        layout.marginWidth = 24;
        layout.marginHeight = 20;
        hub.setLayout(layout);

        org.eclipse.swt.widgets.Label t = new org.eclipse.swt.widgets.Label(hub, SWT.NONE);
        t.setText(title);
        t.setFont(theme.getFontTitle());
        t.setForeground(theme.getTextPrimary());
        t.setBackground(theme.getBgContent());
        t.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        org.eclipse.swt.widgets.Label b = new org.eclipse.swt.widgets.Label(hub, SWT.WRAP);
        b.setText(body);
        b.setForeground(theme.getTextSecondary());
        b.setBackground(theme.getBgContent());
        b.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, true));
        return hub;
    }
}
