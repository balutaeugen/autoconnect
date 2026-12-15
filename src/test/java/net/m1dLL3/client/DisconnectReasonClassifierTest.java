package net.m1dLL3.client;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static net.m1dLL3.client.DisconnectReasonClassifier.Reason.*;

class DisconnectReasonClassifierTest {
    @Test void structuredReasonsDoNotDependOnLanguage() {
        assertEquals(PERMANENT, DisconnectReasonClassifier.classify(List.of("multiplayer.disconnect.not_whitelisted"), "localized"));
        assertEquals(FULL, DisconnectReasonClassifier.classify(List.of("multiplayer.disconnect.server_full"), ""));
        assertEquals(TRANSIENT, DisconnectReasonClassifier.classify(List.of("disconnect.timeout"), ""));
        assertEquals(OFFLINE, DisconnectReasonClassifier.classify(List.of("multiplayer.disconnect.server_shutdown"), ""));
    }

    @Test void nestedPermanentFailureWinsOverTransientFailure() {
        assertEquals(PERMANENT, DisconnectReasonClassifier.classify(
                List.of("disconnect.timeout", "disconnect.loginfailedinfo.invalidsession"), "Connection timed out"));
    }

    @Test void literalMessagesAndUnknownPolicy() {
        assertEquals(OFFLINE, DisconnectReasonClassifier.classify(List.of(), "Connection refused: getsockopt"));
        assertEquals(PERMANENT, DisconnectReasonClassifier.classify(List.of(), "You are not whitelisted on this server!"));
        assertEquals(UNKNOWN, DisconnectReasonClassifier.classify(List.of(), "Custom server message"));
        assertFalse(DisconnectReasonClassifier.allowsRetry(UNKNOWN, false));
        assertTrue(DisconnectReasonClassifier.allowsRetry(UNKNOWN, true));
        assertFalse(DisconnectReasonClassifier.allowsRetry(PERMANENT, true));
    }
}
