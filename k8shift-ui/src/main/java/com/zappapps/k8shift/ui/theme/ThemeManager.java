package com.zappapps.k8shift.ui.theme;

import com.zappapps.k8shift.commons.util.StatusColors;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.graphics.FontData;
import org.eclipse.swt.widgets.Display;

/**
 * Owns SWT Color/Font resources for the dark OpenShift-inspired theme.
 */
public final class ThemeManager implements AutoCloseable {

    private final Display display;

    private Color bgGlobal;
    private Color bgSidebar;
    private Color bgTopbar;
    private Color bgContent;
    private Color bgTable;
    private Color bgTableHeader;
    private Color bgSelected;
    private Color bgHover;
    private Color accentRed;
    private Color accentBlue;
    private Color textPrimary;
    private Color textSecondary;
    private Color textMuted;
    private Color textOnAccent;
    private Color border;
    private Color statusSuccess;
    private Color statusWarning;
    private Color statusDanger;
    private Color statusInfo;

    private Font fontDefault;
    private Font fontBold;
    private Font fontTitle;
    private Font fontSmall;

    private boolean disposed;

    public ThemeManager(Display display) {
        this.display = display;
        createColors();
        createFonts();
    }

    private void createColors() {
        bgGlobal = new Color(display, OpenShiftColors.BG_GLOBAL);
        bgSidebar = new Color(display, OpenShiftColors.BG_SIDEBAR);
        bgTopbar = new Color(display, OpenShiftColors.BG_TOPBAR);
        bgContent = new Color(display, OpenShiftColors.BG_CONTENT);
        bgTable = new Color(display, OpenShiftColors.BG_TABLE);
        bgTableHeader = new Color(display, OpenShiftColors.BG_TABLE_HEADER);
        bgSelected = new Color(display, OpenShiftColors.BG_SELECTED);
        bgHover = new Color(display, OpenShiftColors.BG_HOVER);
        accentRed = new Color(display, OpenShiftColors.ACCENT_RED);
        accentBlue = new Color(display, OpenShiftColors.ACCENT_BLUE);
        textPrimary = new Color(display, OpenShiftColors.TEXT_PRIMARY);
        textSecondary = new Color(display, OpenShiftColors.TEXT_SECONDARY);
        textMuted = new Color(display, OpenShiftColors.TEXT_MUTED);
        textOnAccent = new Color(display, OpenShiftColors.TEXT_ON_ACCENT);
        border = new Color(display, OpenShiftColors.BORDER);
        statusSuccess = new Color(display, OpenShiftColors.STATUS_SUCCESS);
        statusWarning = new Color(display, OpenShiftColors.STATUS_WARNING);
        statusDanger = new Color(display, OpenShiftColors.STATUS_DANGER);
        statusInfo = new Color(display, OpenShiftColors.STATUS_INFO);
    }

    private void createFonts() {
        FontData base = display.getSystemFont().getFontData()[0];
        String name = base.getName();
        int height = base.getHeight();

        fontDefault = new Font(display, name, height, SWT.NORMAL);
        fontBold = new Font(display, name, height, SWT.BOLD);
        fontTitle = new Font(display, name, height + 2, SWT.BOLD);
        fontSmall = new Font(display, name, Math.max(8, height - 1), SWT.NORMAL);
    }

    public Color getBgGlobal() {
        return bgGlobal;
    }

    public Color getBgSidebar() {
        return bgSidebar;
    }

    public Color getBgTopbar() {
        return bgTopbar;
    }

    public Color getBgContent() {
        return bgContent;
    }

    public Color getBgTable() {
        return bgTable;
    }

    public Color getBgTableHeader() {
        return bgTableHeader;
    }

    public Color getBgSelected() {
        return bgSelected;
    }

    public Color getBgHover() {
        return bgHover;
    }

    public Color getAccentRed() {
        return accentRed;
    }

    public Color getAccentBlue() {
        return accentBlue;
    }

    public Color getTextPrimary() {
        return textPrimary;
    }

    public Color getTextSecondary() {
        return textSecondary;
    }

    public Color getTextMuted() {
        return textMuted;
    }

    public Color getTextOnAccent() {
        return textOnAccent;
    }

    public Color getBorder() {
        return border;
    }

    public Color getStatusSuccess() {
        return statusSuccess;
    }

    public Color getStatusWarning() {
        return statusWarning;
    }

    public Color getStatusDanger() {
        return statusDanger;
    }

    public Color getStatusInfo() {
        return statusInfo;
    }

    public Font getFontDefault() {
        return fontDefault;
    }

    public Font getFontBold() {
        return fontBold;
    }

    public Font getFontTitle() {
        return fontTitle;
    }

    public Font getFontSmall() {
        return fontSmall;
    }

    public Color colorForStatus(String status) {
        StatusColors cat = StatusColors.fromResourceStatus(status);
        return switch (cat) {
            case SUCCESS -> statusSuccess;
            case WARNING -> statusWarning;
            case DANGER -> statusDanger;
            case INFO -> statusInfo;
            default -> textMuted;
        };
    }

    @Override
    public void close() {
        if (disposed) {
            return;
        }
        disposed = true;
        dispose(bgGlobal, bgSidebar, bgTopbar, bgContent, bgTable, bgTableHeader,
                bgSelected, bgHover, accentRed, accentBlue, textPrimary, textSecondary,
                textMuted, textOnAccent, border, statusSuccess, statusWarning, statusDanger, statusInfo);
        dispose(fontDefault, fontBold, fontTitle, fontSmall);
    }

    private static void dispose(Color... colors) {
        for (Color c : colors) {
            if (c != null && !c.isDisposed()) {
                c.dispose();
            }
        }
    }

    private static void dispose(Font... fonts) {
        for (Font f : fonts) {
            if (f != null && !f.isDisposed()) {
                f.dispose();
            }
        }
    }
}
