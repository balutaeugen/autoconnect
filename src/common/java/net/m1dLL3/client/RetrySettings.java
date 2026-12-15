package net.m1dLL3.client;

record RetrySettings(boolean enabled, int count, int initialDelaySeconds, Backoff backoff, int maxDelaySeconds) {
    enum Backoff { FIXED, LINEAR, EXPONENTIAL }

    RetrySettings {
        count = Math.clamp(count, 0, AutoConnectConfigBase.MAX_RETRY_COUNT);
        initialDelaySeconds = Math.clamp(initialDelaySeconds, 0, AutoConnectConfigBase.MAX_RETRY_DELAY_SECONDS);
        backoff = backoff == null ? Backoff.FIXED : backoff;
        maxDelaySeconds = Math.clamp(maxDelaySeconds, initialDelaySeconds, AutoConnectConfigBase.MAX_RETRY_DELAY_SECONDS);
    }

    // failedAttempts includes the initial failed connection; the first retry uses the initial delay.
    long delayMillis(int failedAttempts) {
        int retryIndex = Math.clamp(failedAttempts, 1, AutoConnectConfigBase.MAX_RETRY_COUNT + 1);
        long seconds = switch (backoff) {
            case FIXED -> initialDelaySeconds;
            case LINEAR -> (long) initialDelaySeconds * retryIndex;
            case EXPONENTIAL -> (long) initialDelaySeconds * (1L << Math.min(30, retryIndex - 1));
        };
        return Math.min(seconds, maxDelaySeconds) * 1000L;
    }
}
