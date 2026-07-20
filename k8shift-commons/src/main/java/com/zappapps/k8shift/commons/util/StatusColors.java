package com.zappapps.k8shift.commons.util;

/**
 * Logical status categories used by the UI theme layer.
 * Kept free of SWT so commons stays UI-agnostic.
 */
public enum StatusColors {
    SUCCESS,
    WARNING,
    DANGER,
    INFO,
    UNKNOWN;

    public static StatusColors fromResourceStatus(String status) {
        if (status == null || status.isBlank()) {
            return UNKNOWN;
        }
        String s = status.trim().toLowerCase();
        if (s.contains("running")
                || s.contains("active")
                || s.contains("ready")
                || s.contains("available")
                || s.contains("succeeded")
                || s.equals("true")) {
            return SUCCESS;
        }
        if (s.contains("pending")
                || s.contains("progressing")
                || s.contains("containercreating")
                || s.contains("init")) {
            return WARNING;
        }
        if (s.contains("error")
                || s.contains("failed")
                || s.contains("crash")
                || s.contains("terminating")
                || s.contains("unknown")
                || s.contains("notready")
                || s.equals("false")) {
            return DANGER;
        }
        return INFO;
    }
}
