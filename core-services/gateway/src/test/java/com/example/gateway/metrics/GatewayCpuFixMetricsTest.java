package com.example.gateway.metrics;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GatewayCpuFixMetricsTest {

    @Test
    void recordsAndDrainsCounters() {
        GatewayCpuFixMetrics metrics = new GatewayCpuFixMetrics();

        metrics.recordCustomAsyncSkipped();
        metrics.recordCustomAsyncPublishAttempt();
        metrics.recordCustomAsyncPublishSuccess();
        metrics.recordCustomAsyncPublishFailure();
        metrics.recordCustomAsyncPublishAttempt();

        assertThat(metrics.drainCustomAsyncSkippedSinceLastReport()).isEqualTo(1);
        assertThat(metrics.drainCustomAsyncPublishAttemptsSinceLastReport()).isEqualTo(2);
        assertThat(metrics.drainCustomAsyncPublishSuccessSinceLastReport()).isEqualTo(1);
        assertThat(metrics.drainCustomAsyncPublishFailureSinceLastReport()).isEqualTo(1);

        assertThat(metrics.drainCustomAsyncSkippedSinceLastReport()).isZero();
        assertThat(metrics.drainCustomAsyncPublishAttemptsSinceLastReport()).isZero();
    }
}