package com.zappapps.k8shift.commons.model;

/**
 * Kubernetes / OpenShift resource kinds shown in the UI.
 */
public enum ResourceKind {
    CLUSTER("Cluster", "Clusters"),
    NAMESPACE("Namespace", "Namespaces"),
    POD("Pod", "Pods"),
    DEPLOYMENT("Deployment", "Deployments"),
    SERVICE("Service", "Services"),
    ROUTE("Route", "Routes"),
    CONFIG_MAP("ConfigMap", "ConfigMaps"),
    SECRET("Secret", "Secrets"),
    REPLICA_SET("ReplicaSet", "ReplicaSets"),
    STATEFUL_SET("StatefulSet", "StatefulSets"),
    DAEMON_SET("DaemonSet", "DaemonSets"),
    INGRESS("Ingress", "Ingresses"),
    PVC("PersistentVolumeClaim", "PersistentVolumeClaims"),
    NODE("Node", "Nodes"),
    UNKNOWN("Unknown", "Unknown");

    private final String singular;
    private final String plural;

    ResourceKind(String singular, String plural) {
        this.singular = singular;
        this.plural = plural;
    }

    public String getSingular() {
        return singular;
    }

    public String getPlural() {
        return plural;
    }
}
