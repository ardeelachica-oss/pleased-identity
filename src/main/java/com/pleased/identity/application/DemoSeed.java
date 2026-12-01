package com.pleased.identity.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class DemoSeed implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoSeed.class);

    private final ClientApplicationStore applications;
    private final String workspaceId;
    private final String applicationName;

    public DemoSeed(ClientApplicationStore applications,
            @Value("${identity.demo.workspace-id}") String workspaceId,
            @Value("${identity.demo.client-application}") String applicationName) {
        this.applications = applications;
        this.workspaceId = workspaceId;
        this.applicationName = applicationName;
    }

    @Override
    public void run(ApplicationArguments args) {
        ClientApplication application = applications.findByName(workspaceId, applicationName)
                .orElseGet(() -> applications.register(workspaceId, applicationName));
        log.info("Demo client application '{}' for workspace '{}': id={}", application.name(), workspaceId, application.id());
    }
}
