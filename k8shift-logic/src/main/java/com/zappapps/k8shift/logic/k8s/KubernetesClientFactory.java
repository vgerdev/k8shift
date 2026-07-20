package com.zappapps.k8shift.logic.k8s;

import com.zappapps.k8shift.commons.exception.ConnectionException;
import io.fabric8.kubernetes.client.Config;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientBuilder;
import io.fabric8.openshift.client.OpenShiftClient;
import lombok.extern.log4j.Log4j2;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Creates Fabric8 clients from a kubeconfig file / login context.
 * No hard-coded credentials.
 */
@Log4j2
public final class KubernetesClientFactory {

    private KubernetesClientFactory() {
    }

    /**
     * Builds a client for the default (auto-discovered) kubeconfig context.
     */
    public static KubernetesClient createDefaultClient() throws ConnectionException {
        return createClient(null, null);
    }

    /**
     * Builds a client for a named context using auto-configuration.
     */
    public static KubernetesClient createClient(String contextName) throws ConnectionException {
        return createClient(null, contextName);
    }

    /**
     * Builds a client from an explicit kubeconfig file path (and optional context).
     *
     * @param kubeConfigPath absolute or relative path to a kubeconfig file; null = Fabric8 autoConfigure
     * @param contextName    kubeconfig context name; null = current context in the file
     */
    public static KubernetesClient createClient(String kubeConfigPath, String contextName)
            throws ConnectionException {
        try {
            Config config = buildConfig(kubeConfigPath, contextName);
            log.info(
                    "Creating Kubernetes client for kubeconfig={}, context={}, masterUrl={}, namespace={}",
                    kubeConfigPath != null ? kubeConfigPath : "(auto)",
                    config.getCurrentContext() != null ? config.getCurrentContext().getName() : contextName,
                    config.getMasterUrl(),
                    config.getNamespace());
            return new KubernetesClientBuilder().withConfig(config).build();
        } catch (ConnectionException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ConnectionException(
                    "Failed to create Kubernetes client from kubeconfig"
                            + (kubeConfigPath != null ? " (" + kubeConfigPath + ")" : "")
                            + (contextName != null ? " (context=" + contextName + ")" : ""),
                    ex);
        }
    }

    public static Config buildConfig(String kubeConfigPath, String contextName) throws ConnectionException {
        try {
            if (kubeConfigPath != null && !kubeConfigPath.isBlank()) {
                Path path = Path.of(kubeConfigPath.trim()).toAbsolutePath().normalize();
                if (!Files.isRegularFile(path)) {
                    throw new ConnectionException("Kubeconfig file not found: " + path);
                }
                if (!Files.isReadable(path)) {
                    throw new ConnectionException("Kubeconfig file is not readable: " + path);
                }
                // Point Fabric8 at this file so relative cert paths and context selection work.
                String previous = System.getProperty(Config.KUBERNETES_KUBECONFIG_FILE);
                try {
                    System.setProperty(Config.KUBERNETES_KUBECONFIG_FILE, path.toString());
                    return Config.autoConfigure(contextName);
                } finally {
                    if (previous != null) {
                        System.setProperty(Config.KUBERNETES_KUBECONFIG_FILE, previous);
                    } else {
                        System.clearProperty(Config.KUBERNETES_KUBECONFIG_FILE);
                    }
                }
            }
            return Config.autoConfigure(contextName);
        } catch (ConnectionException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ConnectionException(
                    "Failed to load kubeconfig"
                            + (kubeConfigPath != null ? " from " + kubeConfigPath : ""),
                    ex);
        }
    }

    /**
     * Adapts the client to OpenShift when the cluster supports it.
     *
     * @return OpenShift client adapter, or {@code null} if not OpenShift
     */
    public static OpenShiftClient asOpenShift(KubernetesClient client) {
        if (client == null) {
            return null;
        }
        try {
            if (client.supports(io.fabric8.openshift.api.model.Route.class)) {
                return client.adapt(OpenShiftClient.class);
            }
        } catch (Exception ex) {
            log.debug("Cluster does not appear to be OpenShift: {}", ex.getMessage());
        }
        return null;
    }

    public static boolean isOpenShift(KubernetesClient client) {
        return asOpenShift(client) != null;
    }
}
