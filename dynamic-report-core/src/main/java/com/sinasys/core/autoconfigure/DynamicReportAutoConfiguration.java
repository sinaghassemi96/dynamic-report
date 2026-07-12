package com.sinasys.core.autoconfigure;

import jakarta.persistence.EntityManager;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Registers the dynamic-report engine: the query/report/export services and the
 * async executor that drives background CSV exports. Web controllers and the
 * websocket feed are added by their own auto-configurations.
 *
 * <p>Engine beans are picked up by scanning the library's own component packages
 * only. A consumer's component scan targets their own base package, so there is
 * no double registration — unless the consumer deliberately places their app in
 * a package that is an ancestor of {@code com.sinasys.core}, which they should not.
 */
@AutoConfiguration
@ConditionalOnClass(EntityManager.class)
@EnableConfigurationProperties(DynamicReportProperties.class)
@EnableAsync
@ComponentScan(basePackages = {
        "com.sinasys.core.components",
        "com.sinasys.core.service",
        "com.sinasys.core.exporter",
        "com.sinasys.core.dao.mapper"
})
public class DynamicReportAutoConfiguration {

    @Bean(name = "exportTaskExecutor")
    @ConditionalOnMissingBean(name = "exportTaskExecutor")
    public Executor exportTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("csv-export-");
        executor.initialize();
        return executor;
    }
}
