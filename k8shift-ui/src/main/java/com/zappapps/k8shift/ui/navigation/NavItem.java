package com.zappapps.k8shift.ui.navigation;

/**
 * Left-sidebar navigation entries (OpenShift console style).
 */
public enum NavItem {
    HOME("Home", "⌂"),
    WORKLOADS("Workloads", "▸"),
    PODS("Pods", "●"),
    DEPLOYMENTS("Deployments", "▣"),
    NETWORKING("Networking", "⇄"),
    SERVICES("Services", "◎"),
    ROUTES("Routes", "↗"),
    PROJECTS("Projects", "▦"),
    TREE("Resource Tree", "☰");

    private final String label;
    private final String iconGlyph;

    NavItem(String label, String iconGlyph) {
        this.label = label;
        this.iconGlyph = iconGlyph;
    }

    public String getLabel() {
        return label;
    }

    public String getIconGlyph() {
        return iconGlyph;
    }
}
