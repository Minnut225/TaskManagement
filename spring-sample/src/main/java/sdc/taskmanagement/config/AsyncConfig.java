package sdc.taskmanagement.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Async executor configuration for background jobs.
 * @version 1.0
 * @author Thanh
 */
@Configuration
@EnableAsync
@EnableScheduling
public class AsyncConfig {

    /**
     * <PRE>
     * 1.Function name:
     *    emailTaskExecutor
     *
     * 2.The outline:
     *         Configure thread pool for async email dispatch.
     *
     * 3.Function explanation:
     *         - Build a dedicated thread pool for email operations.
     *         - Set prefix for easier tracing in logs.
     *         - Expose executor bean for @Async usage.
     *
     * 4.Remark:
     *         Keep pool small to avoid provider burst traffic.
     *
     * </PRE>
     * @return executor used by async email dispatch service
     */
    @Bean(name = "emailTaskExecutor")
    public Executor emailTaskExecutor() {
        ThreadPoolTaskExecutor taskExecutor = new ThreadPoolTaskExecutor();
        taskExecutor.setCorePoolSize(2);
        taskExecutor.setMaxPoolSize(5);
        taskExecutor.setQueueCapacity(100);
        taskExecutor.setThreadNamePrefix("email-async-");
        taskExecutor.initialize();
        return taskExecutor;
    }

    /**
     * <PRE>
     * 1.Function name:
     *    announcementTaskExecutor
     *
     * 2.The outline:
     *         Configure thread pool for async announcement processing.
     *
     * 3.Function explanation:
     *         - Build a dedicated thread pool for announcement jobs.
     *         - Set thread prefix for operation tracing.
     *         - Expose executor bean for @Async usage.
     *
     * 4.Remark:
     *         Separate executor avoids contention with outbound email dispatch.
     *
     * </PRE>
     * @return executor used by async announcement service
     */
    @Bean(name = "announcementTaskExecutor")
    public Executor announcementTaskExecutor() {
        ThreadPoolTaskExecutor taskExecutor = new ThreadPoolTaskExecutor();
        taskExecutor.setCorePoolSize(2);
        taskExecutor.setMaxPoolSize(5);
        taskExecutor.setQueueCapacity(100);
        taskExecutor.setThreadNamePrefix("announcement-async-");
        taskExecutor.initialize();
        return taskExecutor;
    }
}

