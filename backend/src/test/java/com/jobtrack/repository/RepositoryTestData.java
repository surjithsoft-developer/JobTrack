package com.jobtrack.repository;

import com.jobtrack.entity.*;
import java.time.LocalDate;
import java.math.BigDecimal;

class RepositoryTestData {

	static User createUser(UserRepository repo, String email) {
		User user = new User();
		user.setFullName("Test User");
		user.setEmail(email);
		user.setPassword("encoded-password");
		user.setRole("USER");
		user.setActive(true);
		return repo.saveAndFlush(user);
	}

	static Company createCompany(CompanyRepository repo, String name) {
		Company company = new Company();
		company.setName(name);
		company.setWebsite("https://example.com");
		company.setIndustry("IT");
		company.setLocation("Bengaluru");
		company.setDescription("Test company");
		return repo.saveAndFlush(company);
	}

	static JobApplication createApplication(JobApplicationRepository repo, User user, Company company, String title,
			String status) {

		JobApplication app = new JobApplication();
		app.setUser(user);
		app.setCompany(company);
		app.setJobTitle(title);
		app.setJobType("FULL_TIME");
		app.setLocation("Bengaluru");
		app.setJobUrl("https://example.com/job");
		app.setSalaryMin(new BigDecimal("400000"));
		app.setSalaryMax(new BigDecimal("600000"));
		app.setStatus(status);
		app.setAppliedAt(LocalDate.now());
		app.setDescription("Test application");

		return repo.saveAndFlush(app);
	}
}