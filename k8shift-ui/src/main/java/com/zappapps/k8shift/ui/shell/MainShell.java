package com.zappapps.k8shift.ui.shell;

import com.zappapps.k8shift.commons.config.ClusterAuthPreferences;
import com.zappapps.k8shift.commons.config.KubeConfigPreferences;
import com.zappapps.k8shift.commons.exception.K8ShiftException;
import com.zappapps.k8shift.commons.model.ClusterInfo;
import com.zappapps.k8shift.commons.model.ConnectionStatus;
import com.zappapps.k8shift.commons.model.NamespaceInfo;
import com.zappapps.k8shift.commons.model.ResourceSummary;
import com.zappapps.k8shift.logic.context.AppContext;
import com.zappapps.k8shift.logic.k8s.KubeConfigResolver;
import com.zappapps.k8shift.logic.k8s.KubernetesClientFactory;
import com.zappapps.k8shift.ui.content.ContentArea;
import com.zappapps.k8shift.ui.dialog.KubeConfigFileDialog;
import com.zappapps.k8shift.ui.dialog.OauthTokenDialog;
import com.zappapps.k8shift.ui.dialog.OauthTokenDialog.Outcome;
import com.zappapps.k8shift.ui.dialog.OauthTokenDialog.Result;
import com.zappapps.k8shift.ui.jobs.UiJobs;
import com.zappapps.k8shift.ui.navigation.NavItem;
import com.zappapps.k8shift.ui.navigation.NavSidebar;
import com.zappapps.k8shift.ui.theme.ThemeManager;
import com.zappapps.k8shift.ui.toolbar.TopBar;
import lombok.extern.log4j.Log4j2;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Monitor;
import org.eclipse.swt.widgets.Shell;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Primary application window: top bar, left nav, content area (OpenShift console layout).
 */
@Log4j2
public final class MainShell implements AutoCloseable {

    private final Display display;
    private final AppContext appContext;
    private final ThemeManager theme;
    private final Shell shell;
    private final TopBar topBar;
    private final NavSidebar sidebar;
    private final ContentArea contentArea;

    private NavItem currentNav = NavItem.HOME;
    private List<NamespaceInfo> cachedNamespaces = List.of();

    public MainShell(Display display, AppContext appContext) {
        this.display = display;
        this.appContext = appContext;
        this.theme = new ThemeManager(display);

        shell = new Shell(display, SWT.SHELL_TRIM);
        shell.setText("k8shift — Kubernetes / OpenShift Console");
        shell.setBackground(theme.getBgGlobal());
        shell.setSize(1280, 800);
        centerOnScreen();

        GridLayout shellLayout = new GridLayout(1, true);
        shellLayout.marginWidth = 0;
        shellLayout.marginHeight = 0;
        shellLayout.verticalSpacing = 0;
        shell.setLayout(shellLayout);

        topBar = new TopBar(shell, theme);
        GridData topData = new GridData(SWT.FILL, SWT.TOP, true, false);
        topData.heightHint = TopBar.HEIGHT + 8;
        topBar.getControl().setLayoutData(topData);

        Composite body = new Composite(shell, SWT.NONE);
        body.setBackground(theme.getBgGlobal());
        body.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        GridLayout bodyLayout = new GridLayout(2, false);
        bodyLayout.marginWidth = 0;
        bodyLayout.marginHeight = 0;
        bodyLayout.horizontalSpacing = 0;
        body.setLayout(bodyLayout);

        sidebar = new NavSidebar(body, theme);
        GridData sideData = new GridData(SWT.LEFT, SWT.FILL, false, true);
        sideData.widthHint = NavSidebar.WIDTH;
        sidebar.getControl().setLayoutData(sideData);

        contentArea = new ContentArea(body, theme);
        contentArea.getControl().setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

        // Prefill path label from last-used settings before connect
        KubeConfigPreferences.getLastKubeConfigPath()
                .ifPresent(path -> {
                    appContext.setKubeConfigPath(path);
                    topBar.setKubeConfigPath(path);
                    contentArea.setKubeConfigPath(path);
                });

        wireEvents();
    }

    public Shell getShell() {
        return shell;
    }

    public void open() {
        shell.open();
        connectAndLoad();
    }

    private void wireEvents() {
        sidebar.setSelectionListener(item -> {
            currentNav = item;
            contentArea.show(item);
            loadCurrentView();
        });

        topBar.setNamespaceListener(ns -> {
            if ("All Namespaces".equals(ns)) {
                appContext.setSelectedNamespace("*");
            } else {
                appContext.setSelectedNamespace(ns);
            }
            loadCurrentView();
        });

        topBar.setRefreshListener(this::refreshAll);
        topBar.setChangeKubeConfigListener(this::changeKubeConfig);
    }

    /**
     * Resolve kubeconfig (last-used → env → ~/.kube/config), prompt if missing,
     * then connect. OAuth is prompted only for unknown clusters or clusters
     * previously marked as needing a token (see {@link ClusterAuthPreferences}).
     */
    private void connectAndLoad() {
        Optional<String> path = ensureKubeConfigPath(false);
        if (path.isEmpty()) {
            topBar.setConnectionStatus(ConnectionStatus.ERROR, "No kubeconfig selected");
            contentArea.updateHome(null, ConnectionStatus.ERROR, "No kubeconfig selected");
            contentArea.setKubeConfigPath(null);
            topBar.setKubeConfigPath(null);
            return;
        }
        connectWithPath(path.get());
    }

    private void changeKubeConfig() {
        Optional<String> selected = KubeConfigFileDialog.open(shell, appContext.getKubeConfigPath());
        if (selected.isEmpty()) {
            return;
        }
        connectWithPath(selected.get());
    }

    /**
     * @param forcePrompt if true, always show the file dialog; if false, only when unresolved
     */
    private Optional<String> ensureKubeConfigPath(boolean forcePrompt) {
        if (forcePrompt) {
            return KubeConfigFileDialog.open(shell, appContext.getKubeConfigPath());
        }

        Optional<Path> resolved = KubeConfigResolver.resolve(appContext.getKubeConfigPath());
        if (resolved.isPresent()) {
            String path = resolved.get().toString();
            appContext.setKubeConfigPath(path);
            topBar.setKubeConfigPath(path);
            contentArea.setKubeConfigPath(path);
            return Optional.of(path);
        }

        Optional<String> selected = KubeConfigFileDialog.promptRequired(shell,
                "Could not find a kubeconfig at the usual locations.");
        selected.ifPresent(path -> {
            appContext.setKubeConfigPath(path);
            topBar.setKubeConfigPath(path);
            contentArea.setKubeConfigPath(path);
        });
        return selected;
    }

    private void connectWithPath(String path) {
        appContext.setKubeConfigPath(path);
        topBar.setKubeConfigPath(path);
        contentArea.setKubeConfigPath(path);

        // Identify cluster from kubeconfig (API server URL) before any live connect
        final String serverUrl;
        try {
            serverUrl = KubernetesClientFactory.resolveMasterUrl(path, null);
        } catch (Exception ex) {
            log.error("Failed to load kubeconfig for cluster identity", ex);
            String msg = ex.getMessage() != null ? ex.getMessage() : "Failed to load kubeconfig";
            topBar.setConnectionStatus(ConnectionStatus.ERROR, msg);
            contentArea.updateHome(null, ConnectionStatus.ERROR, msg);
            return;
        }

        Optional<Boolean> knownOauth = ClusterAuthPreferences.getOauthPromptRequired(serverUrl);
        String oauthToken = null;

        if (knownOauth.isEmpty()) {
            // First time for this API server: prompt; empty token = no OAuth needed
            Result prompt = OauthTokenDialog.promptFirstTime(shell, path, serverUrl);
            if (prompt.isCancelled()) {
                topBar.setConnectionStatus(ConnectionStatus.DISCONNECTED, "Connection cancelled");
                contentArea.updateHome(null, ConnectionStatus.DISCONNECTED, "Connection cancelled");
                return;
            }
            boolean needsOauth = prompt.getOutcome() == Outcome.TOKEN;
            if (!ClusterAuthPreferences.saveOauthPromptRequiredQuietly(serverUrl, needsOauth)) {
                log.warn("Could not persist OAuth preference for cluster {} to {}",
                        serverUrl, ClusterAuthPreferences.getPreferencesFile());
            } else {
                log.info("Saved OAuth prompt preference for {}: required={}", serverUrl, needsOauth);
            }
            if (needsOauth) {
                oauthToken = prompt.getToken();
            }
        } else if (Boolean.TRUE.equals(knownOauth.get())) {
            // Known EKS-style cluster: always prompt for a fresh token
            Result prompt = OauthTokenDialog.promptRequired(shell, path, serverUrl);
            if (prompt.isCancelled() || prompt.getOutcome() != Outcome.TOKEN) {
                topBar.setConnectionStatus(ConnectionStatus.DISCONNECTED, "Connection cancelled");
                contentArea.updateHome(null, ConnectionStatus.DISCONNECTED, "OAuth token not provided");
                return;
            }
            oauthToken = prompt.getToken();
        } else {
            // Known non-OAuth cluster (e.g. DigitalOcean): connect with kubeconfig only
            log.info("Cluster {} does not require OAuth prompt; using kubeconfig credentials", serverUrl);
        }

        final String tokenForConnect = oauthToken;
        topBar.setConnectionStatus(ConnectionStatus.CONNECTING, "Connecting via " + path + "…");
        contentArea.updateHome(null, ConnectionStatus.CONNECTING, "Connecting…");

        UiJobs.run(display, () -> {
            try {
                appContext.connectWithKubeConfig(path, null, tokenForConnect);
                List<NamespaceInfo> namespaces = appContext.getNamespaceService().listNamespaces();
                return new ConnectResult(appContext.getClusterInfo(), namespaces, appContext.getKubeConfigPath(), null);
            } catch (K8ShiftException ex) {
                return new ConnectResult(null, List.of(), path, ex);
            }
        }, result -> {
            topBar.setKubeConfigPath(result.kubeConfigPath);
            contentArea.setKubeConfigPath(result.kubeConfigPath);
            if (result.error != null) {
                log.error("Connection failed", result.error);
                String msg = result.error.getMessage() != null
                        ? result.error.getMessage()
                        : "Connection failed";
                topBar.setConnectionStatus(ConnectionStatus.ERROR, msg);
                contentArea.updateHome(null, ConnectionStatus.ERROR, msg);
                return;
            }
            cachedNamespaces = result.namespaces != null ? result.namespaces : List.of();
            ClusterInfo info = result.clusterInfo;
            topBar.setClusterInfo(info);
            topBar.setNamespaces(cachedNamespaces, appContext.getSelectedNamespace());
            topBar.setConnectionStatus(ConnectionStatus.CONNECTED,
                    "Connected · " + (info != null ? info.getDisplayName() : "cluster"));
            contentArea.updateHome(info, ConnectionStatus.CONNECTED, "Connected");
            loadCurrentView();
        }, ex -> {
            log.error("Unexpected connection error", ex);
            topBar.setConnectionStatus(ConnectionStatus.ERROR, ex.getMessage());
            contentArea.updateHome(null, ConnectionStatus.ERROR, ex.getMessage());
        });
    }

    private void refreshAll() {
        if (!appContext.isConnected()) {
            connectAndLoad();
            return;
        }
        topBar.setConnectionStatus(ConnectionStatus.CONNECTING, "Refreshing…");
        UiJobs.run(display, () -> {
            try {
                List<NamespaceInfo> namespaces = appContext.getNamespaceService().listNamespaces();
                ClusterInfo info = appContext.getClusterService().getCurrentClusterInfo();
                return new ConnectResult(info, namespaces, appContext.getKubeConfigPath(), null);
            } catch (Exception ex) {
                return new ConnectResult(null, List.of(), appContext.getKubeConfigPath(), ex);
            }
        }, result -> {
            if (result.error != null) {
                topBar.setConnectionStatus(ConnectionStatus.ERROR, result.error.getMessage());
                return;
            }
            cachedNamespaces = result.namespaces != null ? result.namespaces : List.of();
            topBar.setClusterInfo(result.clusterInfo);
            topBar.setNamespaces(cachedNamespaces, appContext.getSelectedNamespace());
            topBar.setKubeConfigPath(result.kubeConfigPath);
            contentArea.setKubeConfigPath(result.kubeConfigPath);
            topBar.setConnectionStatus(ConnectionStatus.CONNECTED, "Refreshed");
            contentArea.updateHome(result.clusterInfo, ConnectionStatus.CONNECTED, "Connected");
            loadCurrentView();
        }, ex -> topBar.setConnectionStatus(ConnectionStatus.ERROR, ex.getMessage()));
    }

    private void loadCurrentView() {
        if (!appContext.isConnected()) {
            return;
        }
        switch (currentNav) {
            case HOME, PROJECTS, WORKLOADS, NETWORKING -> {
                // static / already updated
            }
            case PODS -> loadTable(() -> appContext.getPodService().listPods(namespaceFilter()));
            case DEPLOYMENTS -> loadTable(() -> appContext.getDeploymentService().listDeployments(namespaceFilter()));
            case SERVICES -> loadTable(() -> appContext.getServiceService().listServices(namespaceFilter()));
            case ROUTES -> loadTable(() -> appContext.getRouteService().listRoutes(namespaceFilter()));
            case TREE -> loadTree();
        }
    }

    private String namespaceFilter() {
        String ns = appContext.getSelectedNamespace();
        if (ns == null || ns.isBlank() || "*".equals(ns) || "All Namespaces".equals(ns)) {
            return "*";
        }
        return ns;
    }

    private void loadTable(ResourceLoader loader) {
        contentArea.setTableLoading();
        UiJobs.run(display, () -> {
            try {
                return loader.load();
            } catch (K8ShiftException ex) {
                throw new RuntimeException(ex);
            }
        }, resources -> contentArea.setTableResources(resources),
                ex -> {
                    log.error("Failed to load resources", ex);
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    contentArea.setTableError(cause.getMessage());
                });
    }

    private void loadTree() {
        contentArea.setTreeLoading();
        String focusNs = namespaceFilter();
        UiJobs.run(display, () -> {
            try {
                List<NamespaceInfo> namespaces;
                if ("*".equals(focusNs)) {
                    namespaces = appContext.getNamespaceService().listNamespaces();
                } else {
                    NamespaceInfo one = appContext.getNamespaceService().getNamespace(focusNs);
                    namespaces = one != null ? List.of(one) : List.of(new NamespaceInfo(focusNs, null, Map.of(), null));
                }

                List<NamespaceInfo> limited = namespaces.size() > 30
                        ? namespaces.subList(0, 30)
                        : namespaces;

                Map<String, List<ResourceSummary>> pods = new LinkedHashMap<>();
                Map<String, List<ResourceSummary>> deployments = new LinkedHashMap<>();
                Map<String, List<ResourceSummary>> services = new LinkedHashMap<>();
                Map<String, List<ResourceSummary>> routes = new LinkedHashMap<>();

                for (NamespaceInfo ns : limited) {
                    String name = ns.getName();
                    pods.put(name, appContext.getPodService().listPods(name));
                    deployments.put(name, appContext.getDeploymentService().listDeployments(name));
                    services.put(name, appContext.getServiceService().listServices(name));
                    if (appContext.isOpenShift()) {
                        routes.put(name, appContext.getRouteService().listRoutes(name));
                    } else {
                        routes.put(name, List.of());
                    }
                }

                return new TreeData(appContext.getClusterInfo(), limited, pods, deployments, services, routes);
            } catch (K8ShiftException ex) {
                throw new RuntimeException(ex);
            }
        }, data -> contentArea.setTreeData(
                        data.cluster, data.namespaces, data.pods, data.deployments, data.services, data.routes),
                ex -> {
                    log.error("Failed to load resource tree", ex);
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    contentArea.setTreeError(cause.getMessage());
                });
    }

    private void centerOnScreen() {
        Monitor primary = display.getPrimaryMonitor();
        Rectangle bounds = primary.getBounds();
        Rectangle rect = shell.getBounds();
        int x = bounds.x + (bounds.width - rect.width) / 2;
        int y = bounds.y + (bounds.height - rect.height) / 2;
        shell.setLocation(x, y);
    }

    @Override
    public void close() {
        if (theme != null) {
            theme.close();
        }
        if (shell != null && !shell.isDisposed()) {
            shell.dispose();
        }
    }

    @FunctionalInterface
    private interface ResourceLoader {
        List<ResourceSummary> load() throws K8ShiftException;
    }

    private record ConnectResult(
            ClusterInfo clusterInfo,
            List<NamespaceInfo> namespaces,
            String kubeConfigPath,
            Throwable error) {
    }

    private record TreeData(
            ClusterInfo cluster,
            List<NamespaceInfo> namespaces,
            Map<String, List<ResourceSummary>> pods,
            Map<String, List<ResourceSummary>> deployments,
            Map<String, List<ResourceSummary>> services,
            Map<String, List<ResourceSummary>> routes) {
    }
}
