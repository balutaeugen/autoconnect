package net.m1dLL3.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.Future;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.CancellationException;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class AutoConnectState {
    private static final Logger LOGGER = Logger.getLogger("AutoConnect");
    private static final AutoConnectRetryCounters RETRY_COUNTERS = new AutoConnectRetryCounters();

    private static DisconnectReasonClassifier.Reason lastFailure = DisconnectReasonClassifier.Reason.UNKNOWN;
    private static String activeAddress = "";
    private static long retryAtMillis = -1L;
    private static Future<Boolean> availabilityProbe;
    private static long probeDeadlineMillis;
    private static int completedProbes;
    private static boolean connectionAttemptInProgress;
    private static boolean connectedSuccessfully;
    private static boolean automaticRetryAllowedForActiveAttempt = true;
    private static AutoConnectRetryCounters.AttemptCounter activeAttemptCounter = RETRY_COUNTERS.autoConnect();

    private AutoConnectState() {
    }

    public static void resetAttempts() {
        RETRY_COUNTERS.reset();
        lastFailure = DisconnectReasonClassifier.Reason.UNKNOWN;
        activeAddress = "";
        activeAttemptCounter = RETRY_COUNTERS.autoConnect();
        connectionAttemptInProgress = false;
        connectedSuccessfully = false;
        automaticRetryAllowedForActiveAttempt = true;
        cancelAutomaticRetry();
    }

    public static boolean tryConnect(JoinMultiplayerScreen screen) {
        cancelAutomaticRetry();

        if (connectedSuccessfully) {
            return false;
        }

        AutoConnectConfig config = AutoConnectConfig.get();
        AutoConnectRetryCounters.AttemptCounter attemptCounter = RETRY_COUNTERS.autoConnect();
        if (!canRetry(config, attemptCounter)) {
            return false;
        }

        return connect(screen, config, attemptCounter, true);
    }

    public static boolean reconnectManually(JoinMultiplayerScreen screen) {
        cancelAutomaticRetry();

        AutoConnectConfig config = AutoConnectConfig.get();
        if (!canUseAutoConnect(config)) {
            return false;
        }

        RETRY_COUNTERS.reconnect().reset();
        return connect(screen, config, RETRY_COUNTERS.reconnect(), false);
    }

    public static void beginManualConnectionAttempt() {
        cancelAutomaticRetry();
        RETRY_COUNTERS.manualJoin().reset();
        beginConnectionAttempt(RETRY_COUNTERS.manualJoin(), false);
    }

    private static void beginConnectionAttempt(
            AutoConnectRetryCounters.AttemptCounter attemptCounter,
            boolean automaticRetryAllowed) {
        activeAttemptCounter = attemptCounter;
        lastFailure = DisconnectReasonClassifier.Reason.UNKNOWN;
        connectionAttemptInProgress = true;
        connectedSuccessfully = false;
        automaticRetryAllowedForActiveAttempt = automaticRetryAllowed;
    }

    private static boolean connect(
            JoinMultiplayerScreen screen,
            AutoConnectConfig config,
            AutoConnectRetryCounters.AttemptCounter attemptCounter,
            boolean automaticRetryAllowed) {
        String configuredAddress = config.connectAddress();
        if (!AutoConnectServerAddress.isUsable(configuredAddress)) {
            showInvalidAddressFeedback(configuredAddress);
            return false;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ServerData target = new ServerData(configuredAddress, configuredAddress, ServerData.Type.OTHER);
        ServerAddress address = ServerAddress.parseString(target.ip);
        attemptCounter.recordAttempt();
        beginConnectionAttempt(attemptCounter, automaticRetryAllowed);
        activeAddress = target.ip;
        config.rememberServer(target.ip);
        ConnectScreen.startConnecting(screen, minecraft, address, target, false, null);
        return true;
    }

    public static void markConnectedSuccessfullyIfAttempting() {
        if (!connectionAttemptInProgress) {
            return;
        }

        connectionAttemptInProgress = false;
        connectedSuccessfully = true;
        cancelAutomaticRetry();
    }

    public static void markConnectionAttemptFailed(Component reason) {
        if (!connectionAttemptInProgress) {
            automaticRetryAllowedForActiveAttempt = false;
            cancelAutomaticRetry();
            return;
        }
        connectionAttemptInProgress = false;
        lastFailure = MinecraftDisconnectReason.classify(reason);
    }

    private static boolean failureAllowsRetry(AutoConnectConfig config) {
        return activeAddress.equals(config.connectAddress())
                && (!config.intelligentRetryEnabled()
                    || DisconnectReasonClassifier.allowsRetry(lastFailure, config.retryUnknownFailuresEnabled()));
    }

    public static void prepareDisconnectedRetry() {
        if (!automaticRetryAllowedForActiveAttempt || !failureAllowsRetry(AutoConnectConfig.get())) {
            cancelAutomaticRetry();
            return;
        }

        AutoConnectConfig config = AutoConnectConfig.get();
        if (!canRetry(config, activeAttemptCounter)) {
            cancelAutomaticRetry();
            return;
        }

        if (retryAtMillis >= 0L) return;
        retryAtMillis = System.currentTimeMillis() + config.retrySettings().delayMillis(activeAttemptCounter.attempts());
    }

    public static void cancelAutomaticRetry() {
        retryAtMillis = -1L;
        if (availabilityProbe != null) {
            availabilityProbe.cancel(true);
            availabilityProbe = null;
        }
        completedProbes = 0;
    }

    public static void tickDisconnectedRetry(JoinMultiplayerScreen screen) {
        if (retryAtMillis < 0L) {
            return;
        }

        AutoConnectConfig config = AutoConnectConfig.get();
        if (!failureAllowsRetry(config) || !canRetry(config, activeAttemptCounter)
                || !automaticRetryAllowedForActiveAttempt) {
            cancelAutomaticRetry();
            return;
        }

        if (availabilityProbe != null) {
            if (!availabilityProbe.isDone() && System.currentTimeMillis() < probeDeadlineMillis) return;
            boolean responded = false;
            try {
                if (availabilityProbe.isDone()) responded = availabilityProbe.get();
                else availabilityProbe.cancel(true);
            } catch (ExecutionException | CancellationException ignored) {
                // No positive status response; bounded fallback below.
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                cancelAutomaticRetry();
                return;
            }
            availabilityProbe = null;
            completedProbes++;
            if (AvailabilityRetryPolicy.shouldConnect(responded, completedProbes)) {
                retryDisconnected(screen);
            } else {
                retryAtMillis = System.currentTimeMillis() + AvailabilityRetryPolicy.PROBE_INTERVAL_MILLIS;
            }
            return;
        }

        if (millisUntilRetry() > 0L) return;
        if (AvailabilityRetryPolicy.shouldProbe(config.availabilityCheckEnabled(), lastFailure)) {
            availabilityProbe = ServerAvailabilityMonitor.check(activeAddress);
            probeDeadlineMillis = System.currentTimeMillis() + AvailabilityRetryPolicy.PROBE_TIMEOUT_MILLIS;
        } else {
            retryDisconnected(screen);
        }
    }

    public static Component disconnectedRetryMessage() {
        if (availabilityProbe != null) {
            return Component.translatable("text.autoconnect.checking_availability");
        }
        long seconds = disconnectedRetrySeconds();
        if (completedProbes > 0) {
            return Component.translatable("text.autoconnect.availability_countdown", seconds);
        }
        if (seconds == 0L) {
            return Component.translatable("text.autoconnect.reconnecting");
        }

        return Component.translatable("text.autoconnect.reconnect_countdown", seconds);
    }

    public static long disconnectedRetrySeconds() {
        return Math.max(0L, (millisUntilRetry() + 999L) / 1000L);
    }

    public static boolean shouldShowDisconnectedControls() {
        return canUseAutoConnect(AutoConnectConfig.get());
    }

    public static boolean shouldShowDisconnectedRetryStatus() {
        AutoConnectConfig config = AutoConnectConfig.get();
        return !connectedSuccessfully
                && automaticRetryAllowedForActiveAttempt
                && failureAllowsRetry(config)
                && config.retrySettings().enabled()
                && canRetry(config, activeAttemptCounter);
    }

    private static boolean canRetry(AutoConnectConfig config, AutoConnectRetryCounters.AttemptCounter attemptCounter) {
        if (!canUseAutoConnect(config)) {
            return false;
        }

        if (!AutoConnectServerAddress.isUsable(config.connectAddress())) {
            return false;
        }

        return attemptCounter.canAttempt(config);
    }

    private static boolean canUseAutoConnect(AutoConnectConfig config) {
        return config.enabled && !config.connectAddress().isBlank();
    }

    private static boolean retryDisconnected(JoinMultiplayerScreen screen) {
        cancelAutomaticRetry();

        AutoConnectConfig config = AutoConnectConfig.get();
        if (!failureAllowsRetry(config) || !canRetry(config, activeAttemptCounter)) {
            return false;
        }

        return connect(screen, config, activeAttemptCounter, true);
    }

    private static long millisUntilRetry() {
        return retryAtMillis - System.currentTimeMillis();
    }

    private static void showInvalidAddressFeedback(String address) {
        Component message = Component.translatable("text.autoconnect.server_address.invalid", address);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && trySetOverlayMessage(minecraft, message)) {
            return;
        }

        LOGGER.warning("AutoConnect saved server address is invalid: " + address);
    }

    private static boolean trySetOverlayMessage(Minecraft minecraft, Component message) {
        try {
            minecraft.gui.getClass().getMethod("setOverlayMessage", Component.class, boolean.class)
                    .invoke(minecraft.gui, message, false);
            return true;
        } catch (NoSuchMethodException | IllegalAccessException exception) {
            LOGGER.log(Level.FINE, "Minecraft overlay message API is unavailable.", exception);
            return false;
        } catch (InvocationTargetException exception) {
            LOGGER.log(Level.FINE, "Failed to show AutoConnect invalid-address feedback.", exception);
            return false;
        }
    }
}
