package org.project.spiti_valley.auth;

import org.junit.jupiter.api.Test;
import org.project.spiti_valley.auth.entity.GlobalRole;
import org.project.spiti_valley.auth.entity.User;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UserAuthorityMappingTest {
    @Test
    void platformAdminReceivesRolePrefixedAuthority() {
        User user = new User();
        user.setGlobalRole(GlobalRole.PLATFORM_ADMIN);

        assertEquals("ROLE_PLATFORM_ADMIN", user.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void normalUserDoesNotReceivePlatformAdminAuthority() {
        User user = new User();
        user.setGlobalRole(GlobalRole.USER);

        assertEquals("ROLE_USER", user.getAuthorities().iterator().next().getAuthority());
    }
}
