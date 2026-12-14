package com.dev.configuration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
		"app.security.jwt.secret=test-jwt-secret-key-at-least-32-bytes-long"
})
class ConfigurationApplicationTests {

	@Test
	void contextLoads() {
	}

}
