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
    private final DefaultRuleSeeder defaultRuleSeeder;

    public BootstrapInitializer(BootstrapAdminService bootstrapAdminService, SimulatorAccountRegistry simulatorAccountRegistry, FlaggedRecipientRegistry flaggedRecipientRegistry, DefaultRuleSeeder defaultRuleSeeder) {
        this.bootstrapAdminService = bootstrapAdminService;
        this.simulatorAccountRegistry = simulatorAccountRegistry;
        this.flaggedRecipientRegistry = flaggedRecipientRegistry;
        this.defaultRuleSeeder = defaultRuleSeeder;
    }

    @Override
    public void run(ApplicationArguments args) {
        String ipAddress = "127.0.0.1";
        simulatorAccountRegistry.initializeRegistry();
        flaggedRecipientRegistry.initializeRegistry();
        Integer userId = bootstrapAdminService.initializeAdmin();
        defaultRuleSeeder.injectSeed(userId, ipAddress);
    }
}
