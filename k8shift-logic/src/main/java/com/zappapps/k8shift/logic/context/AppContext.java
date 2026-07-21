package com.zappapps.k8shift.logic.context;

import com.zappapps.k8shift.commons.config.KubeConfigPreferences;
import com.zappapps.k8shift.commons.exception.ConnectionException;
import com.zappapps.k8shift.commons.model.ClusterInfo;
import com.zappapps.k8shift.commons.model.ConnectionStatus;
import com.zappapps.k8shift.logic.k8s.ClusterService;
import com.zappapps.k8shift.logic.k8s.DeploymentService;
import com.zappapps.k8shift.logic.k8s.KubeConfigResolver;
import com.zappapps.k8shift.logic.k8s.KubernetesClientFactory;
import com.zappapps.k8shift.logic.k8s.NamespaceService;
import com.zappapps.k8shift.logic.k8s.PodService;
import com.zappapps.k8shift.logic.k8s.RouteService;
import com.zappapps.k8shift.logic.k8s.ServiceService;
import io.fabric8.kubernetes.client.KubernetesClient;
import lombok.Getter;
import lombok.extern.log4j.Log4j2;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Application-scoped holder for the active Fabric8 client and resource services.
 */
@Log4j2
public final class AppContext implements AutoCloseable {

    @Getter
    private ConnectionStatus connectionStatus = ConnectionStatus.DISCONNECTED;

    @Getter
    private String connectionMessage = "Not connected";

    @Getter
    private KubernetesClient client;

    @Getter
    private ClusterInfo clusterInfo;

    @Getter
    private String selectedNamespace;

    /**
     * Absolute path of the kubeconfig file currently in use (null if auto-only / unknown).
     */
    @Getter
    private String kubeConfigPath;

    @Getter
    private ClusterService clusterService;

    @Getter
    private NamespaceService namespaceService;

    @Getter
    private PodService podService;

    @Getter
    private DeploymentService deploymentService;

    @Getter
    private ServiceService serviceService;

    @Getter
    private RouteService routeService;

    /**
     * Connects using the last-used or auto-resolved kubeconfig path.
     * If no file can be resolved, throws so the UI can prompt for one.
     */
    public synchronized void connect() throws ConnectionException {
        Optional<Path> resolved = KubeConfigResolver.resolve(kubeConfigPath);
        if (resolved.isEmpty()) {
            throw new ConnectionException(
                    "No kubeconfig found. Select a kubeconfig file "
                            + "(for example your Cygwin ~/.kube/config).");
        }
        connectWithKubeConfig(resolved.get().toString(), null, null);
    }

    /**
     * Connects using an explicit kubeconfig file path and optional context name.
     */
    public synchronized void connectWithKubeConfig(String path, String contextName)
            throws ConnectionException {
        connectWithKubeConfig(path, contextName, null);
    }

    /**
     * Connects using kubeconfig for cluster settings and an optional OAuth bearer token.
     *
     * @param path         kubeconfig file path
     * @param contextName  optional context name; null = current context in the file
     * @param oauthToken   optional OAuth token; when set, overrides token/basic auth from the file
     */
    public synchronized void connectWithKubeConfig(String path, String contextName, String oauthToken)
            throws ConnectionException {
        if (path == null || path.isBlank()) {
            throw new ConnectionException("Kubeconfig path is empty");
        }
        if (!KubeConfigResolver.isReadableConfig(path)) {
            throw new ConnectionException("Kubeconfig file not found or not readable: " + path);
        }

        Path absolute = Path.of(path.trim()).toAbsolutePath().normalize();
        disconnect();
        connectionStatus = ConnectionStatus.CONNECTING;
        connectionMessage = "Connecting…";
        try {
            client = KubernetesClientFactory.createClient(absolute.toString(), contextName, oauthToken);
            kubeConfigPath = absolute.toString();
            clusterService = new ClusterService(client);
            namespaceService = new NamespaceService(client);
            podService = new PodService(client);
            deploymentService = new DeploymentService(client);
            serviceService = new ServiceService(client);
            routeService = new RouteService(client);

            clusterInfo = clusterService.getCurrentClusterInfo();
            selectedNamespace = resolveDefaultNamespace(clusterInfo);

            if (!KubeConfigPreferences.saveLastKubeConfigPathQuietly(kubeConfigPath)) {
                log.warn("Could not persist last kubeconfig path to {}",
                        KubeConfigPreferences.getSettingsFile());
            } else {
                log.info("Saved last kubeconfig path: {}", kubeConfigPath);
            }

            connectionStatus = ConnectionStatus.CONNECTED;
            connectionMessage = "Connected to " + clusterInfo.getDisplayName();
            log.info("Connected: kubeconfig={}, context={}, server={}, openShift={}, ns={}",
                    kubeConfigPath,
                    clusterInfo.getContextName(),
                    clusterInfo.getServerUrl(),
                    clusterInfo.isOpenShift(),
                    selectedNamespace);
        } catch (ConnectionException ex) {
            connectionStatus = ConnectionStatus.ERROR;
            connectionMessage = ex.getMessage();
            disconnectQuietly();
            throw ex;
        } catch (Exception ex) {
            connectionStatus = ConnectionStatus.ERROR;
            connectionMessage = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            disconnectQuietly();
            throw new ConnectionException("Failed to connect to cluster", ex);
        }
    }

    /**
     * Remembers a path for the next {@link #connect()} without connecting yet.
     */
    public synchronized void setKubeConfigPath(String path) {
        if (path == null || path.isBlank()) {
            this.kubeConfigPath = null;
        } else {
            this.kubeConfigPath = Path.of(path.trim()).toAbsolutePath().normalize().toString();
        }
    }

    public synchronized void setSelectedNamespace(String namespace) {
        this.selectedNamespace = namespace;
        log.debug("Selected namespace: {}", namespace);
    }

    public synchronized boolean isConnected() {
        return connectionStatus == ConnectionStatus.CONNECTED && client != null;
    }

    public synchronized boolean isOpenShift() {
        return clusterInfo != null && clusterInfo.isOpenShift();
    }

    @Override
    public synchronized void close() {
        disconnect();
    }

    public synchronized void disconnect() {
        disconnectQuietly();
        connectionStatus = ConnectionStatus.DISCONNECTED;
        connectionMessage = "Not connected";
        clusterInfo = null;
        selectedNamespace = null;
        // keep kubeConfigPath so reconnect / change-config can reuse it
    }

    private void disconnectQuietly() {
        if (client != null) {
            try {
                client.close();
            } catch (Exception ex) {
                log.warn("Error closing Kubernetes client: {}", ex.getMessage());
            }
            client = null;
        }
        clusterService = null;
        namespaceService = null;
        podService = null;
        deploymentService = null;
        serviceService = null;
        routeService = null;
    }

    private static String resolveDefaultNamespace(ClusterInfo info) {
        if (info != null && info.getNamespace() != null && !info.getNamespace().isBlank()) {
            return info.getNamespace();
        }
        return "default";
    }
}
