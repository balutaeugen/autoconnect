package net.m1dLL3.client;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public final class AutoConnectClothConfigScreenFactory {
    private final AutoConnectConfig config = AutoConnectConfig.get();

    public Screen getConfigScreen(Screen parent) {
        List<ServerProfile> removedProfiles = new ArrayList<>();
        String[] newAddress = {""};
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.translatable("title.autoconnect.config"))
                .transparentBackground()
                .setSavingRunnable(() -> {
                    removedProfiles.forEach(config::removeProfile);
                    config.ensureProfile(config.serverAddress);
                    config.ensureProfile(newAddress[0]);
                    config.save();
                });

        ConfigEntryBuilder entries = builder.entryBuilder();
        ConfigCategory category = builder.getOrCreateCategory(Component.translatable("category.autoconnect.connection"));

        category.addEntry(entries.startTextDescription(Component.translatable("text.autoconnect.cloth.description")).build());

        category.addEntry(entries.startBooleanToggle(Component.translatable("option.autoconnect.enabled"), config.enabled)
                .setDefaultValue(true)
                .setTooltip(
                        Component.translatable("text.autoconnect.enabled.tooltip"),
                        Component.translatable("text.autoconnect.enabled.description"))
                .setSaveConsumer(value -> config.enabled = value)
                .build());

        category.addEntry(entries.startStrField(Component.translatable("option.autoconnect.server_address"), config.serverAddress == null ? "" : config.serverAddress)
                .setDefaultValue("")
                .setTooltip(
                        Component.translatable("text.autoconnect.server_address.tooltip"),
                        Component.translatable("text.autoconnect.server_address.blank"),
                        lastServerDescription())
                .setSaveConsumer(value -> config.serverAddress = value == null ? "" : value.trim())
                .build());

        category.addEntry(entries.startBooleanToggle(Component.translatable("option.autoconnect.follow_manual_joins"), config.followManualJoins)
                .setDefaultValue(true)
                .setTooltip(Component.translatable("text.autoconnect.follow_manual_joins"))
                .setSaveConsumer(value -> config.followManualJoins = value)
                .build());

        var retryOnFailure = entries.startBooleanToggle(Component.translatable("option.autoconnect.retry_on_failure"), config.retryOnFailure)
                .setDefaultValue(false)
                .setTooltip(
                        Component.translatable("text.autoconnect.retry_on_failure.tooltip"),
                        Component.translatable("text.autoconnect.retry_on_failure.description"))
                .setSaveConsumer(value -> config.retryOnFailure = value)
                .build();
        category.addEntry(retryOnFailure);

        category.addEntry(entries.startIntField(Component.translatable("option.autoconnect.retry_count"), config.retryCount)
                .setDefaultValue(0)
                .setMin(0)
                .setMax(AutoConnectConfig.MAX_RETRY_COUNT)
                .setRequirement(retryOnFailure::getValue)
                .setTooltip(
                        Component.translatable("text.autoconnect.retry_count.description"),
                        Component.translatable("text.autoconnect.retry_count.example"))
                .setSaveConsumer(value -> config.retryCount = Math.max(0, value))
                .build());

        category.addEntry(entries.startIntField(Component.translatable("option.autoconnect.retry_delay_seconds"), config.retryDelaySeconds)
                .setDefaultValue(3)
                .setMin(0)
                .setMax(AutoConnectConfig.MAX_RETRY_DELAY_SECONDS)
                .setRequirement(retryOnFailure::getValue)
                .setTooltip(
                        Component.translatable("text.autoconnect.retry_delay_seconds.tooltip"),
                        Component.translatable("text.autoconnect.retry_delay_seconds.description"))
                .setSaveConsumer(value -> config.retryDelaySeconds = Math.max(0, value))
                .build());

        category.addEntry(entries.startBooleanToggle(Component.translatable("option.autoconnect.intelligent_retry"), config.intelligentRetry)
                .setDefaultValue(true)
                .setTooltip(Component.translatable("text.autoconnect.intelligent_retry"))
                .setSaveConsumer(value -> config.intelligentRetry = value)
                .build());
        category.addEntry(entries.startBooleanToggle(Component.translatable("option.autoconnect.check_availability"), config.checkServerAvailability)
                .setDefaultValue(true)
                .setTooltip(Component.translatable("text.autoconnect.check_availability"))
                .setSaveConsumer(value -> config.checkServerAvailability = value)
                .build());
        category.addEntry(entries.startBooleanToggle(Component.translatable("option.autoconnect.retry_unknown"), config.retryUnknownFailures)
                .setDefaultValue(false)
                .setSaveConsumer(value -> config.retryUnknownFailures = value)
                .build());
        category.addEntry(entries.startEnumSelector(Component.translatable("option.autoconnect.backoff"), RetrySettings.Backoff.class, config.backoff)
                .setDefaultValue(RetrySettings.Backoff.FIXED)
                .setSaveConsumer(value -> config.backoff = value)
                .build());
        category.addEntry(entries.startIntField(Component.translatable("option.autoconnect.max_retry_delay"), config.maxRetryDelaySeconds)
                .setDefaultValue(AutoConnectConfig.MAX_RETRY_DELAY_SECONDS)
                .setMin(0).setMax(AutoConnectConfig.MAX_RETRY_DELAY_SECONDS)
                .setSaveConsumer(value -> config.maxRetryDelaySeconds = value)
                .build());

        ConfigCategory profiles = builder.getOrCreateCategory(Component.translatable("category.autoconnect.profiles"));
        profiles.addEntry(entries.startTextDescription(Component.translatable("text.autoconnect.profiles")).build());
        profiles.addEntry(entries.startStrField(Component.translatable("option.autoconnect.add_profile"), "")
                .setDefaultValue("")
                .setSaveConsumer(value -> newAddress[0] = value)
                .build());
        for (ServerProfile profile : config.profiles) {
            ConfigCategory profileCategory = builder.getOrCreateCategory(Component.translatable(
                    "category.autoconnect.profile", profile.name, profile.address));
            addProfileEntries(profileCategory, entries, profile, removedProfiles);
        }

        return builder.build();
    }

    private void addProfileEntries(ConfigCategory category, ConfigEntryBuilder entries, ServerProfile profile, List<ServerProfile> removedProfiles) {
        category.addEntry(entries.startStrField(Component.translatable("option.autoconnect.profile_name"), profile.name)
                .setDefaultValue(profile.address)
                .setSaveConsumer(value -> profile.name = value)
                .build());
        category.addEntry(entries.startBooleanToggle(Component.translatable("option.autoconnect.profile_override_retry"), profile.overrideRetrySettings)
                .setDefaultValue(false)
                .setSaveConsumer(value -> profile.overrideRetrySettings = value)
                .build());
        category.addEntry(entries.startBooleanToggle(Component.translatable("option.autoconnect.retry_on_failure"), profile.retryOnFailure)
                .setDefaultValue(false)
                .setSaveConsumer(value -> profile.retryOnFailure = value)
                .build());
        category.addEntry(entries.startIntField(Component.translatable("option.autoconnect.retry_count"), profile.retryCount)
                .setDefaultValue(0).setMin(0).setMax(AutoConnectConfig.MAX_RETRY_COUNT)
                .setSaveConsumer(value -> profile.retryCount = value)
                .build());
        category.addEntry(entries.startIntField(Component.translatable("option.autoconnect.retry_delay_seconds"), profile.retryDelaySeconds)
                .setDefaultValue(3).setMin(0).setMax(AutoConnectConfig.MAX_RETRY_DELAY_SECONDS)
                .setSaveConsumer(value -> profile.retryDelaySeconds = value)
                .build());
        category.addEntry(entries.startBooleanToggle(Component.translatable("option.autoconnect.intelligent_retry"), profile.intelligentRetry)
                .setDefaultValue(true)
                .setSaveConsumer(value -> profile.intelligentRetry = value)
                .build());
        category.addEntry(entries.startBooleanToggle(Component.translatable("option.autoconnect.check_availability"), profile.checkServerAvailability)
                .setDefaultValue(true)
                .setTooltip(Component.translatable("text.autoconnect.check_availability"))
                .setSaveConsumer(value -> profile.checkServerAvailability = value)
                .build());
        category.addEntry(entries.startBooleanToggle(Component.translatable("option.autoconnect.retry_unknown"), profile.retryUnknownFailures)
                .setDefaultValue(false)
                .setSaveConsumer(value -> profile.retryUnknownFailures = value)
                .build());
        category.addEntry(entries.startEnumSelector(Component.translatable("option.autoconnect.backoff"), RetrySettings.Backoff.class, profile.backoff)
                .setDefaultValue(RetrySettings.Backoff.FIXED)
                .setSaveConsumer(value -> profile.backoff = value)
                .build());
        category.addEntry(entries.startIntField(Component.translatable("option.autoconnect.max_retry_delay"), profile.maxRetryDelaySeconds)
                .setDefaultValue(AutoConnectConfig.MAX_RETRY_DELAY_SECONDS)
                .setMin(0).setMax(AutoConnectConfig.MAX_RETRY_DELAY_SECONDS)
                .setSaveConsumer(value -> profile.maxRetryDelaySeconds = value)
                .build());
        category.addEntry(entries.startBooleanToggle(Component.translatable("option.autoconnect.remove_profile"), false)
                .setDefaultValue(false)
                .setSaveConsumer(value -> { if (value) removedProfiles.add(profile); })
                .build());
    }

    private Component lastServerDescription() {
        if (config.lastServerAddress == null || config.lastServerAddress.isBlank()) {
            return Component.translatable("text.autoconnect.last_server.none");
        }

        return Component.translatable("text.autoconnect.last_server.value", config.lastServerAddress);
    }
}
