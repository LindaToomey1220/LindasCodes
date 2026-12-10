package com.lindatoomey.route_driver_api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

// "test" profile skips application-local.yml, so no index creation against a real Mongo on startup
@SpringBootTest
@ActiveProfiles("test")
class RouteDriverApiApplicationTests {

	@Test
	void contextLoads() {
	}

}
