package com.example.gateway.filters;

import com.example.gateway.filters.error.ErrorFilter;
import com.example.gateway.filters.post.CustomAsyncFilter;
import com.example.gateway.filters.post.PostEventLogFilter;
import com.example.gateway.filters.post.PostHookFilter;
import com.example.gateway.filters.post.ResponseEnhancementFilter;
import com.example.gateway.filters.pre.AuthPreCheckFilter;
import com.example.gateway.filters.pre.CorrelationIdFilter;
import com.example.gateway.filters.pre.PreHookFilter;
import com.example.gateway.filters.pre.RbacPreCheckFilter;
import com.example.gateway.filters.pre.RequestStartTimeFilter;
import com.example.gateway.ratelimiters.RateLimiterConfiguration;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.core.Ordered;
import org.springframework.cloud.gateway.filter.factory.rewrite.ModifyRequestBodyGatewayFilterFactory;
import org.springframework.cloud.gateway.filter.factory.rewrite.ModifyResponseBodyGatewayFilterFactory;
import org.springframework.kafka.core.KafkaTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class FilterOrderAndMetadataTest {

    @Test
    void globalFiltersExposeStableOrder() {
        assertThat(new ErrorFilter().getOrder()).isEqualTo(Ordered.HIGHEST_PRECEDENCE + 1);
        assertThat(new RequestStartTimeFilter().getOrder()).isZero();
        assertThat(new PostHookFilter().getOrder()).isEqualTo(Ordered.LOWEST_PRECEDENCE - 3);
        assertThat(new ResponseEnhancementFilter().getOrder()).isEqualTo(Ordered.LOWEST_PRECEDENCE - 4);
        @SuppressWarnings("unchecked")
        CustomAsyncFilter customAsyncFilter = new CustomAsyncFilter(new ObjectMapper(), mock(KafkaTemplate.class));
        assertThat(customAsyncFilter.getOrder()).isEqualTo(Ordered.LOWEST_PRECEDENCE - 2);
        PostEventLogFilter postEventLogFilter = new PostEventLogFilter(
                mock(com.example.gateway.utils.EventLoggerUtil.class),
                mock(ModifyResponseBodyGatewayFilterFactory.class));
        assertThat(postEventLogFilter.getOrder()).isEqualTo(Ordered.LOWEST_PRECEDENCE - 1);
        assertThat(new CorrelationIdFilter(
                mock(ModifyRequestBodyGatewayFilterFactory.class),
                mock(com.example.gateway.filters.pre.helpers.CorrelationIdFilterHelper.class),
                mock(com.example.gateway.filters.pre.helpers.CorrIdFormDataFilterHelper.class)).getOrder()).isEqualTo(1);
        assertThat(new AuthPreCheckFilter(
                mock(ModifyRequestBodyGatewayFilterFactory.class),
                mock(com.example.gateway.filters.pre.helpers.AuthPreCheckFilterHelper.class),
                new com.example.gateway.config.ApplicationProperties()).getOrder()).isEqualTo(2);
        assertThat(new RbacPreCheckFilter(
                mock(ModifyRequestBodyGatewayFilterFactory.class),
                java.util.List.of(), new com.example.gateway.config.ApplicationProperties()).getOrder()).isEqualTo(3);
        assertThat(new PreHookFilter(
                mock(ModifyRequestBodyGatewayFilterFactory.class),
                mock(com.example.gateway.filters.pre.helpers.PreHookFilterHelper.class)).getOrder()).isEqualTo(3);
    }

    @Test
    void rateLimiterConfiguration_declaresKeyResolverBeans() {
        RateLimiterConfiguration configuration = new RateLimiterConfiguration(
                mock(ModifyRequestBodyGatewayFilterFactory.class), new ObjectMapper());
        assertThat(configuration.ipKeyResolver()).isNotNull();
        assertThat(configuration.userKeyResolver()).isNotNull();
    }
}