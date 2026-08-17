package com.learning.employeemanagement;

import com.learning.employeemanagement.common.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * The single entry point for the whole application - department, employee,
 * security and common are all just jars on this module's classpath now.
 * Component scanning starts from this package (com.learning.employeemanagement)
 * and picks up every @Component/@Service/@Repository/@RestController in every
 * module because they all live under this same base package.
 */
@SpringBootApplication(scanBasePackages = "com.learning.employeemanagement")
@EnableConfigurationProperties(AppProperties.class)
@EnableJpaAuditing
@EnableTransactionManagement
@EnableAsync
@EnableScheduling
@EnableCaching
public class EmployeeManagementApplication {

    public static void main(String[] args) {
        SpringApplication.run(EmployeeManagementApplication.class, args);
    }
}
