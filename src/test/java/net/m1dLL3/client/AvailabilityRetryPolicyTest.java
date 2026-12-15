package net.m1dLL3.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static net.m1dLL3.client.DisconnectReasonClassifier.Reason.*;

class AvailabilityRetryPolicyTest {
    @Test void statusChecksAreLimitedToOfflineFailures() {
        assertTrue(AvailabilityRetryPolicy.shouldProbe(true, OFFLINE));
        assertFalse(AvailabilityRetryPolicy.shouldProbe(false, OFFLINE));
        assertFalse(AvailabilityRetryPolicy.shouldProbe(true, PERMANENT));
        assertFalse(AvailabilityRetryPolicy.shouldProbe(true, FULL));
    }

    @Test void positiveResponseConnectsAndSilentServersFallBack() {
        assertTrue(AvailabilityRetryPolicy.shouldConnect(true, 1));
        assertFalse(AvailabilityRetryPolicy.shouldConnect(false, 1));
        assertFalse(AvailabilityRetryPolicy.shouldConnect(false, 2));
        assertTrue(AvailabilityRetryPolicy.shouldConnect(false, 3));
    }
}
