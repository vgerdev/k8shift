package com.zappapps.k8shift.ui.content;

import com.zappapps.k8shift.commons.model.ResourceKind;
import com.zappapps.k8shift.commons.model.ResourceSummary;
import com.zappapps.k8shift.ui.theme.ThemeManager;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;

import java.util.List;

/**
 * Tabular resource list similar to the OpenShift console resource tables.
 */
public final class ResourceTablePage {

    private final ThemeManager theme;
    private final Composite root;
    private final Label titleLabel;
    private final Label countLabel;
    private final Table table;
    private ResourceKind kind = ResourceKind.POD;

    public ResourceTablePage(Composite parent, ThemeManager theme) {
        this.theme = theme;
        root = new Composite(parent, SWT.NONE);
        root.setBackground(theme.getBgContent());
        GridLayout layout = new GridLayout(1, true);
        layout.marginWidth = 16;
        layout.marginHeight = 12;
        layout.verticalSpacing = 8;
        root.setLayout(layout);

        Composite header = new Composite(root, SWT.NONE);
        header.setBackground(theme.getBgContent());
        header.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        GridLayout headerLayout = new GridLayout(2, false);
        headerLayout.marginWidth = 0;
        headerLayout.marginHeight = 0;
        header.setLayout(headerLayout);

        titleLabel = new Label(header, SWT.NONE);
        titleLabel.setText("Resources");
        titleLabel.setFont(theme.getFontTitle());
        titleLabel.setForeground(theme.getTextPrimary());
        titleLabel.setBackground(theme.getBgContent());
        titleLabel.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        countLabel = new Label(header, SWT.NONE);
        countLabel.setText("0 items");
        countLabel.setForeground(theme.getTextMuted());
        countLabel.setBackground(theme.getBgContent());

        table = new Table(root, SWT.BORDER | SWT.FULL_SELECTION | SWT.MULTI | SWT.V_SCROLL | SWT.H_SCROLL);
        table.setHeaderVisible(true);
        table.setLinesVisible(true);
        table.setBackground(theme.getBgTable());
        table.setForeground(theme.getTextPrimary());
        table.setHeaderBackground(theme.getBgTableHeader());
        table.setHeaderForeground(theme.getTextSecondary());
        table.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

        createColumnsFor(ResourceKind.POD);
    }

    public Control getControl() {
        return root;
    }

    public void setKind(ResourceKind kind) {
        this.kind = kind == null ? ResourceKind.POD : kind;
        titleLabel.setText(this.kind.getPlural());
        recreateColumns();
    }

    public void setResources(List<ResourceSummary> resources) {
        table.removeAll();
        if (resources == null || resources.isEmpty()) {
            countLabel.setText("0 items");
            TableItem empty = new TableItem(table, SWT.NONE);
            empty.setText(0, "No resources found");
            empty.setForeground(theme.getTextMuted());
            return;
        }
        countLabel.setText(resources.size() + (resources.size() == 1 ? " item" : " items"));
        for (ResourceSummary r : resources) {
            TableItem item = new TableItem(table, SWT.NONE);
            fillRow(item, r);
            item.setForeground(theme.getTextPrimary());
            item.setBackground(theme.getBgTable());
        }
        for (TableColumn col : table.getColumns()) {
            col.pack();
            if (col.getWidth() < 80) {
                col.setWidth(80);
            }
        }
    }

    public void setError(String message) {
        table.removeAll();
        countLabel.setText("Error");
        TableItem item = new TableItem(table, SWT.NONE);
        item.setText(0, message != null ? message : "Unknown error");
        item.setForeground(theme.getStatusDanger());
    }

    public void setLoading() {
        table.removeAll();
        countLabel.setText("Loading…");
        TableItem item = new TableItem(table, SWT.NONE);
        item.setText(0, "Loading resources…");
        item.setForeground(theme.getTextMuted());
    }

    private void recreateColumns() {
        for (TableColumn col : table.getColumns()) {
            col.dispose();
        }
        createColumnsFor(kind);
        table.removeAll();
    }

    private void createColumnsFor(ResourceKind kind) {
        switch (kind) {
            case POD -> {
                col("Name", 220);
                col("Namespace", 120);
                col("Status", 100);
                col("Ready", 70);
                col("Restarts", 70);
                col("Node", 140);
                col("Age", 70);
            }
            case DEPLOYMENT -> {
                col("Name", 220);
                col("Namespace", 120);
                col("Status", 100);
                col("Ready", 80);
                col("Replicas", 80);
                col("Age", 70);
            }
            case SERVICE -> {
                col("Name", 220);
                col("Namespace", 120);
                col("Type", 100);
                col("Cluster IP", 120);
                col("Ports", 140);
                col("Age", 70);
            }
            case ROUTE -> {
                col("Name", 200);
                col("Namespace", 120);
                col("Status", 100);
                col("Host", 220);
                col("Service", 140);
                col("Age", 70);
            }
            default -> {
                col("Name", 220);
                col("Namespace", 120);
                col("Status", 100);
                col("Ready", 80);
                col("Age", 70);
            }
        }
    }

    private void col(String title, int width) {
        TableColumn column = new TableColumn(table, SWT.NONE);
        column.setText(title);
        column.setWidth(width);
    }

    private void fillRow(TableItem item, ResourceSummary r) {
        switch (kind) {
            case POD -> item.setText(new String[]{
                    nz(r.getName()),
                    nz(r.getNamespace()),
                    nz(r.getStatus()),
                    nz(r.getReady()),
                    nz(r.getExtra("restarts")),
                    nz(r.getExtra("node")),
                    nz(r.getAge())
            });
            case DEPLOYMENT -> item.setText(new String[]{
                    nz(r.getName()),
                    nz(r.getNamespace()),
                    nz(r.getStatus()),
                    nz(r.getReady()),
                    nz(r.getExtra("replicas")),
                    nz(r.getAge())
            });
            case SERVICE -> item.setText(new String[]{
                    nz(r.getName()),
                    nz(r.getNamespace()),
                    nz(r.getExtra("type")),
                    nz(r.getExtra("clusterIP")),
                    nz(r.getExtra("ports")),
                    nz(r.getAge())
            });
            case ROUTE -> item.setText(new String[]{
                    nz(r.getName()),
                    nz(r.getNamespace()),
                    nz(r.getStatus()),
                    nz(r.getExtra("host")),
                    nz(r.getExtra("service")),
                    nz(r.getAge())
            });
            default -> item.setText(new String[]{
                    nz(r.getName()),
                    nz(r.getNamespace()),
                    nz(r.getStatus()),
                    nz(r.getReady()),
                    nz(r.getAge())
            });
        }
    }

    private static String nz(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
