package net.m1dLL3.client;

import java.util.Collection;
import java.util.Locale;
import java.util.Set;

final class DisconnectReasonClassifier {
    enum Reason { TRANSIENT, OFFLINE, FULL, PERMANENT, UNKNOWN }

    private static final Set<String> STOP = Set.of(
            "disconnect.loginfailed", "disconnect.loginfailedinfo", "disconnect.loginfailedinfo.invalidsession",
            "disconnect.loginfailedinfo.serversunavailable", "multiplayer.disconnect.unverified_username",
            "multiplayer.disconnect.banned", "multiplayer.disconnect.banned.reason",
            "multiplayer.disconnect.banned.expiration", "multiplayer.disconnect.not_whitelisted",
            "multiplayer.disconnect.outdated_client", "multiplayer.disconnect.outdated_server",
            "multiplayer.disconnect.incompatible", "multiplayer.disconnect.duplicate_login",
            "disconnect.quitting", "multiplayer.disconnect.kicked", "disconnect.invalid_player_data",
            "multiplayer.disconnect.invalid_player_data", "multiplayer.disconnect.illegal_characters");
    private static final Set<String> OFFLINE = Set.of("disconnect.unknownhost", "multiplayer.disconnect.server_shutdown");
    private static final Set<String> TRANSIENT = Set.of("disconnect.timeout", "disconnect.endofstream");

    static Reason classify(Collection<String> keys, String message) {
        // Permanent reasons win even when nested inside a generic connection error.
        if (keys.stream().anyMatch(key -> STOP.contains(key) || key.startsWith("disconnect.loginfailedinfo.")))
            return Reason.PERMANENT;
        if (keys.contains("multiplayer.disconnect.server_full")) return Reason.FULL;
        if (keys.stream().anyMatch(OFFLINE::contains)) return Reason.OFFLINE;
        if (keys.stream().anyMatch(TRANSIENT::contains)) return Reason.TRANSIENT;

        String text = message == null ? "" : message.toLowerCase(Locale.ROOT);
        if (text.contains("you are banned") || text.contains("you have been banned")
                || text.contains("not whitelisted") || text.contains("not white-listed")
                || text.contains("invalid session") || text.contains("failed to verify username")
                || text.contains("outdated client") || text.contains("outdated server")
                || text.contains("incompatible version") || text.contains("authentication failed"))
            return Reason.PERMANENT;
        if (text.contains("server is full") || text.contains("server full")) return Reason.FULL;
        if (text.contains("connection refused") || text.contains("unknown host")
                || text.contains("no route to host") || text.contains("server restarting")
                || text.contains("server is restarting")) return Reason.OFFLINE;
        if (text.contains("connection timed out") || text.contains("read timed out")
                || text.contains("connection reset") || text.contains("network is unreachable"))
            return Reason.TRANSIENT;
        return Reason.UNKNOWN;
    }

    static boolean allowsRetry(Reason reason, boolean retryUnknown) {
        return switch (reason) {
            case TRANSIENT, OFFLINE, FULL -> true;
            case PERMANENT -> false;
            case UNKNOWN -> retryUnknown;
        };
    }
}
