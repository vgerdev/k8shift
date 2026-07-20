package com.zappapps.k8shift.logic.k8s;

import com.zappapps.k8shift.commons.exception.ConnectionException;
import com.zappapps.k8shift.commons.model.ClusterInfo;
import io.fabric8.kubernetes.api.model.NamedContext;
import io.fabric8.kubernetes.client.Config;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.VersionInfo;
import io.fabric8.openshift.client.OpenShiftClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

import java.util.ArrayList;
import java.util.List;

/**
 * Cluster / kubeconfig context operations.
 */
@Log4j2
@RequiredArgsConstructor
public class ClusterService {

    private final KubernetesClient client;

    public ClusterInfo getCurrentClusterInfo() throws ConnectionException {
        try {
            Config config = client.getConfiguration();
            NamedContext current = config.getCurrentContext();
            String contextName = current != null ? current.getName() : null;
            String clusterName = null;
            String userName = null;
            String namespace = config.getNamespace();
            String serverUrl = config.getMasterUrl();

            if (current != null && current.getContext() != null) {
                clusterName = current.getContext().getCluster();
                userName = current.getContext().getUser();
                if (namespace == null || namespace.isBlank()) {
                    namespace = current.getContext().getNamespace();
                }
            }

            boolean openShift = KubernetesClientFactory.isOpenShift(client);
            String k8sVersion = null;
            String ocpVersion = null;
            try {
                VersionInfo version = client.getKubernetesVersion();
                if (version != null) {
                    k8sVersion = version.getGitVersion();
                }
            } catch (Exception ex) {
                log.warn("Unable to read Kubernetes version: {}", ex.getMessage());
            }

            if (openShift) {
                try {
                    OpenShiftClient ocp = client.adapt(OpenShiftClient.class);
                    // Best-effort: OpenShift version endpoint varies by cluster
                    ocpVersion = "OpenShift";
                    if (ocp.getVersion() != null) {
                        ocpVersion = String.valueOf(ocp.getVersion());
                    }
                } catch (Exception ex) {
                    log.debug("OpenShift version unavailable: {}", ex.getMessage());
                    ocpVersion = "OpenShift";
                }
            }

            return new ClusterInfo(
                    contextName,
                    clusterName,
                    serverUrl,
                    userName,
                    namespace,
                    true,
                    openShift,
                    k8sVersion,
                    ocpVersion);
        } catch (Exception ex) {
            throw new ConnectionException("Failed to read cluster information", ex);
        }
    }

    /**
     * Lists kubeconfig contexts available on this machine.
     */
    public List<ClusterInfo> listContexts() {
        List<ClusterInfo> result = new ArrayList<>();
        Config config = client.getConfiguration();
        String currentName = config.getCurrentContext() != null ? config.getCurrentContext().getName() : null;
        List<NamedContext> contexts = config.getContexts();
        if (contexts == null) {
            return result;
        }
        for (NamedContext ctx : contexts) {
            if (ctx == null || ctx.getContext() == null) {
                continue;
            }
            boolean current = currentName != null && currentName.equals(ctx.getName());
            String server = null;
            // Server URL is only known for the active client without reloading full kubeconfig clusters map
            if (current) {
                server = config.getMasterUrl();
            }
            result.add(new ClusterInfo(
                    ctx.getName(),
                    ctx.getContext().getCluster(),
                    server,
                    ctx.getContext().getUser(),
                    ctx.getContext().getNamespace(),
                    current,
                    current && KubernetesClientFactory.isOpenShift(client),
                    null,
                    null));
        }
        return result;
    }

    public String getMasterUrl() {
        return client.getMasterUrl() != null ? client.getMasterUrl().toString() : null;
    }
}
