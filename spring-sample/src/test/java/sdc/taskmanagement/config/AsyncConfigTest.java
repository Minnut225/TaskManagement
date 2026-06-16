package sdc.taskmanagement.config;

import org.junit.jupiter.api.Test;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

import static org.assertj.core.api.Assertions.assertThat;

class AsyncConfigTest {

    private final AsyncConfig asyncConfig = new AsyncConfig();

    @Test
    void emailTaskExecutor_shouldMatchConfiguredPoolSettings() {
        Executor executor = asyncConfig.emailTaskExecutor();

        assertExecutorSettings(executor, "email-async-");
    }

    @Test
    void announcementTaskExecutor_shouldMatchConfiguredPoolSettings() {
        Executor executor = asyncConfig.announcementTaskExecutor();

        assertExecutorSettings(executor, "announcement-async-");
    }

    private void assertExecutorSettings(Executor executor, String expectedPrefix) {
        assertThat(executor).isInstanceOf(ThreadPoolTaskExecutor.class);

        ThreadPoolTaskExecutor taskExecutor = (ThreadPoolTaskExecutor) executor;
        assertThat(taskExecutor.getCorePoolSize()).isEqualTo(2);
        assertThat(taskExecutor.getMaxPoolSize()).isEqualTo(5);
        assertThat(taskExecutor.getThreadNamePrefix()).isEqualTo(expectedPrefix);
        assertThat(taskExecutor.getThreadPoolExecutor().getQueue().remainingCapacity()).isEqualTo(100);
    }
}

