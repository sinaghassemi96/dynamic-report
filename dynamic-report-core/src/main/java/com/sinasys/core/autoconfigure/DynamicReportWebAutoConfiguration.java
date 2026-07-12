package com.sinasys.core.autoconfigure;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * Exposes the library's REST surface — {@code /report}, {@code /metadata} and
 * {@code /report/export/**} — plus its exception handler, but only in a servlet
 * web application. Disable with {@code dynamic-report.web.enabled=false} to keep
 * the engine beans while wiring your own controllers.
 */
@AutoConfiguration(after = DynamicReportAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(prefix = "dynamic-report.web", name = "enabled", havingValue = "true", matchIfMissing = true)
@ComponentScan(basePackages = "com.sinasys.core.controller")
public class DynamicReportWebAutoConfiguration {
}
