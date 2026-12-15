package net.m1dLL3.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

abstract class AutoConnectConfigBase {
    public static final int CURRENT_CONFIG_VERSION = 2;
    public static final int MAX_RETRY_COUNT = 99;
    public static final int MAX_RETRY_DELAY_SECONDS = 300;

    public int configVersion = 1; // Also detects legacy JSON without a version field.
    public boolean enabled = true;
    public String serverAddress = "";
    public String lastServerAddress = "";
    public boolean retryOnFailure = false;
    public int retryCount = 0;
    public int retryDelaySeconds = 3;

    public boolean followManualJoins = true;
    public boolean intelligentRetry = true;
    public boolean checkServerAvailability = true;
    public boolean retryUnknownFailures = false;
    public RetrySettings.Backoff backoff = RetrySettings.Backoff.FIXED;
    public int maxRetryDelaySeconds = MAX_RETRY_DELAY_SECONDS;
    List<ServerProfile> profiles = new ArrayList<>();

    public abstract void save();

    RetrySettings defaultRetrySettings() {
        return new RetrySettings(retryOnFailure, retryCount, retryDelaySeconds, backoff, maxRetryDelaySeconds);
    }

    RetrySettings retrySettings() {
        ServerProfile profile = profileFor(connectAddress());
        return profile != null && profile.overrideRetrySettings ? profile.retrySettings() : defaultRetrySettings();
    }

    boolean intelligentRetryEnabled() {
        ServerProfile profile = profileFor(connectAddress());
        return profile != null && profile.overrideRetrySettings ? profile.intelligentRetry : intelligentRetry;
    }

    boolean availabilityCheckEnabled() {
        ServerProfile profile = profileFor(connectAddress());
        return profile != null && profile.overrideRetrySettings ? profile.checkServerAvailability : checkServerAvailability;
    }

    boolean retryUnknownFailuresEnabled() {
        ServerProfile profile = profileFor(connectAddress());
        return profile != null && profile.overrideRetrySettings ? profile.retryUnknownFailures : retryUnknownFailures;
    }

    ServerProfile profileFor(String address) {
        String normalized = AutoConnectServerAddress.normalize(address);
        if (profiles == null || normalized.isBlank()) return null;
        for (ServerProfile profile : profiles) {
            if (profile != null && normalized.equalsIgnoreCase(profile.address)) return profile;
        }
        return null;
    }

    ServerProfile ensureProfile(String address) {
        if (!AutoConnectServerAddress.isUsable(address)) return null;
        if (profiles == null) profiles = new ArrayList<>();
        ServerProfile existing = profileFor(address);
        if (existing != null) return existing;
        ServerProfile profile = new ServerProfile(AutoConnectServerAddress.normalize(address), defaultRetrySettings());
        profile.intelligentRetry = intelligentRetry;
        profile.checkServerAvailability = checkServerAvailability;
        profile.retryUnknownFailures = retryUnknownFailures;
        profiles.add(profile);
        return profile;
    }

    void removeProfile(ServerProfile profile) {
        if (!profiles.remove(profile)) return;
        if (profile.address.equalsIgnoreCase(serverAddress)) serverAddress = "";
        if (profile.address.equalsIgnoreCase(lastServerAddress)) lastServerAddress = "";
    }

    public void rememberManualJoin(String address) {
        if (followManualJoins) useServerForAutoConnect(address);
        else rememberServer(address);
    }

    public void rememberServer(String address) {
        if (!AutoConnectServerAddress.isUsable(address)) {
            return;
        }

        String trimmedAddress = AutoConnectServerAddress.normalize(address);
        boolean added = profileFor(trimmedAddress) == null;
        ensureProfile(trimmedAddress);
        if (!added && trimmedAddress.equals(lastServerAddress)) {
            return;
        }

        lastServerAddress = trimmedAddress;
        save();
    }

    public void useServerForAutoConnect(String address) {
        if (!AutoConnectServerAddress.isUsable(address)) {
            return;
        }

        String trimmedAddress = AutoConnectServerAddress.normalize(address);
        boolean added = profileFor(trimmedAddress) == null;
        ensureProfile(trimmedAddress);
        if (!added && trimmedAddress.equals(serverAddress) && trimmedAddress.equals(lastServerAddress)) {
            return;
        }

        lastServerAddress = trimmedAddress;
        serverAddress = trimmedAddress;
        save();
    }

    public boolean hasLastServerAddress() {
        return AutoConnectServerAddress.isUsable(lastServerAddress);
    }

    public void clearLastServerAddress() {
        if (lastServerAddress == null || lastServerAddress.isBlank()) {
            lastServerAddress = "";
            return;
        }

        lastServerAddress = "";
        save();
    }

    public void useLastServerForAutoConnect() {
        if (!hasLastServerAddress()) {
            return;
        }

        useServerForAutoConnect(lastServerAddress);
    }

    public String connectAddress() {
        String configuredAddress = AutoConnectServerAddress.normalize(serverAddress);
        if (!configuredAddress.isBlank()) {
            return configuredAddress;
        }

        return hasLastServerAddress() ? AutoConnectServerAddress.normalize(lastServerAddress) : "";
    }

    boolean sanitize() {
        boolean changed = false;
        boolean migrateProfiles = configVersion < 2;
        if (configVersion < CURRENT_CONFIG_VERSION) {
            configVersion = CURRENT_CONFIG_VERSION;
            changed = true;
        }

        if (serverAddress == null) {
            serverAddress = "";
            changed = true;
        } else {
            String sanitizedServerAddress = AutoConnectServerAddress.normalize(serverAddress);
            if (!serverAddress.equals(sanitizedServerAddress)) {
                serverAddress = sanitizedServerAddress;
                changed = true;
            }
        }
        if (lastServerAddress == null) {
            lastServerAddress = "";
            changed = true;
        } else {
            String sanitizedLastServerAddress = AutoConnectServerAddress.normalize(lastServerAddress);
            if (!lastServerAddress.equals(sanitizedLastServerAddress)) {
                lastServerAddress = sanitizedLastServerAddress;
                changed = true;
            }
        }

        int sanitizedRetryCount = Math.max(0, Math.min(MAX_RETRY_COUNT, retryCount));
        if (retryCount != sanitizedRetryCount) {
            retryCount = sanitizedRetryCount;
            changed = true;
        }

        int sanitizedRetryDelaySeconds = Math.max(0, Math.min(MAX_RETRY_DELAY_SECONDS, retryDelaySeconds));
        if (retryDelaySeconds != sanitizedRetryDelaySeconds) {
            retryDelaySeconds = sanitizedRetryDelaySeconds;
            changed = true;
        }

        RetrySettings defaults = defaultRetrySettings();
        if (backoff != defaults.backoff() || maxRetryDelaySeconds != defaults.maxDelaySeconds()) {
            backoff = defaults.backoff();
            maxRetryDelaySeconds = defaults.maxDelaySeconds();
            changed = true;
        }

        if (profiles == null) {
            profiles = new ArrayList<>();
            changed = true;
        }

        var seen = new HashSet<String>();
        var iterator = profiles.iterator();
        while (iterator.hasNext()) {
            ServerProfile profile = iterator.next();
            if (profile == null || !AutoConnectServerAddress.isUsable(profile.address)) {
                iterator.remove();
                changed = true;
                continue;
            }
            changed |= profile.sanitize();
            if (!seen.add(profile.address.toLowerCase(Locale.ROOT))) {
                iterator.remove();
                changed = true;
            }
        }
        if (migrateProfiles) {
            ensureProfile(serverAddress);
            ensureProfile(lastServerAddress);
            changed = true;
        }

        return changed;
    }
}
