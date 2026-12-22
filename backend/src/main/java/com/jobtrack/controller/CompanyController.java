
package com.jobtrack.controller;

import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.jobtrack.dto.request.CompanyRequestDto;
import com.jobtrack.dto.response.CompanyResponseDto;
import com.jobtrack.service.CompanyService;

@RestController
@RequestMapping("/api/v1/companies")
public class CompanyController {

	private final CompanyService companyService;

	public CompanyController(CompanyService companyService) {
		this.companyService = companyService;
	}

	@PostMapping
	public ResponseEntity<CompanyResponseDto> createCompany(@Valid @RequestBody CompanyRequestDto dto) {

		CompanyResponseDto response = companyService.createCompany(dto);

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@GetMapping("/{companyId}")
	public ResponseEntity<CompanyResponseDto> getCompanyById(@PathVariable Long companyId) {

		return ResponseEntity.ok(companyService.getCompanyById(companyId));
	}

	@GetMapping
	public ResponseEntity<List<CompanyResponseDto>> getAllCompanies() {

		return ResponseEntity.ok(companyService.getAllCompanies());
	}

	@PutMapping("/{companyId}")
	public ResponseEntity<CompanyResponseDto> updateCompany(@PathVariable Long companyId,
			@Valid @RequestBody CompanyRequestDto dto) {

		return ResponseEntity.ok(companyService.updateCompany(companyId, dto));
	}
}
