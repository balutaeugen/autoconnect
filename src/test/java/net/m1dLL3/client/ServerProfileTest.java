package net.m1dLL3.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ServerProfileTest {
    @Test
    void migratesBothLegacyAddressesWithoutChangingRetryDefaults() {
        TestConfig config = new TestConfig();
        config.configVersion = 1;
        config.serverAddress = " example.org ";
        config.lastServerAddress = "other.example.org";
        config.retryOnFailure = true;
        config.retryCount = 5;
        config.retryDelaySeconds = 7;
        assertTrue(config.sanitize());
        assertEquals(2, config.profiles.size());
        assertEquals("example.org", config.connectAddress());
        assertEquals(new RetrySettings(true, 5, 7, RetrySettings.Backoff.FIXED, 300), config.retrySettings());
        assertFalse(config.profileFor("example.org").overrideRetrySettings);
        assertFalse(config.sanitize());
    }

    @Test
    void profileOverridesOnlyWhenSelectedAndEnabled() {
        TestConfig config = new TestConfig();
        config.retryOnFailure = false;
        ServerProfile first = config.ensureProfile("first.example.org");
        config.ensureProfile("second.example.org");
        first.overrideRetrySettings = true;
        first.retryOnFailure = true;
        first.retryCount = 2;
        first.retryDelaySeconds = 5;
        first.backoff = RetrySettings.Backoff.EXPONENTIAL;
        config.serverAddress = first.address;
        var counter = new AutoConnectRetryCounters().autoConnect();
        counter.recordAttempt();
        assertTrue(counter.canAttempt(config));
        assertEquals(5000, config.retrySettings().delayMillis(1));
        assertEquals(10000, config.retrySettings().delayMillis(2));
        config.serverAddress = "second.example.org";
        assertFalse(counter.canAttempt(config));
        config.serverAddress = first.address;
        first.overrideRetrySettings = false;
        assertFalse(counter.canAttempt(config));
    }

    @Test
    void manualJoinCanPreserveDefaultAndRemembersOtherServers() {
        TestConfig config = new TestConfig();
        config.useServerForAutoConnect("first.example.org");
        config.followManualJoins = false;
        config.rememberManualJoin("second.example.org");
        assertEquals("first.example.org", config.connectAddress());
        assertEquals("second.example.org", config.lastServerAddress);
        assertNotNull(config.profileFor("second.example.org"));
        assertSame(config.profileFor("first.example.org"), config.ensureProfile(" FIRST.example.org "));
        config.followManualJoins = true;
        config.rememberManualJoin("second.example.org");
        assertEquals("second.example.org", config.connectAddress());
    }

    @Test
    void removalClearsMatchingAddressesAndRejectsInvalidProfiles() {
        TestConfig config = new TestConfig();
        config.sanitize();
        config.useServerForAutoConnect("first.example.org");
        assertNull(config.ensureProfile("bad address"));
        config.removeProfile(config.profileFor("first.example.org"));
        assertEquals("", config.connectAddress());
        assertTrue(config.profiles.isEmpty());
        assertFalse(config.sanitize());
    }

    @Test
    void retryDelaysAreBoundedAndHandleZeroAndLargeAttemptCounts() {
        assertEquals(5000, new RetrySettings(true, 9, 5, RetrySettings.Backoff.FIXED, 60).delayMillis(9));
        assertEquals(15000, new RetrySettings(true, 9, 5, RetrySettings.Backoff.LINEAR, 60).delayMillis(3));
        assertEquals(60000, new RetrySettings(true, 99, 5, RetrySettings.Backoff.EXPONENTIAL, 60).delayMillis(99));
        assertEquals(0, new RetrySettings(true, 99, 0, RetrySettings.Backoff.EXPONENTIAL, 60).delayMillis(99));
        assertEquals(300000, new RetrySettings(true, 1000, 300, null, -1).delayMillis(Integer.MAX_VALUE));
    }

    @Test
    void intelligentRetryCanBeOverriddenPerProfile() {
        TestConfig config = new TestConfig();
        ServerProfile profile = config.ensureProfile("example.org");
        config.serverAddress = profile.address;
        profile.intelligentRetry = false;
        profile.retryUnknownFailures = true;
        assertTrue(config.intelligentRetryEnabled());
        assertFalse(config.retryUnknownFailuresEnabled());
        profile.overrideRetrySettings = true;
        assertFalse(config.intelligentRetryEnabled());
        assertTrue(config.retryUnknownFailuresEnabled());
    }

    private static final class TestConfig extends AutoConnectConfigBase {
        @Override public void save() {}
    }
}
