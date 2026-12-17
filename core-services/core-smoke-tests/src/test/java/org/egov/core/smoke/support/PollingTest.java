package org.egov.core.smoke.support;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("unit")
class PollingTest {

    @Test
    void until_succeedsWhenProbeEventuallyTrue() {
        AtomicBoolean ready = new AtomicBoolean(false);
        new Thread(() -> {
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            ready.set(true);
        }).start();

        Polling.until(ready::get, Duration.ofSeconds(2), Duration.ofMillis(50));
        assertThat(ready).isTrue();
    }

    @Test
    void until_timesOutWhenProbeStaysFalse() {
        assertThatThrownBy(() -> Polling.until(() -> false, Duration.ofMillis(300), Duration.ofMillis(50)))
                .isInstanceOf(org.awaitility.core.ConditionTimeoutException.class);
    }

    @Test
    void until_defaultTimeoutDelegatesToOverload() {
        AtomicBoolean ready = new AtomicBoolean(true);
        Polling.until(ready::get);
        assertThat(ready).isTrue();
    }
}