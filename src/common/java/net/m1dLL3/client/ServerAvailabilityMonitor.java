package net.m1dLL3.client;

import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.server.network.EventLoopGroupHolder;

import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/** Uses vanilla's status protocol and DNS/SRV resolution off the client thread. */
final class ServerAvailabilityMonitor {
    private static final ThreadPoolExecutor WORKER = new ThreadPoolExecutor(
            0, 1, 30, TimeUnit.SECONDS, new SynchronousQueue<>(), runnable -> {
        Thread thread = new Thread(runnable, "AutoConnect status probe");
        thread.setDaemon(true);
        return thread;
    });

    private ServerAvailabilityMonitor() {}

    static Future<Boolean> check(String address) {
        FutureTask<Boolean> task = new FutureTask<>(() -> ping(address));
        try {
            WORKER.execute(task);
        } catch (RejectedExecutionException exception) {
            // A previous resolver may still be blocked. Do not queue unbounded work.
            task.cancel(false);
        }
        return task;
    }

    private static boolean ping(String address) {
        ServerStatusPinger pinger = new ServerStatusPinger();
        AtomicBoolean responded = new AtomicBoolean();
        ServerData data = new ServerData(address, address, ServerData.Type.OTHER);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        try {
            pinger.pingServer(data, () -> {}, () -> responded.set(true), EventLoopGroupHolder.remote(false));
            while (!responded.get() && System.nanoTime() - deadline < 0 && !Thread.currentThread().isInterrupted()) {
                pinger.tick();
                Thread.sleep(50);
            }
            return responded.get();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception exception) {
            return false;
        } finally {
            pinger.removeAll();
        }
    }
}
