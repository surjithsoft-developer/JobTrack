
package com.jobtrack.controller;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.jobtrack.dto.response.DocumentResponseDto;
import com.jobtrack.security.JwtService;
import com.jobtrack.security.SecurityConfig;
import com.jobtrack.service.CustomUserDetailsService;
import com.jobtrack.service.DocumentService;

@WebMvcTest(DocumentController.class)
@Import(SecurityConfig.class)
class DocumentControllerTest {

	private static final Long USER_ID = 10L;
	private static final Long DOCUMENT_ID = 1L;
	private static final Long APPLICATION_ID = 100L;

	private static final String USER_EMAIL = "surjith@example.com";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private DocumentService documentService;

	@MockitoBean
	private JwtService jwtService;

	@MockitoBean
	private CustomUserDetailsService userDetailsService;

	@Test
	void uploadDocument_ShouldReturnCreated() throws Exception {

		MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf",
				"sample resume content".getBytes());

		DocumentResponseDto response = new DocumentResponseDto();
		response.setId(DOCUMENT_ID);
		response.setApplicationId(APPLICATION_ID);
		response.setFileName("resume.pdf");
		response.setFileType("application/pdf");

		when(documentService.uploadDocument(eq(USER_ID), eq(USER_EMAIL), eq(APPLICATION_ID), any()))
				.thenReturn(response);

		mockMvc.perform(multipart("/api/v1/documents/user/10/upload").file(file).param("applicationId", "100")
				.with(user(USER_EMAIL)).with(csrf())).andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(1)).andExpect(jsonPath("$.applicationId").value(100))
				.andExpect(jsonPath("$.fileName").value("resume.pdf"));

		verify(documentService).uploadDocument(eq(USER_ID), eq(USER_EMAIL), eq(APPLICATION_ID), any());
	}

	@Test
	void uploadDocument_WithoutApplication_ShouldReturnCreated() throws Exception {

		MockMultipartFile file = new MockMultipartFile("file", "certificate.pdf", "application/pdf",
				"certificate content".getBytes());

		DocumentResponseDto response = new DocumentResponseDto();
		response.setId(2L);
		response.setFileName("certificate.pdf");

		when(documentService.uploadDocument(eq(USER_ID), eq(USER_EMAIL), isNull(), any())).thenReturn(response);

		mockMvc.perform(multipart("/api/v1/documents/user/10/upload").file(file).with(user(USER_EMAIL)).with(csrf()))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(2))
				.andExpect(jsonPath("$.fileName").value("certificate.pdf"));

		verify(documentService).uploadDocument(eq(USER_ID), eq(USER_EMAIL), isNull(), any());
	}

	@Test
	void getDocumentById_ShouldReturnDocument() throws Exception {

		DocumentResponseDto response = new DocumentResponseDto();
		response.setId(DOCUMENT_ID);
		response.setApplicationId(APPLICATION_ID);
		response.setFileName("resume.pdf");
		response.setFileType("application/pdf");

		when(documentService.getDocumentById(DOCUMENT_ID, USER_ID, USER_EMAIL)).thenReturn(response);

		mockMvc.perform(get("/api/v1/documents/1/user/10").with(user(USER_EMAIL))).andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1)).andExpect(jsonPath("$.fileName").value("resume.pdf"));

		verify(documentService).getDocumentById(DOCUMENT_ID, USER_ID, USER_EMAIL);
	}

	@Test
	void getAllDocuments_ShouldReturnDocuments() throws Exception {

		DocumentResponseDto first = new DocumentResponseDto();
		first.setId(1L);
		first.setFileName("resume.pdf");

		DocumentResponseDto second = new DocumentResponseDto();
		second.setId(2L);
		second.setFileName("certificate.pdf");

		when(documentService.getAllDocuments(USER_ID, USER_EMAIL)).thenReturn(List.of(first, second));

		mockMvc.perform(get("/api/v1/documents/user/10").with(user(USER_EMAIL))).andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2)).andExpect(jsonPath("$[0].fileName").value("resume.pdf"))
				.andExpect(jsonPath("$[1].fileName").value("certificate.pdf"));

		verify(documentService).getAllDocuments(USER_ID, USER_EMAIL);
	}

	@Test
	void getAllDocuments_ShouldReturnEmptyList() throws Exception {

		when(documentService.getAllDocuments(USER_ID, USER_EMAIL)).thenReturn(List.of());

		mockMvc.perform(get("/api/v1/documents/user/10").with(user(USER_EMAIL))).andExpect(status().isOk())
				.andExpect(content().json("[]"));

		verify(documentService).getAllDocuments(USER_ID, USER_EMAIL);
	}

	@Test
	void getDocumentsByApplication_ShouldReturnDocuments() throws Exception {

		DocumentResponseDto response = new DocumentResponseDto();
		response.setId(DOCUMENT_ID);
		response.setApplicationId(APPLICATION_ID);
		response.setFileName("resume.pdf");

		when(documentService.getDocumentsByApplication(APPLICATION_ID, USER_ID, USER_EMAIL))
				.thenReturn(List.of(response));

		mockMvc.perform(get("/api/v1/documents/application/100/user/10").with(user(USER_EMAIL)))
				.andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].applicationId").value(100));

		verify(documentService).getDocumentsByApplication(APPLICATION_ID, USER_ID, USER_EMAIL);
	}

	@Test
	void downloadDocument_ShouldReturnFileBytes() throws Exception {

		byte[] fileContent = "sample resume content".getBytes();

		when(documentService.downloadDocument(DOCUMENT_ID, USER_ID, USER_EMAIL)).thenReturn(fileContent);

		mockMvc.perform(get("/api/v1/documents/1/user/10/download").with(user(USER_EMAIL))).andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
				.andExpect(header().string("Content-Disposition", "attachment; filename=\"document-1\""))
				.andExpect(content().bytes(fileContent));

		verify(documentService).downloadDocument(DOCUMENT_ID, USER_ID, USER_EMAIL);
	}

	@Test
	void deleteDocument_ShouldReturnNoContent() throws Exception {

		mockMvc.perform(delete("/api/v1/documents/1/user/10").with(user(USER_EMAIL)).with(csrf()))
				.andExpect(status().isNoContent());

		verify(documentService).deleteDocument(DOCUMENT_ID, USER_ID, USER_EMAIL);
	}
}
