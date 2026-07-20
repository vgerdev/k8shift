package com.zappapps.k8shift.commons.model;

import java.util.Objects;

/**
 * Cluster / kubeconfig context summary for the UI.
 */
public final class ClusterInfo {

    private final String contextName;
    private final String clusterName;
    private final String serverUrl;
    private final String userName;
    private final String namespace;
    private final boolean current;
    private final boolean openShift;
    private final String kubernetesVersion;
    private final String openShiftVersion;

    public ClusterInfo(
            String contextName,
            String clusterName,
            String serverUrl,
            String userName,
            String namespace,
            boolean current,
            boolean openShift,
            String kubernetesVersion,
            String openShiftVersion) {
        this.contextName = contextName;
        this.clusterName = clusterName;
        this.serverUrl = serverUrl;
        this.userName = userName;
        this.namespace = namespace;
        this.current = current;
        this.openShift = openShift;
        this.kubernetesVersion = kubernetesVersion;
        this.openShiftVersion = openShiftVersion;
    }

    public String getContextName() {
        return contextName;
    }

    public String getClusterName() {
        return clusterName;
    }

    public String getServerUrl() {
        return serverUrl;
    }

    public String getUserName() {
        return userName;
    }

    public String getNamespace() {
        return namespace;
    }

    public boolean isCurrent() {
        return current;
    }

    public boolean isOpenShift() {
        return openShift;
    }

    public String getKubernetesVersion() {
        return kubernetesVersion;
    }

    public String getOpenShiftVersion() {
        return openShiftVersion;
    }

    public String getDisplayName() {
        if (clusterName != null && !clusterName.isBlank()) {
            return clusterName;
        }
        return contextName != null ? contextName : "unknown";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ClusterInfo that)) {
            return false;
        }
        return Objects.equals(contextName, that.contextName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(contextName);
    }

    @Override
    public String toString() {
        return getDisplayName() + (current ? " (current)" : "");
    }
}
