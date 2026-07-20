package com.zappapps.k8shift.logic.k8s;

import com.zappapps.k8shift.commons.exception.K8ShiftException;
import com.zappapps.k8shift.commons.model.ResourceSummary;
import com.zappapps.k8shift.logic.mapper.ResourceMapper;
import io.fabric8.kubernetes.api.model.PodList;
import io.fabric8.kubernetes.client.KubernetesClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Pod listing for a namespace or cluster-wide.
 */
@Log4j2
@RequiredArgsConstructor
public class PodService {

    private final KubernetesClient client;

    public List<ResourceSummary> listPods(String namespace) throws K8ShiftException {
        try {
            PodList list;
            if (namespace == null || namespace.isBlank() || "*".equals(namespace) || "All Namespaces".equals(namespace)) {
                list = client.pods().inAnyNamespace().list();
            } else {
                list = client.pods().inNamespace(namespace).list();
            }
            if (list == null || list.getItems() == null) {
                return Collections.emptyList();
            }
            return list.getItems().stream()
                    .map(ResourceMapper::toPodSummary)
                    .collect(Collectors.toList());
        } catch (Exception ex) {
            throw new K8ShiftException("Failed to list pods in namespace " + namespace, ex);
        }
    }
}
