package com.zappapps.k8shift.logic.mapper;

import com.zappapps.k8shift.commons.model.NamespaceInfo;
import com.zappapps.k8shift.commons.model.ResourceKind;
import com.zappapps.k8shift.commons.model.ResourceSummary;
import com.zappapps.k8shift.commons.util.TimeUtil;
import io.fabric8.kubernetes.api.model.Namespace;
import io.fabric8.kubernetes.api.model.ObjectMeta;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.PodStatus;
import io.fabric8.kubernetes.api.model.Service;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.apps.DeploymentStatus;
import io.fabric8.openshift.api.model.Route;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Maps Fabric8 model objects to UI-facing commons DTOs.
 */
public final class ResourceMapper {

    private ResourceMapper() {
    }

    public static NamespaceInfo toNamespaceInfo(Namespace ns) {
        ObjectMeta meta = ns.getMetadata();
        String name = meta != null ? meta.getName() : null;
        String status = ns.getStatus() != null ? ns.getStatus().getPhase() : null;
        Map<String, String> labels = meta != null && meta.getLabels() != null
                ? new LinkedHashMap<>(meta.getLabels())
                : Map.of();
        String created = meta != null ? meta.getCreationTimestamp() : null;
        return new NamespaceInfo(name, status, labels, created);
    }

    public static ResourceSummary toPodSummary(Pod pod) {
        ObjectMeta meta = pod.getMetadata();
        PodStatus status = pod.getStatus();
        String phase = status != null ? status.getPhase() : null;
        String ready = readyContainers(status);
        String restarts = String.valueOf(restartCount(status));
        Map<String, String> extra = new HashMap<>();
        extra.put("restarts", restarts);
        if (status != null && status.getPodIP() != null) {
            extra.put("ip", status.getPodIP());
        }
        if (status != null && status.getHostIP() != null) {
            extra.put("nodeIp", status.getHostIP());
        }
        if (pod.getSpec() != null && pod.getSpec().getNodeName() != null) {
            extra.put("node", pod.getSpec().getNodeName());
        }
        return summary(ResourceKind.POD, meta, phase, ready, extra);
    }

    public static ResourceSummary toDeploymentSummary(Deployment deployment) {
        ObjectMeta meta = deployment.getMetadata();
        DeploymentStatus status = deployment.getStatus();
        int ready = status != null && status.getReadyReplicas() != null ? status.getReadyReplicas() : 0;
        int desired = 0;
        if (deployment.getSpec() != null && deployment.getSpec().getReplicas() != null) {
            desired = deployment.getSpec().getReplicas();
        } else if (status != null && status.getReplicas() != null) {
            desired = status.getReplicas();
        }
        String readyStr = ready + "/" + desired;
        String phase = ready >= desired && desired > 0 ? "Available" : (desired == 0 ? "Scaled to 0" : "Progressing");
        Map<String, String> extra = new HashMap<>();
        extra.put("replicas", String.valueOf(desired));
        extra.put("readyReplicas", String.valueOf(ready));
        return summary(ResourceKind.DEPLOYMENT, meta, phase, readyStr, extra);
    }

    public static ResourceSummary toServiceSummary(Service service) {
        ObjectMeta meta = service.getMetadata();
        String type = service.getSpec() != null ? service.getSpec().getType() : null;
        String clusterIp = service.getSpec() != null ? service.getSpec().getClusterIP() : null;
        String ports = formatPorts(service);
        Map<String, String> extra = new HashMap<>();
        if (type != null) {
            extra.put("type", type);
        }
        if (clusterIp != null) {
            extra.put("clusterIP", clusterIp);
        }
        if (ports != null) {
            extra.put("ports", ports);
        }
        return summary(ResourceKind.SERVICE, meta, type != null ? type : "Service", "-", extra);
    }

    public static ResourceSummary toRouteSummary(Route route) {
        ObjectMeta meta = route.getMetadata();
        String host = route.getSpec() != null ? route.getSpec().getHost() : null;
        String to = null;
        if (route.getSpec() != null && route.getSpec().getTo() != null) {
            to = route.getSpec().getTo().getName();
        }
        boolean admitted = isRouteAdmitted(route);
        Map<String, String> extra = new HashMap<>();
        if (host != null) {
            extra.put("host", host);
        }
        if (to != null) {
            extra.put("service", to);
        }
        return summary(ResourceKind.ROUTE, meta, admitted ? "Admitted" : "Pending", "-", extra);
    }

    private static ResourceSummary summary(
            ResourceKind kind,
            ObjectMeta meta,
            String status,
            String ready,
            Map<String, String> extra) {
        String name = meta != null ? meta.getName() : null;
        String namespace = meta != null ? meta.getNamespace() : null;
        String age = meta != null ? TimeUtil.toAge(meta.getCreationTimestamp()) : "-";
        Map<String, String> labels = meta != null && meta.getLabels() != null
                ? new LinkedHashMap<>(meta.getLabels())
                : Map.of();
        return new ResourceSummary(kind, name, namespace, status, ready, age, labels, extra);
    }

    private static String readyContainers(PodStatus status) {
        if (status == null || status.getContainerStatuses() == null || status.getContainerStatuses().isEmpty()) {
            return "-";
        }
        long ready = status.getContainerStatuses().stream()
                .filter(cs -> Boolean.TRUE.equals(cs.getReady()))
                .count();
        return ready + "/" + status.getContainerStatuses().size();
    }

    private static int restartCount(PodStatus status) {
        if (status == null || status.getContainerStatuses() == null) {
            return 0;
        }
        return status.getContainerStatuses().stream()
                .mapToInt(cs -> cs.getRestartCount() != null ? cs.getRestartCount() : 0)
                .sum();
    }

    private static String formatPorts(Service service) {
        if (service.getSpec() == null || service.getSpec().getPorts() == null) {
            return null;
        }
        List<String> parts = service.getSpec().getPorts().stream()
                .map(p -> {
                    StringBuilder sb = new StringBuilder();
                    if (p.getPort() != null) {
                        sb.append(p.getPort());
                    }
                    if (p.getProtocol() != null) {
                        sb.append('/').append(p.getProtocol());
                    }
                    return sb.toString();
                })
                .collect(Collectors.toList());
        return String.join(", ", parts);
    }

    private static boolean isRouteAdmitted(Route route) {
        if (route.getStatus() == null || route.getStatus().getIngress() == null) {
            return false;
        }
        return route.getStatus().getIngress().stream()
                .filter(ing -> ing.getConditions() != null)
                .flatMap(ing -> ing.getConditions().stream())
                .anyMatch(c -> "Admitted".equalsIgnoreCase(c.getType()) && "True".equalsIgnoreCase(c.getStatus()));
    }
}
