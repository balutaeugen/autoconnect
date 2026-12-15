package net.m1dLL3.client;

/** A silent status endpoint must not permanently prevent ordinary login attempts. */
final class AvailabilityRetryPolicy {
    static final int MAX_PROBES_PER_RETRY = 3;
    static final long PROBE_TIMEOUT_MILLIS = 8000;
    static final long PROBE_INTERVAL_MILLIS = 5000;

    static boolean shouldProbe(boolean enabled, DisconnectReasonClassifier.Reason reason) {
        return enabled && reason == DisconnectReasonClassifier.Reason.OFFLINE;
    }

    static boolean shouldConnect(boolean responded, int completedProbes) {
        return responded || completedProbes >= MAX_PROBES_PER_RETRY;
    }
}
