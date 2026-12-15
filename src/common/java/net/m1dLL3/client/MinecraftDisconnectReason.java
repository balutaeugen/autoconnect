package net.m1dLL3.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.HashSet;
import java.util.Set;

final class MinecraftDisconnectReason {
    static DisconnectReasonClassifier.Reason classify(Component component) {
        Set<String> keys = new HashSet<>();
        collect(component, keys, 0);
        return DisconnectReasonClassifier.classify(keys, component == null ? "" : component.getString());
    }

    private static void collect(Component component, Set<String> keys, int depth) {
        if (component == null || depth >= 16) return;
        if (component.getContents() instanceof TranslatableContents translated) {
            keys.add(translated.getKey());
            for (Object argument : translated.getArgs()) {
                if (argument instanceof Component nested) collect(nested, keys, depth + 1);
            }
        }
        for (Component sibling : component.getSiblings()) collect(sibling, keys, depth + 1);
    }
}
