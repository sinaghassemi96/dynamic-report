package com.sinasys.core;

/**
 * Package marker for the library's JPA entities and repositories.
 *
 * <p>The library's entities ({@code mt_metadata}, {@code mt_metadata_column},
 * {@code exp_export_job}) and their Spring Data repositories live under this
 * class's package. Because a library cannot reliably contribute entity/repository
 * scanning through auto-configuration without disabling the consumer's own
 * scanning, consumers point their {@code @EntityScan} and
 * {@code @EnableJpaRepositories} at this marker alongside their own packages:
 *
 * <pre>{@code
 * @SpringBootApplication
 * @EntityScan(basePackageClasses = {DynamicReportPackages.class, MyEntity.class})
 * @EnableJpaRepositories(basePackageClasses = {DynamicReportPackages.class, MyRepository.class})
 * public class MyApplication { ... }
 * }</pre>
 */
public final class DynamicReportPackages {

    private DynamicReportPackages() {
    }
}
