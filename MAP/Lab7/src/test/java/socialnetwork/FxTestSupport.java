package socialnetwork;

import javafx.application.Platform;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Starts one headless JavaFX runtime and runs assertions on its application thread. */
public final class FxTestSupport {
    private static boolean started;

    private static synchronized void start() throws InterruptedException {
        if (started) return;
        CountDownLatch latch = new CountDownLatch(1);
        Platform.startup(latch::countDown);
        assertTrue(latch.await(20, TimeUnit.SECONDS));
        Platform.setImplicitExit(false);
        started = true;
    }

    public static <T> T run(Callable<T> action) throws Exception {
        start();
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(20, TimeUnit.SECONDS);
    }
}
