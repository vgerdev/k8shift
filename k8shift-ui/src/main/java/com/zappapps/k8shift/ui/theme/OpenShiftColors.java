package com.zappapps.k8shift.ui.theme;

import org.eclipse.swt.graphics.RGB;

/**
 * PatternFly / OpenShift console–inspired dark palette (logical RGB values only).
 */
public final class OpenShiftColors {

    public static final RGB BG_GLOBAL = new RGB(21, 21, 21);          // #151515
    public static final RGB BG_SIDEBAR = new RGB(33, 36, 39);         // #212427
    public static final RGB BG_TOPBAR = new RGB(21, 21, 21);          // #151515
    public static final RGB BG_CONTENT = new RGB(33, 36, 39);         // #212427
    public static final RGB BG_TABLE = new RGB(41, 44, 47);           // #292C2F
    public static final RGB BG_TABLE_HEADER = new RGB(33, 36, 39);
    public static final RGB BG_SELECTED = new RGB(0, 102, 204);       // #0066CC
    public static final RGB BG_HOVER = new RGB(58, 62, 67);

    public static final RGB ACCENT_RED = new RGB(238, 0, 0);          // OpenShift red
    public static final RGB ACCENT_BLUE = new RGB(0, 102, 204);

    public static final RGB TEXT_PRIMARY = new RGB(240, 240, 240);
    public static final RGB TEXT_SECONDARY = new RGB(180, 183, 188);
    public static final RGB TEXT_MUTED = new RGB(140, 145, 150);
    public static final RGB TEXT_ON_ACCENT = new RGB(255, 255, 255);

    public static final RGB BORDER = new RGB(58, 62, 67);
    public static final RGB STATUS_SUCCESS = new RGB(62, 134, 53);    // #3E8635
    public static final RGB STATUS_WARNING = new RGB(240, 171, 0);    // #F0AB00
    public static final RGB STATUS_DANGER = new RGB(201, 25, 11);     // #C9190B
    public static final RGB STATUS_INFO = new RGB(43, 154, 243);      // #2B9AF3

    private OpenShiftColors() {
    }
}
