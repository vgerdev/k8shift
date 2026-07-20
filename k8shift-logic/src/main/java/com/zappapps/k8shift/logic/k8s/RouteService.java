package com.zappapps.k8shift.logic.k8s;

import com.zappapps.k8shift.commons.exception.K8ShiftException;
import com.zappapps.k8shift.commons.model.ResourceSummary;
import com.zappapps.k8shift.logic.mapper.ResourceMapper;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.openshift.api.model.RouteList;
import io.fabric8.openshift.client.OpenShiftClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * OpenShift Route listing. Returns empty list on pure Kubernetes clusters.
 */
@Log4j2
@RequiredArgsConstructor
public class RouteService {

    private final KubernetesClient client;

    public boolean isSupported() {
        return KubernetesClientFactory.isOpenShift(client);
    }

    public List<ResourceSummary> listRoutes(String namespace) throws K8ShiftException {
        OpenShiftClient ocp = KubernetesClientFactory.asOpenShift(client);
        if (ocp == null) {
            log.debug("Routes not available — cluster is not OpenShift");
            return Collections.emptyList();
        }
        try {
            RouteList list;
            if (namespace == null || namespace.isBlank() || "*".equals(namespace) || "All Namespaces".equals(namespace)) {
                list = ocp.routes().inAnyNamespace().list();
            } else {
                list = ocp.routes().inNamespace(namespace).list();
            }
            if (list == null || list.getItems() == null) {
                return Collections.emptyList();
            }
            return list.getItems().stream()
                    .map(ResourceMapper::toRouteSummary)
                    .collect(Collectors.toList());
        } catch (Exception ex) {
            throw new K8ShiftException("Failed to list routes in namespace " + namespace, ex);
        }
    }
}
