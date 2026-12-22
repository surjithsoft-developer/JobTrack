
package com.jobtrack.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("integration")
class JobTrackIntegrationTest {

	@Autowired
	private ApplicationContext applicationContext;

	@Test
	void contextLoads() {
		assertThat(applicationContext).isNotNull();
	}

	@Test
	void userRepositoryBeanShouldLoad() {
		assertThat(applicationContext.containsBean("userRepository")).isTrue();
	}

	@Test
	void securityFilterChainShouldLoad() {
		assertThat(applicationContext.containsBean("securityFilterChain")).isTrue();
	}
}
