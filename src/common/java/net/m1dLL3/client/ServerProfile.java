package net.m1dLL3.client;

final class ServerProfile {
    String address = "";
    String name = "";
    boolean overrideRetrySettings;
    boolean retryOnFailure;
    boolean intelligentRetry = true;
    boolean checkServerAvailability = true;
    boolean retryUnknownFailures;
    int retryCount;
    int retryDelaySeconds = 3;
    RetrySettings.Backoff backoff = RetrySettings.Backoff.FIXED;
    int maxRetryDelaySeconds = AutoConnectConfigBase.MAX_RETRY_DELAY_SECONDS;

    ServerProfile() {}

    ServerProfile(String address, RetrySettings defaults) {
        this.address = address;
        this.name = address;
        retryOnFailure = defaults.enabled();
        retryCount = defaults.count();
        retryDelaySeconds = defaults.initialDelaySeconds();
        backoff = defaults.backoff();
        maxRetryDelaySeconds = defaults.maxDelaySeconds();
    }

    RetrySettings retrySettings() {
        return new RetrySettings(retryOnFailure, retryCount, retryDelaySeconds, backoff, maxRetryDelaySeconds);
    }

    boolean sanitize() {
        String normalizedAddress = AutoConnectServerAddress.normalize(address);
        String normalizedName = name == null || name.isBlank() ? normalizedAddress : name.trim();
        RetrySettings settings = retrySettings();
        boolean changed = !normalizedAddress.equals(address) || !normalizedName.equals(name)
                || retryCount != settings.count() || retryDelaySeconds != settings.initialDelaySeconds()
                || backoff != settings.backoff() || maxRetryDelaySeconds != settings.maxDelaySeconds();
        address = normalizedAddress;
        name = normalizedName;
        retryCount = settings.count();
        retryDelaySeconds = settings.initialDelaySeconds();
        backoff = settings.backoff();
        maxRetryDelaySeconds = settings.maxDelaySeconds();
        return changed;
    }
}
