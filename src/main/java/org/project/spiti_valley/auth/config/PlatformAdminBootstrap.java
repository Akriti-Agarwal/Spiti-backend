package org.project.spiti_valley.auth.config;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.entity.GlobalRole;
import org.project.spiti_valley.auth.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class PlatformAdminBootstrap implements ApplicationRunner {
    private final UserRepository users;
    @Value("${tripsync.bootstrap-admin-email:}")
    private String bootstrapAdminEmail;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (bootstrapAdminEmail == null || bootstrapAdminEmail.isBlank()) return;
        users.findByEmail(bootstrapAdminEmail.trim()).ifPresent(user -> {
            user.setGlobalRole(GlobalRole.PLATFORM_ADMIN);
            users.save(user);
        });
    }
}
