package com.zappapps.k8shift.ui;

import com.zappapps.k8shift.logic.context.AppContext;
import com.zappapps.k8shift.ui.jobs.UiJobs;
import com.zappapps.k8shift.ui.shell.MainShell;
import lombok.extern.log4j.Log4j2;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

/**
 * Runnable entry point for the k8shift SWT/JFace desktop console.
 *
 * <pre>
 *   ./gradlew :k8shift-ui:run
 * </pre>
 */
@Log4j2
public final class K8ShiftApplication {

    private K8ShiftApplication() {
    }

    public static void main(String[] args) {
        log.info("Starting k8shift UI");
        Display display = new Display();
        AppContext appContext = new AppContext();
        MainShell mainShell = null;
        try {
            mainShell = new MainShell(display, appContext);
            mainShell.open();
            Shell shell = mainShell.getShell();
            while (!shell.isDisposed()) {
                if (!display.readAndDispatch()) {
                    display.sleep();
                }
            }
        } catch (Exception ex) {
            log.error("Fatal UI error", ex);
            throw ex;
        } finally {
            if (mainShell != null) {
                try {
                    mainShell.close();
                } catch (Exception ex) {
                    log.warn("Error closing main shell: {}", ex.getMessage());
                }
            }
            appContext.close();
            UiJobs.shutdown();
            if (!display.isDisposed()) {
                display.dispose();
            }
            log.info("k8shift UI stopped");
        }
    }
}
