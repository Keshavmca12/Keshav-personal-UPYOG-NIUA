package com.example.gateway.config;

import com.example.gateway.metrics.GatewayCpuFixMetrics;
import com.example.gateway.utils.UserAuthCache;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GatewayCpuFixDiagnosticsTest {

    @Mock
    private UserAuthCache userAuthCache;
    @Mock
    private GatewayCpuFixMetrics metrics;

    @Test
    void logStartupBanner_andPeriodicSummary_runWithoutError() {
        GatewayCpuFixDiagnostics diagnostics = new GatewayCpuFixDiagnostics(
                userAuthCache,
                metrics,
                List.of(" /user/_logout ", "/other"),
                300L,
                10_000L,
                5_000L);

        diagnostics.logStartupBanner();

        when(userAuthCache.snapshotStats()).thenReturn(new UserAuthCache.StatsSnapshot(0, 0.5, 0, 0));
        when(metrics.drainCustomAsyncSkippedSinceLastReport()).thenReturn(1L);
        when(metrics.drainCustomAsyncPublishAttemptsSinceLastReport()).thenReturn(2L);
        when(metrics.drainCustomAsyncPublishSuccessSinceLastReport()).thenReturn(3L);
        when(metrics.drainCustomAsyncPublishFailureSinceLastReport()).thenReturn(4L);

        diagnostics.logPeriodicSummary();

        verify(userAuthCache).snapshotStats();
        verify(metrics).drainCustomAsyncSkippedSinceLastReport();
    }
}