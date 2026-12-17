package org.upyog.family.notification.policy;

import org.junit.jupiter.api.Test;
import org.upyog.family.notification.config.NotificationSettings;
import org.upyog.family.notification.model.NotificationChannelType;
import org.upyog.family.notification.model.NotificationContext;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IntersectingChannelPolicyTest {

    @Test
    void combinesConfigFlagsWithMdmsSelection() {
        ConfigFlagChannelPolicy configPolicy = mock(ConfigFlagChannelPolicy.class);
        MdmsChannelCatalog catalog = mock(MdmsChannelCatalog.class);
        NotificationSettings settings = new NotificationSettings();
        settings.setMdmsFallbackToConfig(false);
        when(configPolicy.channelsFor(any())).thenReturn(EnumSet.of(
                NotificationChannelType.SMS, NotificationChannelType.EMAIL, NotificationChannelType.EVENT));
        when(catalog.select(any())).thenReturn(ChannelSelection.selected(EnumSet.of(
                NotificationChannelType.SMS, NotificationChannelType.EVENT)));

        IntersectingChannelPolicy policy = new IntersectingChannelPolicy(configPolicy, catalog, settings);
        Set<NotificationChannelType> channels = policy.channelsFor(NotificationContext.builder().tenantId("pg.citya").build());

        assertEquals(EnumSet.of(NotificationChannelType.SMS, NotificationChannelType.EVENT), channels);
    }

    @Test
    void fallsBackToConfigWhenMdmsUnavailable() {
        ConfigFlagChannelPolicy configPolicy = mock(ConfigFlagChannelPolicy.class);
        MdmsChannelCatalog catalog = mock(MdmsChannelCatalog.class);
        NotificationSettings settings = new NotificationSettings();
        settings.setMdmsFallbackToConfig(true);
        Set<NotificationChannelType> configured = EnumSet.of(NotificationChannelType.EMAIL);
        when(configPolicy.channelsFor(any())).thenReturn(configured);
        when(catalog.select(any())).thenReturn(ChannelSelection.unavailable());

        IntersectingChannelPolicy policy = new IntersectingChannelPolicy(configPolicy, catalog, settings);

        assertEquals(configured, policy.channelsFor(NotificationContext.builder().tenantId("pg.citya").build()));
    }
}