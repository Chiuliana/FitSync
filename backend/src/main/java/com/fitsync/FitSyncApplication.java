package com.fitsync;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.modulith.Modulithic;

/**
 * Entry point of the FitSync modular monolith.
 * <p>
 * Each direct sub-package of {@code com.fitsync} is an application module (Spring Modulith).
 * {@code sharedkernel} is declared shared: every module may depend on it.
 */
@SpringBootApplication
@Modulithic(systemName = "FitSync", sharedModules = "sharedkernel")
public class FitSyncApplication {

    public static void main(String[] args) {
        SpringApplication.run(FitSyncApplication.class, args);
    }
}
