package com.sinasys.sample;

import com.sinasys.core.DynamicReportPackages;
import com.sinasys.sample.dao.models.Customer;
import com.sinasys.sample.dao.repository.CustomerRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Demonstrates plugging the dynamic-report library into a host application.
 *
 * <p>The engine, REST endpoints and (opt-in) websocket come from the library's
 * auto-configuration — nothing to declare for those. The only wiring a consumer
 * must do is include the library's entities and repositories in their JPA scan,
 * alongside their own, via the {@link DynamicReportPackages} marker.
 */
@SpringBootApplication
@EntityScan(basePackageClasses = {DynamicReportPackages.class, Customer.class})
@EnableJpaRepositories(basePackageClasses = {DynamicReportPackages.class, CustomerRepository.class})
public class SampleApplication {

    public static void main(String[] args) {
        SpringApplication.run(SampleApplication.class, args);
    }
}
