package com.zappapps.k8shift.ui.dialog;

import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Dialog;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.MessageBox;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

/**
 * Prompts for an OAuth bearer token before connecting with a kubeconfig.
 * Cluster URL, CA, and context still come from the kubeconfig file.
 * <p>
 * Two modes:
 * <ul>
 *   <li><b>First encounter</b> ({@code tokenRequired=false}): empty token is allowed and means
 *       this cluster does not need OAuth (e.g. DigitalOcean).</li>
 *   <li><b>Known OAuth cluster</b> ({@code tokenRequired=true}): token is required
 *       (e.g. AWS EKS).</li>
 * </ul>
 */
public final class OauthTokenDialog extends Dialog {

    /**
     * Outcome of the OAuth token dialog.
     */
    public enum Outcome {
        /** User closed / cancelled — do not connect, do not update preferences. */
        CANCELLED,
        /** User confirmed with an empty token — no OAuth needed for this cluster. */
        NO_TOKEN,
        /** User confirmed with a non-empty bearer token. */
        TOKEN
    }

    /**
     * Dialog result: outcome plus optional token value.
     */
    public static final class Result {
        private final Outcome outcome;
        private final String token;

        private Result(Outcome outcome, String token) {
            this.outcome = outcome;
            this.token = token;
        }

        public static Result cancelled() {
            return new Result(Outcome.CANCELLED, null);
        }

        public static Result noToken() {
            return new Result(Outcome.NO_TOKEN, null);
        }

        public static Result token(String value) {
            return new Result(Outcome.TOKEN, value);
        }

        public Outcome getOutcome() {
            return outcome;
        }

        /** Bearer token when {@link #getOutcome()} is {@link Outcome#TOKEN}; otherwise null. */
        public String getToken() {
            return token;
        }

        public boolean isCancelled() {
            return outcome == Outcome.CANCELLED;
        }
    }

    private Result result = Result.cancelled();
    private final boolean tokenRequired;
    private final String kubeConfigPath;
    private final String serverUrl;

    public OauthTokenDialog(Shell parent, boolean tokenRequired, String kubeConfigPath, String serverUrl) {
        super(parent, SWT.DIALOG_TRIM | SWT.APPLICATION_MODAL | SWT.RESIZE);
        this.tokenRequired = tokenRequired;
        this.kubeConfigPath = kubeConfigPath;
        this.serverUrl = serverUrl;
        setText(tokenRequired ? "OAuth token required" : "OAuth token (optional)");
    }

    public Result open() {
        Shell parent = getParent();
        Shell shell = new Shell(parent, getStyle());
        shell.setText(getText());
        shell.setLayout(new GridLayout(1, false));

        Label intro = new Label(shell, SWT.WRAP);
        if (tokenRequired) {
            intro.setText(
                    "This cluster requires an OAuth bearer token (for example AWS EKS). "
                            + "Paste a token to connect. Server URL and certificates still come "
                            + "from the kubeconfig file.");
        } else {
            intro.setText(
                    "First time connecting to this cluster. "
                            + "Paste an OAuth token if needed (e.g. AWS EKS). "
                            + "Leave empty if the kubeconfig already authenticates "
                            + "(e.g. DigitalOcean). Your choice is remembered for this cluster.");
        }
        GridData introData = new GridData(SWT.FILL, SWT.TOP, true, false);
        introData.widthHint = 440;
        intro.setLayoutData(introData);

        if (serverUrl != null && !serverUrl.isBlank()) {
            Label serverLabel = new Label(shell, SWT.WRAP);
            serverLabel.setText("API server:\n" + serverUrl);
            GridData serverData = new GridData(SWT.FILL, SWT.TOP, true, false);
            serverData.widthHint = 440;
            serverLabel.setLayoutData(serverData);
        }

        if (kubeConfigPath != null && !kubeConfigPath.isBlank()) {
            Label pathLabel = new Label(shell, SWT.WRAP);
            pathLabel.setText("Kubeconfig:\n" + kubeConfigPath);
            GridData pathData = new GridData(SWT.FILL, SWT.TOP, true, false);
            pathData.widthHint = 440;
            pathLabel.setLayoutData(pathData);
        }

        Label hint = new Label(shell, SWT.WRAP);
        hint.setText(
                tokenRequired
                        ? "Tip: aws eks get-token … or your identity-provider token."
                        : "Tip: leave blank for DO/kubeconfig auth; paste a token for EKS.");
        GridData hintData = new GridData(SWT.FILL, SWT.TOP, true, false);
        hintData.widthHint = 440;
        hint.setLayoutData(hintData);

        Label tokenLabel = new Label(shell, SWT.NONE);
        tokenLabel.setText(tokenRequired ? "OAuth token:" : "OAuth token (optional):");

        Text tokenText = new Text(shell, SWT.BORDER | SWT.MULTI | SWT.WRAP | SWT.V_SCROLL);
        GridData tokenData = new GridData(SWT.FILL, SWT.FILL, true, true);
        tokenData.widthHint = 440;
        tokenData.heightHint = 80;
        tokenText.setLayoutData(tokenData);

        Composite buttons = new Composite(shell, SWT.NONE);
        buttons.setLayoutData(new GridData(SWT.RIGHT, SWT.CENTER, true, false));
        GridLayout buttonLayout = new GridLayout(2, true);
        buttonLayout.marginWidth = 0;
        buttonLayout.marginHeight = 0;
        buttons.setLayout(buttonLayout);

        Button cancel = new Button(buttons, SWT.PUSH);
        cancel.setText("Cancel");
        cancel.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        cancel.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                result = Result.cancelled();
                shell.close();
            }
        });

        Button connect = new Button(buttons, SWT.PUSH);
        connect.setText("Connect");
        connect.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        shell.setDefaultButton(connect);
        connect.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                String token = normalizeToken(tokenText.getText());
                if (token == null || token.isEmpty()) {
                    if (tokenRequired) {
                        MessageBox box = new MessageBox(shell, SWT.ICON_WARNING | SWT.OK);
                        box.setText("Token required");
                        box.setMessage(
                                "This cluster is configured to require an OAuth token. "
                                        + "Paste a non-empty token to connect.");
                        box.open();
                        return;
                    }
                    result = Result.noToken();
                    shell.close();
                    return;
                }
                result = Result.token(token);
                shell.close();
            }
        });

        shell.setMinimumSize(500, 300);
        shell.pack();
        shell.setSize(Math.max(shell.getSize().x, 540), Math.max(shell.getSize().y, 320));
        centerOnParent(shell, parent);
        shell.open();

        Display display = parent.getDisplay();
        while (!shell.isDisposed()) {
            if (!display.readAndDispatch()) {
                display.sleep();
            }
        }

        return result != null ? result : Result.cancelled();
    }

    /**
     * First-time cluster discovery: empty token allowed.
     */
    public static Result promptFirstTime(Shell parent, String kubeConfigPath, String serverUrl) {
        return new OauthTokenDialog(parent, false, kubeConfigPath, serverUrl).open();
    }

    /**
     * Known OAuth-required cluster: token mandatory.
     */
    public static Result promptRequired(Shell parent, String kubeConfigPath, String serverUrl) {
        return new OauthTokenDialog(parent, true, kubeConfigPath, serverUrl).open();
    }

    static String normalizeToken(String raw) {
        if (raw == null) {
            return "";
        }
        String token = raw.trim();
        if (token.regionMatches(true, 0, "Bearer ", 0, 7)) {
            token = token.substring(7).trim();
        }
        return token;
    }

    private static void centerOnParent(Shell shell, Shell parent) {
        if (parent == null || parent.isDisposed()) {
            return;
        }
        Rectangle parentBounds = parent.getBounds();
        Rectangle shellBounds = shell.getBounds();
        int x = parentBounds.x + (parentBounds.width - shellBounds.width) / 2;
        int y = parentBounds.y + (parentBounds.height - shellBounds.height) / 2;
        shell.setLocation(Math.max(0, x), Math.max(0, y));
    }
}
