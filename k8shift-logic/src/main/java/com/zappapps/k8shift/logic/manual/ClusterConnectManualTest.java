package com.zappapps.k8shift.logic.manual;

import com.zappapps.k8shift.commons.config.KubeConfigPreferences;
import com.zappapps.k8shift.commons.model.ClusterInfo;
import com.zappapps.k8shift.logic.context.AppContext;
import com.zappapps.k8shift.logic.k8s.KubeConfigResolver;
import com.zappapps.k8shift.logic.k8s.KubernetesClientFactory;
import io.fabric8.kubernetes.client.KubernetesClient;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Headless connection smoke test (no UI).
 * Uses System.out / System.err only — no Log4j.
 * <p>
 * Optional arg: path to kubeconfig. Otherwise uses last-used / env / ~/.kube/config.
 */
public final class ClusterConnectManualTest {

    private ClusterConnectManualTest() {
    }

    public static void main(String[] args) {
        System.out.println("=== ClusterConnectManualTest ===");

        String pathArg = args.length > 0 ? args[0] : null;
        Optional<Path> resolved = KubeConfigResolver.resolve(pathArg);
        if (resolved.isEmpty()) {
            System.err.println("No kubeconfig found.");
            System.err.println("Pass a path: ClusterConnectManualTest <kubeconfig>");
            System.err.println("Or set KUBECONFIG / save a path via the UI (stored in "
                    + KubeConfigPreferences.getSettingsFile() + ")");
            System.exit(1);
            return;
        }

        String kubeConfig = resolved.get().toString();
        System.out.println("Using kubeconfig: " + kubeConfig);

        try (KubernetesClient client = KubernetesClientFactory.createClient(kubeConfig, null)) {
            System.out.println("Master URL: " + client.getMasterUrl());
            try {
                System.out.println("K8s version: " + client.getKubernetesVersion().getGitVersion());
            } catch (Exception ex) {
                System.err.println("Could not read version: " + ex.getMessage());
            }
            System.out.println("OpenShift: " + KubernetesClientFactory.isOpenShift(client));
        } catch (Exception ex) {
            System.err.println("Client factory failed: " + ex.getMessage());
            ex.printStackTrace(System.err);
            System.exit(1);
            return;
        }

        try (AppContext ctx = new AppContext()) {
            ctx.connectWithKubeConfig(kubeConfig, null);
            ClusterInfo info = ctx.getClusterInfo();
            System.out.println("AppContext connected to " + info);
            System.out.println("Kubeconfig: " + ctx.getKubeConfigPath());
            System.out.println("Selected namespace: " + ctx.getSelectedNamespace());
            System.out.println("=== OK ===");
        } catch (Exception ex) {
            System.err.println("AppContext connect failed: " + ex.getMessage());
            ex.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
