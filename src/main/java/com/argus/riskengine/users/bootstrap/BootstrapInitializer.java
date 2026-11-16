package com.argus.riskengine.users.bootstrap;

import com.argus.riskengine.simulator.service.FlaggedRecipientRegistry;
import com.argus.riskengine.simulator.service.SimulatorAccountRegistry;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;


@Component
public class BootstrapInitializer implements ApplicationRunner {
    private final BootstrapAdminService bootstrapAdminService;
    private final SimulatorAccountRegistry simulatorAccountRegistry;
    private final FlaggedRecipientRegistry flaggedRecipientRegistry;

    public BootstrapInitializer(BootstrapAdminService bootstrapAdminService, SimulatorAccountRegistry simulatorAccountRegistry, FlaggedRecipientRegistry flaggedRecipientRegistry) {
        this.bootstrapAdminService = bootstrapAdminService;
        this.simulatorAccountRegistry = simulatorAccountRegistry;
        this.flaggedRecipientRegistry = flaggedRecipientRegistry;
    }

    @Override
    public void run(ApplicationArguments args) {

        simulatorAccountRegistry.initializeRegistry();
        flaggedRecipientRegistry.initializeRegistry();
        bootstrapAdminService.initializeAdmin();
    }
}
