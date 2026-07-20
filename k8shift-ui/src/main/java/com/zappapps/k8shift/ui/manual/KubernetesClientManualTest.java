package com.zappapps.k8shift.ui.manual;

import com.zappapps.k8shift.commons.config.KubeConfigPreferences;
import com.zappapps.k8shift.commons.model.ClusterInfo;
import com.zappapps.k8shift.commons.model.NamespaceInfo;
import com.zappapps.k8shift.commons.model.ResourceSummary;
import com.zappapps.k8shift.logic.context.AppContext;
import com.zappapps.k8shift.logic.k8s.KubeConfigResolver;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Manual smoke test against a kubeconfig.
 * Uses System.out / System.err only — no Log4j.
 * <p>
 * Optional arg: path to kubeconfig. Otherwise uses last-used / env / ~/.kube/config.
 */
public final class KubernetesClientManualTest {

    private KubernetesClientManualTest() {
    }

    public static void main(String[] args) {
        System.out.println("=== k8shift KubernetesClientManualTest ===");

        String pathArg = args.length > 0 ? args[0] : null;
        Optional<Path> resolved = KubeConfigResolver.resolve(pathArg);
        if (resolved.isEmpty()) {
            System.err.println("No kubeconfig found.");
            System.err.println("Pass a path: KubernetesClientManualTest <kubeconfig>");
            System.err.println("Last-used settings file: " + KubeConfigPreferences.getSettingsFile());
            System.exit(1);
            return;
        }

        String kubeConfig = resolved.get().toString();
        System.out.println("Using kubeconfig: " + kubeConfig);

        try (AppContext ctx = new AppContext()) {
            ctx.connectWithKubeConfig(kubeConfig, null);
            ClusterInfo info = ctx.getClusterInfo();
            System.out.println("Connected: " + info.getDisplayName());
            System.out.println("  Kubeconfig: " + ctx.getKubeConfigPath());
            System.out.println("  Context : " + info.getContextName());
            System.out.println("  Server  : " + info.getServerUrl());
            System.out.println("  User    : " + info.getUserName());
            System.out.println("  K8s     : " + info.getKubernetesVersion());
            System.out.println("  OpenShift: " + info.isOpenShift());

            List<NamespaceInfo> namespaces = ctx.getNamespaceService().listNamespaces();
            System.out.println("Namespaces (" + namespaces.size() + "):");
            int shown = 0;
            for (NamespaceInfo ns : namespaces) {
                System.out.println("  - " + ns.getName() + " [" + ns.getStatus() + "]");
                if (++shown >= 20) {
                    System.out.println("  … (" + (namespaces.size() - shown) + " more)");
                    break;
                }
            }

            String ns = ctx.getSelectedNamespace() != null ? ctx.getSelectedNamespace() : "default";
            System.out.println("Resources in namespace: " + ns);

            List<ResourceSummary> pods = ctx.getPodService().listPods(ns);
            System.out.println("  Pods: " + pods.size());
            pods.stream().limit(10).forEach(p ->
                    System.out.println("    " + p.getName() + "  " + p.getStatus() + "  ready=" + p.getReady()));

            List<ResourceSummary> deployments = ctx.getDeploymentService().listDeployments(ns);
            System.out.println("  Deployments: " + deployments.size());
            deployments.stream().limit(10).forEach(d ->
                    System.out.println("    " + d.getName() + "  " + d.getReady()));

            List<ResourceSummary> services = ctx.getServiceService().listServices(ns);
            System.out.println("  Services: " + services.size());
            services.stream().limit(10).forEach(s ->
                    System.out.println("    " + s.getName() + "  " + s.getExtra("type") + "  " + s.getExtra("clusterIP")));

            if (ctx.isOpenShift()) {
                List<ResourceSummary> routes = ctx.getRouteService().listRoutes(ns);
                System.out.println("  Routes: " + routes.size());
                routes.stream().limit(10).forEach(r ->
                        System.out.println("    " + r.getName() + "  " + r.getExtra("host")));
            } else {
                System.out.println("  Routes: (not OpenShift — skipped)");
            }

            System.out.println("=== Manual test completed successfully ===");
        } catch (Exception ex) {
            System.err.println("Manual test failed: " + ex.getMessage());
            ex.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
