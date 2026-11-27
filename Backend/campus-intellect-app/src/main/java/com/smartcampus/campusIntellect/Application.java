package com.smartcampus.campusIntellect;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.web.servlet.ServletComponentScan;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * The Application class is the entry point of the application.
 * It contains the main method that starts the application.
 */
@EnableAsync
@SpringBootApplication(
    excludeName = {
        "org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration",
        "org.springframework.boot.actuate.autoconfigure.security.servlet.ManagementWebSecurityAutoConfiguration",
        "io.opentracing.contrib.spring.web.starter.SkipPatternAutoConfiguration",
        "io.opentracing.contrib.spring.web.starter.ServerTracingAutoConfiguration",
        "org.springframework.boot.autoconfigure.cassandra.CassandraAutoConfiguration",
        "org.springframework.boot.autoconfigure.data.cassandra.CassandraDataAutoConfiguration"
    }
)
@ServletComponentScan({"com.smartcampus"})
@EnableScheduling
@EnableCaching
@EnableAspectJAutoProxy(proxyTargetClass = true)
@ComponentScan(basePackages = {"com.smartcampus.campusIntellect", "com.smartcampus"})
@EntityScan({"com.smartcampus.campusIntellect"})
public class Application implements WebMvcConfigurer {

    /**
     * The main entry point of the application.
     * This method starts the Spring application.
     *
     * @param args The command-line arguments.
     */
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

}
