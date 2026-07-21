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
        return createClient(null, null, null);
    }

    /**
     * Builds a client for a named context using auto-configuration.
     */
    public static KubernetesClient createClient(String contextName) throws ConnectionException {
        return createClient(null, contextName, null);
    }

    /**
     * Builds a client from an explicit kubeconfig file path (and optional context).
     *
     * @param kubeConfigPath absolute or relative path to a kubeconfig file; null = Fabric8 autoConfigure
     * @param contextName    kubeconfig context name; null = current context in the file
     */
    public static KubernetesClient createClient(String kubeConfigPath, String contextName)
            throws ConnectionException {
        return createClient(kubeConfigPath, contextName, null);
    }

    /**
     * Builds a client from kubeconfig plus an optional OAuth bearer token override.
     * When {@code oauthToken} is set, it replaces token/basic auth from the file while
     * keeping server URL, CA data, namespace, and context from the kubeconfig.
     *
     * @param kubeConfigPath absolute or relative path to a kubeconfig file; null = Fabric8 autoConfigure
     * @param contextName    kubeconfig context name; null = current context in the file
     * @param oauthToken     OAuth bearer token; null/blank = use credentials from kubeconfig
     */
    public static KubernetesClient createClient(String kubeConfigPath, String contextName, String oauthToken)
            throws ConnectionException {
        try {
            Config config = buildConfig(kubeConfigPath, contextName, oauthToken);
            log.info(
                    "Creating Kubernetes client for kubeconfig={}, context={}, masterUrl={}, namespace={}, oauthToken={}",
                    kubeConfigPath != null ? kubeConfigPath : "(auto)",
                    config.getCurrentContext() != null ? config.getCurrentContext().getName() : contextName,
                    config.getMasterUrl(),
                    config.getNamespace(),
                    oauthToken != null && !oauthToken.isBlank() ? "(provided)" : "(from kubeconfig)");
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
        return buildConfig(kubeConfigPath, contextName, null);
    }

    /**
     * Resolves the API server URL from a kubeconfig without opening a live connection.
     * Used to identify the cluster for OAuth-prompt preferences.
     */
    public static String resolveMasterUrl(String kubeConfigPath, String contextName)
            throws ConnectionException {
        Config config = buildConfig(kubeConfigPath, contextName, null);
        return config.getMasterUrl();
    }

    public static Config buildConfig(String kubeConfigPath, String contextName, String oauthToken)
            throws ConnectionException {
        try {
            Config config;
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
                    config = Config.autoConfigure(contextName);
                } finally {
                    if (previous != null) {
                        System.setProperty(Config.KUBERNETES_KUBECONFIG_FILE, previous);
                    } else {
                        System.clearProperty(Config.KUBERNETES_KUBECONFIG_FILE);
                    }
                }
            } else {
                config = Config.autoConfigure(contextName);
            }
            applyOauthToken(config, oauthToken);
            return config;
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
     * Applies a user-supplied OAuth token so it takes precedence over file credentials.
     */
    static void applyOauthToken(Config config, String oauthToken) {
        if (config == null || oauthToken == null) {
            return;
        }
        String token = oauthToken.trim();
        if (token.isEmpty()) {
            return;
        }
        if (token.regionMatches(true, 0, "Bearer ", 0, 7)) {
            token = token.substring(7).trim();
        }
        if (token.isEmpty()) {
            return;
        }
        config.setOauthToken(token);
        // Prefer bearer token over any basic-auth leftovers from the kubeconfig user entry
        config.setUsername(null);
        config.setPassword(null);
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
