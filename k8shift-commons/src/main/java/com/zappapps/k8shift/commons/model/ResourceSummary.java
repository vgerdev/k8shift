package com.zappapps.k8shift.commons.model;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * UI-facing summary of a Kubernetes / OpenShift resource.
 */
public final class ResourceSummary {

    private final ResourceKind kind;
    private final String name;
    private final String namespace;
    private final String status;
    private final String ready;
    private final String age;
    private final Map<String, String> labels;
    private final Map<String, String> extra;

    public ResourceSummary(
            ResourceKind kind,
            String name,
            String namespace,
            String status,
            String ready,
            String age,
            Map<String, String> labels,
            Map<String, String> extra) {
        this.kind = kind == null ? ResourceKind.UNKNOWN : kind;
        this.name = name;
        this.namespace = namespace;
        this.status = status;
        this.ready = ready;
        this.age = age;
        this.labels = labels == null ? Map.of() : Collections.unmodifiableMap(labels);
        this.extra = extra == null ? Map.of() : Collections.unmodifiableMap(extra);
    }

    public ResourceKind getKind() {
        return kind;
    }

    public String getName() {
        return name;
    }

    public String getNamespace() {
        return namespace;
    }

    public String getStatus() {
        return status;
    }

    public String getReady() {
        return ready;
    }

    public String getAge() {
        return age;
    }

    public Map<String, String> getLabels() {
        return labels;
    }

    public Map<String, String> getExtra() {
        return extra;
    }

    public String getExtra(String key) {
        return extra.get(key);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ResourceSummary that)) {
            return false;
        }
        return kind == that.kind
                && Objects.equals(name, that.name)
                && Objects.equals(namespace, that.namespace);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, name, namespace);
    }

    @Override
    public String toString() {
        return kind.getSingular() + "/" + name
                + (namespace != null && !namespace.isBlank() ? " (" + namespace + ")" : "");
    }
}
