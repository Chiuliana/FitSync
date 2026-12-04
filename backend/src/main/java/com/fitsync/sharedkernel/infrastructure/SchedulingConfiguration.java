package com.fitsync.sharedkernel.infrastructure;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Turns on Spring's {@code @Scheduled} jobs (specification, section 5: challenge completion, weekly reports). Each
 * module declares its own jobs in its {@code infrastructure}; a job only sends a command.
 */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
class SchedulingConfiguration {
}
