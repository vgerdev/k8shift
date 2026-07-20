package com.zappapps.k8shift.commons.model;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Namespace (or OpenShift project) summary.
 */
public final class NamespaceInfo {

    private final String name;
    private final String status;
    private final Map<String, String> labels;
    private final String creationTimestamp;

    public NamespaceInfo(String name, String status, Map<String, String> labels, String creationTimestamp) {
        this.name = name;
        this.status = status;
        this.labels = labels == null ? Map.of() : Collections.unmodifiableMap(labels);
        this.creationTimestamp = creationTimestamp;
    }

    public String getName() {
        return name;
    }

    public String getStatus() {
        return status;
    }

    public Map<String, String> getLabels() {
        return labels;
    }

    public String getCreationTimestamp() {
        return creationTimestamp;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof NamespaceInfo that)) {
            return false;
        }
        return Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name);
    }

    @Override
    public String toString() {
        return name;
    }
}
