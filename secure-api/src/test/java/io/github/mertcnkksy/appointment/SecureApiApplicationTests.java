package io.github.mertcnkksy.appointment;
import org.springframework.context.annotation.Import;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@Import(TestDatabaseConfig.class)
class SecureApiApplicationTests {

	@Test
	void contextLoads() {
	}

}
