
package com.jobtrack.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.jobtrack.dto.request.CompanyRequestDto;
import com.jobtrack.dto.response.CompanyResponseDto;
import com.jobtrack.security.JwtService;
import com.jobtrack.security.SecurityConfig;
import com.jobtrack.service.CompanyService;
import com.jobtrack.service.CustomUserDetailsService;

@WebMvcTest(CompanyController.class)
@Import(SecurityConfig.class)
class CompanyControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CompanyService companyService;

	@MockitoBean
	private JwtService jwtService;

	@MockitoBean
	private CustomUserDetailsService userDetailsService;

	@Test
	void createCompany_ShouldReturnCreated() throws Exception {

		CompanyResponseDto response = new CompanyResponseDto();
		response.setId(1L);
		response.setName("Google");
		response.setWebsite("https://google.com");
		response.setIndustry("Technology");
		response.setLocation("Bengaluru");

		when(companyService.createCompany(any(CompanyRequestDto.class))).thenReturn(response);

		mockMvc.perform(post("/api/v1/companies").contentType(MediaType.APPLICATION_JSON).content("""
				{
				    "name": "Google",
				    "website": "https://google.com",
				    "industry": "Technology",
				    "location": "Bengaluru",
				    "description": "Technology company"
				}
				""").with(user("surjith@example.com")).with(csrf())).andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(1)).andExpect(jsonPath("$.name").value("Google"))
				.andExpect(jsonPath("$.industry").value("Technology"));

		verify(companyService).createCompany(any(CompanyRequestDto.class));
	}

	@Test
	void getCompanyById_ShouldReturnCompany() throws Exception {

		CompanyResponseDto response = new CompanyResponseDto();
		response.setId(1L);
		response.setName("Google");
		response.setIndustry("Technology");

		when(companyService.getCompanyById(1L)).thenReturn(response);

		mockMvc.perform(get("/api/v1/companies/1").with(user("surjith@example.com"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1)).andExpect(jsonPath("$.name").value("Google"));

		verify(companyService).getCompanyById(1L);
	}

	@Test
	void getAllCompanies_ShouldReturnCompanies() throws Exception {

		CompanyResponseDto first = new CompanyResponseDto();
		first.setId(1L);
		first.setName("Google");

		CompanyResponseDto second = new CompanyResponseDto();
		second.setId(2L);
		second.setName("Microsoft");

		when(companyService.getAllCompanies()).thenReturn(List.of(first, second));

		mockMvc.perform(get("/api/v1/companies").with(user("surjith@example.com"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2)).andExpect(jsonPath("$[0].name").value("Google"))
				.andExpect(jsonPath("$[1].name").value("Microsoft"));

		verify(companyService).getAllCompanies();
	}

	@Test
	void getAllCompanies_ShouldReturnEmptyList() throws Exception {

		when(companyService.getAllCompanies()).thenReturn(List.of());

		mockMvc.perform(get("/api/v1/companies").with(user("surjith@example.com"))).andExpect(status().isOk())
				.andExpect(content().json("[]"));

		verify(companyService).getAllCompanies();
	}

	@Test
	void updateCompany_ShouldReturnUpdatedCompany() throws Exception {

		CompanyResponseDto response = new CompanyResponseDto();
		response.setId(1L);
		response.setName("Google India");
		response.setLocation("Bengaluru");

		when(companyService.updateCompany(eq(1L), any(CompanyRequestDto.class))).thenReturn(response);

		mockMvc.perform(put("/api/v1/companies/1").contentType(MediaType.APPLICATION_JSON).content("""
				{
				    "name": "Google India",
				    "website": "https://google.com",
				    "industry": "Technology",
				    "location": "Bengaluru",
				    "description": "Updated description"
				}
				""").with(user("surjith@example.com")).with(csrf())).andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1)).andExpect(jsonPath("$.name").value("Google India"));

		verify(companyService).updateCompany(eq(1L), any(CompanyRequestDto.class));
	}
}
