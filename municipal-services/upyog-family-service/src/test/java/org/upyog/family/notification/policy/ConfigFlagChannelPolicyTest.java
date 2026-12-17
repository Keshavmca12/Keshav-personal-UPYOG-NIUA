package org.upyog.family.notification.policy;

import org.junit.jupiter.api.Test;
import org.upyog.family.notification.config.NotificationSettings;
import org.upyog.family.notification.model.NotificationChannelType;
import org.upyog.family.notification.model.NotificationContext;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigFlagChannelPolicyTest {

    @Test
    void returnsEmptyWhenNotificationsDisabled() {
        NotificationSettings settings = new NotificationSettings();
        settings.setEnabled(false);
        settings.setSmsEnabled(true);
        ConfigFlagChannelPolicy policy = new ConfigFlagChannelPolicy(settings);

        assertTrue(policy.channelsFor(NotificationContext.builder().build()).isEmpty());
    }

    @Test
    void returnsEmptyWhenSettingsNull() {
        assertTrue(new ConfigFlagChannelPolicy(null).channelsFor(NotificationContext.builder().build()).isEmpty());
    }

    @Test
    void exposesOnlyEnabledChannels() {
        NotificationSettings settings = new NotificationSettings();
        settings.setEnabled(true);
        settings.setSmsEnabled(true);
        settings.setEmailEnabled(false);
        settings.setUserEventEnabled(true);
        ConfigFlagChannelPolicy policy = new ConfigFlagChannelPolicy(settings);

        assertEquals(EnumSet.of(NotificationChannelType.SMS, NotificationChannelType.EVENT),
                policy.channelsFor(NotificationContext.builder().build()));
    }
}