
package com.jobtrack.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import javax.sql.DataSource;
import java.sql.Connection;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jobtrack.entity.Company;
import com.jobtrack.repository.CompanyRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class CompanyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private DataSource dataSource;

    // --------------------------------------------------
    // DATABASE DIAGNOSTIC
    // --------------------------------------------------

    @Test
    void verifyIntegrationDatabase() throws Exception {

        try (Connection connection = dataSource.getConnection()) {

            System.out.println("====================================");
            System.out.println("DATABASE URL: " + connection.getMetaData().getURL());
            System.out.println("DATABASE NAME: " + connection.getCatalog());
            System.out.println("COMPANY COUNT: " + companyRepository.count());
            System.out.println("====================================");
        }
    }

    // --------------------------------------------------
    // CREATE COMPANY
    // --------------------------------------------------

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void createCompany_ShouldReturnCreated() throws Exception {

        long initialCount = companyRepository.count();

        String requestBody = """
                {
                    "name": "Integration Test Company",
                    "website": "https://www.integration-test-company.com",
                    "industry": "Technology",
                    "location": "Bengaluru",
                    "description": "Technology company created during integration testing"
                }
                """;

        mockMvc.perform(post("/api/v1/companies")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("Integration Test Company"))
                .andExpect(jsonPath("$.website").value("https://www.integration-test-company.com"))
                .andExpect(jsonPath("$.industry").value("Technology"));

        assertEquals(initialCount + 1, companyRepository.count());
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void createCompany_WithMissingName_ShouldReturnBadRequest() throws Exception {

        long initialCount = companyRepository.count();

        String requestBody = """
                {
                    "website": "https://www.google.com",
                    "industry": "Technology",
                    "location": "Bengaluru"
                }
                """;

        mockMvc.perform(post("/api/v1/companies")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isBadRequest());

        assertEquals(initialCount, companyRepository.count());
    }

    // --------------------------------------------------
    // GET COMPANY BY ID
    // --------------------------------------------------

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void getCompanyById_ShouldReturnCompany() throws Exception {

        Company company = companyRepository.save(createCompany("Microsoft"));

        mockMvc.perform(get("/api/v1/companies/{companyId}", company.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(company.getId()))
                .andExpect(jsonPath("$.name").value("Microsoft"));
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void getCompanyById_WithUnknownId_ShouldReturnNotFound() throws Exception {

        mockMvc.perform(get("/api/v1/companies/{companyId}", 999999L))
                .andExpect(status().isNotFound());
    }

    // --------------------------------------------------
    // GET ALL COMPANIES
    // --------------------------------------------------

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void getAllCompanies_ShouldReturnCompanies() throws Exception {

        long initialCount = companyRepository.count();

        companyRepository.save(createCompany("Microsoft"));
        companyRepository.save(createCompany("Amazon"));

        mockMvc.perform(get("/api/v1/companies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(initialCount + 2));
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void getAllCompanies_WhenExistingDataIsPresent_ShouldReturnAll() throws Exception {

        long initialCount = companyRepository.count();

        mockMvc.perform(get("/api/v1/companies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(initialCount));
    }

    // --------------------------------------------------
    // UPDATE COMPANY
    // --------------------------------------------------

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void updateCompany_ShouldReturnUpdatedCompany() throws Exception {

        Company company = companyRepository.save(createCompany("Microsoft"));

        String requestBody = """
                {
                    "name": "Microsoft India",
                    "website": "https://www.microsoft.com",
                    "industry": "Software",
                    "location": "Hyderabad",
                    "description": "Updated company description"
                }
                """;

        mockMvc.perform(put("/api/v1/companies/{companyId}", company.getId())
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(company.getId()))
                .andExpect(jsonPath("$.name").value("Microsoft India"))
                .andExpect(jsonPath("$.industry").value("Software"));
    }

    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void updateCompany_WithUnknownId_ShouldReturnNotFound() throws Exception {

        String requestBody = """
                {
                    "name": "Unknown Company",
                    "website": "https://www.example.com",
                    "industry": "Technology",
                    "location": "Bengaluru",
                    "description": "Test description"
                }
                """;

        mockMvc.perform(put("/api/v1/companies/{companyId}", 999999L)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isNotFound());
    }

    // --------------------------------------------------
    // SECURITY
    // --------------------------------------------------

    @Test
    void getAllCompanies_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {

        mockMvc.perform(get("/api/v1/companies"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createCompany_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {

        long initialCount = companyRepository.count();

        String requestBody = """
                {
                    "name": "Unauthorized Company",
                    "website": "https://www.example.com",
                    "industry": "Technology",
                    "location": "Bengaluru",
                    "description": "Unauthorized test"
                }
                """;

        mockMvc.perform(post("/api/v1/companies")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isUnauthorized());

        assertEquals(initialCount, companyRepository.count());
    }

    // --------------------------------------------------
    // TEST DATA HELPER
    // --------------------------------------------------

    private Company createCompany(String name) {

        Company company = new Company();

        company.setName(name);
        company.setWebsite("https://www.example.com");
        company.setIndustry("Technology");
        company.setLocation("Bengaluru");
        company.setDescription("Integration test company");

        return company;
    }
}
