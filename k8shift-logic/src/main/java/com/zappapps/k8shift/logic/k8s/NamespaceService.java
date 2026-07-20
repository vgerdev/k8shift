package com.zappapps.k8shift.logic.k8s;

import com.zappapps.k8shift.commons.exception.K8ShiftException;
import com.zappapps.k8shift.commons.model.NamespaceInfo;
import com.zappapps.k8shift.logic.mapper.ResourceMapper;
import io.fabric8.kubernetes.api.model.Namespace;
import io.fabric8.kubernetes.api.model.NamespaceList;
import io.fabric8.kubernetes.client.KubernetesClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Lists and inspects namespaces / projects.
 */
@Log4j2
@RequiredArgsConstructor
public class NamespaceService {

    private final KubernetesClient client;

    public List<NamespaceInfo> listNamespaces() throws K8ShiftException {
        try {
            NamespaceList list = client.namespaces().list();
            if (list == null || list.getItems() == null) {
                return Collections.emptyList();
            }
            return list.getItems().stream()
                    .map(ResourceMapper::toNamespaceInfo)
                    .collect(Collectors.toList());
        } catch (Exception ex) {
            throw new K8ShiftException("Failed to list namespaces", ex);
        }
    }

    public NamespaceInfo getNamespace(String name) throws K8ShiftException {
        try {
            Namespace ns = client.namespaces().withName(name).get();
            if (ns == null) {
                return null;
            }
            return ResourceMapper.toNamespaceInfo(ns);
        } catch (Exception ex) {
            throw new K8ShiftException("Failed to get namespace " + name, ex);
        }
    }
}
