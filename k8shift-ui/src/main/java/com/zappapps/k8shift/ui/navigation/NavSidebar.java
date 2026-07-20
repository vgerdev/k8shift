package com.zappapps.k8shift.ui.navigation;

import com.zappapps.k8shift.ui.theme.ThemeManager;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MouseAdapter;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.events.PaintEvent;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Dark left navigation sidebar mimicking the OpenShift web console.
 */
public final class NavSidebar {

    public static final int WIDTH = 220;

    private final ThemeManager theme;
    private final Composite root;
    private final Map<NavItem, Composite> itemRows = new EnumMap<>(NavItem.class);
    private NavItem selected = NavItem.HOME;
    private Consumer<NavItem> selectionListener;

    public NavSidebar(Composite parent, ThemeManager theme) {
        this.theme = theme;
        root = new Composite(parent, SWT.NONE);
        root.setBackground(theme.getBgSidebar());
        GridLayout layout = new GridLayout(1, true);
        layout.marginWidth = 0;
        layout.marginHeight = 8;
        layout.verticalSpacing = 2;
        root.setLayout(layout);

        Label brand = new Label(root, SWT.NONE);
        brand.setText("  k8shift");
        brand.setFont(theme.getFontTitle());
        brand.setForeground(theme.getAccentRed());
        brand.setBackground(theme.getBgSidebar());
        GridData brandData = new GridData(SWT.FILL, SWT.CENTER, true, false);
        brandData.heightHint = 40;
        brand.setLayoutData(brandData);

        Label section = createSectionLabel("Navigation");
        section.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        for (NavItem item : NavItem.values()) {
            createNavRow(item);
        }

        // spacer
        Label spacer = new Label(root, SWT.NONE);
        spacer.setBackground(theme.getBgSidebar());
        spacer.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
    }

    public Control getControl() {
        return root;
    }

    public void setSelectionListener(Consumer<NavItem> listener) {
        this.selectionListener = listener;
    }

    public NavItem getSelected() {
        return selected;
    }

    public void select(NavItem item) {
        if (item == null || item == selected) {
            return;
        }
        selected = item;
        refreshSelection();
        if (selectionListener != null) {
            selectionListener.accept(item);
        }
    }

    private Label createSectionLabel(String text) {
        Label label = new Label(root, SWT.NONE);
        label.setText("  " + text.toUpperCase());
        label.setFont(theme.getFontSmall());
        label.setForeground(theme.getTextMuted());
        label.setBackground(theme.getBgSidebar());
        return label;
    }

    private void createNavRow(NavItem item) {
        Composite row = new Composite(root, SWT.NONE);
        row.setBackground(theme.getBgSidebar());
        GridData gd = new GridData(SWT.FILL, SWT.CENTER, true, false);
        gd.heightHint = 36;
        row.setLayoutData(gd);
        GridLayout rowLayout = new GridLayout(2, false);
        rowLayout.marginWidth = 12;
        rowLayout.marginHeight = 6;
        row.setLayout(rowLayout);

        Label icon = new Label(row, SWT.NONE);
        icon.setText(item.getIconGlyph());
        icon.setForeground(theme.getTextSecondary());
        icon.setBackground(theme.getBgSidebar());

        Label text = new Label(row, SWT.NONE);
        text.setText(item.getLabel());
        text.setFont(theme.getFontDefault());
        text.setForeground(theme.getTextPrimary());
        text.setBackground(theme.getBgSidebar());
        text.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        MouseAdapter click = new MouseAdapter() {
            @Override
            public void mouseUp(MouseEvent e) {
                select(item);
            }
        };
        row.addMouseListener(click);
        icon.addMouseListener(click);
        text.addMouseListener(click);

        row.addPaintListener(this::paintRowAccent);

        itemRows.put(item, row);
    }

    private void paintRowAccent(PaintEvent e) {
        Composite row = (Composite) e.widget;
        NavItem item = findItem(row);
        if (item == null) {
            return;
        }
        GC gc = e.gc;
        Rectangle bounds = row.getClientArea();
        if (item == selected) {
            gc.setBackground(theme.getBgHover());
            gc.fillRectangle(bounds);
            gc.setBackground(theme.getAccentRed());
            gc.fillRectangle(0, 0, 3, bounds.height);
        }
    }

    private NavItem findItem(Composite row) {
        for (Map.Entry<NavItem, Composite> entry : itemRows.entrySet()) {
            if (entry.getValue() == row) {
                return entry.getKey();
            }
        }
        return null;
    }

    private void refreshSelection() {
        for (Map.Entry<NavItem, Composite> entry : itemRows.entrySet()) {
            Composite row = entry.getValue();
            if (row.isDisposed()) {
                continue;
            }
            boolean sel = entry.getKey() == selected;
            row.setBackground(sel ? theme.getBgHover() : theme.getBgSidebar());
            for (Control child : row.getChildren()) {
                child.setBackground(sel ? theme.getBgHover() : theme.getBgSidebar());
                if (child instanceof Label label) {
                    label.setForeground(sel ? theme.getTextPrimary() : theme.getTextSecondary());
                    if (sel) {
                        label.setFont(theme.getFontBold());
                    } else {
                        label.setFont(theme.getFontDefault());
                    }
                }
            }
            row.redraw();
        }
        root.layout(true, true);
    }

    public Point computeSize() {
        return root.computeSize(WIDTH, SWT.DEFAULT);
    }
}
