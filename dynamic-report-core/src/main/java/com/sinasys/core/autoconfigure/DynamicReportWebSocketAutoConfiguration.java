package com.sinasys.core.autoconfigure;

import com.sinasys.core.config.WebSocketConfig;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Import;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;

/**
 * Opt-in STOMP websocket that pushes export progress to {@code /topic/exports/{jobId}}.
 * Enable with {@code dynamic-report.websocket.enabled=true}; the consumer must also
 * put {@code spring-boot-starter-websocket} on the classpath (it is an optional
 * dependency of the library). When absent, export still works and progress is
 * available via the polling status endpoint.
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(EnableWebSocketMessageBroker.class)
@ConditionalOnProperty(prefix = "dynamic-report.websocket", name = "enabled", havingValue = "true")
@Import(WebSocketConfig.class)
public class DynamicReportWebSocketAutoConfiguration {
}
