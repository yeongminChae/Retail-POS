package com.toyproject.pos;

import com.toyproject.pos.support.PostgresTestContainer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@Import(PostgresTestContainer.class)
@ActiveProfiles("test")
class PosProjectApplicationTests {

	@Test
	void contextLoads() {
	}

}
