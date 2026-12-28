
package com.team4.procurement.service;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class ProcurementReminderStartupRunner implements ApplicationRunner {

    private final ProcurementReminderService procurementReminderService;

    public ProcurementReminderStartupRunner(
            ProcurementReminderService procurementReminderService) {
        this.procurementReminderService = procurementReminderService;
    }

    @Override
    public void run(ApplicationArguments args) {
        procurementReminderService.sendOverdueReminders();
    }
}
