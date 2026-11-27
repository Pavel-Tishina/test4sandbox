package com.itgnostic.test4sandbox;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/** Uses a throw-away in-memory database, never the real employeedb file (it may be locked by a running app). */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:contextLoads;DB_CLOSE_DELAY=-1")
class Test4sandboxApplicationTests {

	@Test
	void contextLoads() {
	}

}
