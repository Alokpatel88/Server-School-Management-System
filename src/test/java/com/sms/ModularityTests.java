package com.sms;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

class ModularityTests {

    @Test
    void verifiesModularStructureAndNoCycles() {
        ApplicationModules modules = ApplicationModules.of(SmsApplication.class);
        modules.verify();
    }

    @Test
    void writesModuleDocumentation() {
        ApplicationModules modules = ApplicationModules.of(SmsApplication.class);
        new Documenter(modules).writeModulesAsPlantUml();
    }
}
