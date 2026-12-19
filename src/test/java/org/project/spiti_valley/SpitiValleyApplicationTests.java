package org.project.spiti_valley;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "JWT_SECRET=ThisIsOnlyAForLocalTestingSecretKey123456789"
})
class SpitiValleyApplicationTests {
    @Test
    void contextLoads() {
    }
}

