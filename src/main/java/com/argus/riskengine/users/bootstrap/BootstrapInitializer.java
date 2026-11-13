package com.argus.riskengine.users.bootstrap;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;


@Component
public class BootstrapInitializer implements ApplicationRunner {
    private final BootstrapAdminService bootstrapAdminService;

    public BootstrapInitializer(BootstrapAdminService bootstrapAdminService) {
        this.bootstrapAdminService = bootstrapAdminService;
    }

    @Override
    public void run(ApplicationArguments args) {

        bootstrapAdminService.initializeAdmin();
    }
}
