package com.zappapps.k8shift.ui.jobs;

import org.eclipse.swt.widgets.Display;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Background work helpers that marshal results back to the SWT UI thread.
 */
public final class UiJobs {

    private static final AtomicInteger THREAD_SEQ = new AtomicInteger();

    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool(new ThreadFactory() {
        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "k8shift-ui-" + THREAD_SEQ.incrementAndGet());
            t.setDaemon(true);
            return t;
        }
    });

    private UiJobs() {
    }

    public static <T> void run(
            Display display,
            Supplier<T> backgroundWork,
            Consumer<T> onSuccess,
            Consumer<Throwable> onError) {
        EXECUTOR.submit(() -> {
            try {
                T result = backgroundWork.get();
                if (display.isDisposed()) {
                    return;
                }
                display.asyncExec(() -> {
                    if (!display.isDisposed()) {
                        onSuccess.accept(result);
                    }
                });
            } catch (Throwable ex) {
                if (display.isDisposed()) {
                    return;
                }
                display.asyncExec(() -> {
                    if (!display.isDisposed()) {
                        onError.accept(ex);
                    }
                });
            }
        });
    }

    public static void shutdown() {
        EXECUTOR.shutdownNow();
    }
}
