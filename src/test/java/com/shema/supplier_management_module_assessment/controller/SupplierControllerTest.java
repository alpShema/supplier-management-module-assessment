package com.shema.supplier_management_module_assessment.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shema.supplier_management_module_assessment.dtos.SupplierDto;
import com.shema.supplier_management_module_assessment.exception.EmailAlreadyExistsException;
import com.shema.supplier_management_module_assessment.exception.SupplierNotFoundException;
import com.shema.supplier_management_module_assessment.security.JwtUtil;
import com.shema.supplier_management_module_assessment.services.SupplierService;
import com.shema.supplier_management_module_assessment.config.SecurityConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SupplierController.class)

@Import(SecurityConfig.class)
@TestPropertySource(properties = {
        "jwt.secret=test-secret-key-for-testing-only-minimum-32-characters",
        "jwt.expiration=3600000"
})
class SupplierControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SupplierService supplierService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserDetailsService userDetailsService;

    private SupplierDto.Request validRequest;
    private SupplierDto.Response supplierResponse;

    @BeforeEach
    void setUp() {
        validRequest = new SupplierDto.Request();
        validRequest.setName("Acme Corp");
        validRequest.setEmail("acme@example.com");
        validRequest.setPhone("+1234567890");
        validRequest.setAddress("123 Main St");
        validRequest.setContactPerson("John Doe");

        Instant now = Instant.now();
        supplierResponse = new SupplierDto.Response(1L, "Acme Corp", "acme@example.com",
                "+1234567890", "123 Main St", "John Doe", now, now);
    }

    // ─── POST /add ─────────────────────────────────────────────────────────────

    @Test
    @WithMockUser(roles = "ADMIN")
    void addSupplier_asAdmin_returns201() throws Exception {
        when(supplierService.addSupplier(any())).thenReturn(supplierResponse);

        mockMvc.perform(post("/api/v1/suppliers/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.email").value("acme@example.com"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void addSupplier_asUser_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/suppliers/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isForbidden());
    }

    @Test
    void addSupplier_unauthenticated_returns401() throws Exception {
        mockMvc.perform(post("/api/v1/suppliers/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void addSupplier_invalidBody_returns400() throws Exception {
        SupplierDto.Request bad = new SupplierDto.Request();
        bad.setEmail("not-an-email");

        mockMvc.perform(post("/api/v1/suppliers/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Validation failed"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void addSupplier_duplicateEmail_returns409() throws Exception {
        when(supplierService.addSupplier(any())).thenThrow(new EmailAlreadyExistsException("acme@example.com"));

        mockMvc.perform(post("/api/v1/suppliers/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    // ─── PUT /update/{id} ──────────────────────────────────────────────────────

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateSupplier_asAdmin_returns200() throws Exception {
        when(supplierService.updateSupplier(eq(1L), any())).thenReturn(supplierResponse);

        mockMvc.perform(put("/api/v1/suppliers/update/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Acme Corp"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateSupplier_notFound_returns404() throws Exception {
        when(supplierService.updateSupplier(eq(99L), any())).thenThrow(new SupplierNotFoundException(99L));

        mockMvc.perform(put("/api/v1/suppliers/update/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Supplier not found with id: 99"));
    }

    // ─── GET /{id} ─────────────────────────────────────────────────────────────

    @Test
    @WithMockUser(roles = "USER")
    void getSupplier_asUser_returns200() throws Exception {
        when(supplierService.getSupplier(1L)).thenReturn(supplierResponse);

        mockMvc.perform(get("/api/v1/suppliers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.contactPerson").value("John Doe"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getSupplier_asAdmin_returns200() throws Exception {
        when(supplierService.getSupplier(1L)).thenReturn(supplierResponse);

        mockMvc.perform(get("/api/v1/suppliers/1"))
                .andExpect(status().isOk());
    }

    @Test
    void getSupplier_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/suppliers/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void getSupplier_notFound_returns404() throws Exception {
        when(supplierService.getSupplier(99L)).thenThrow(new SupplierNotFoundException(99L));

        mockMvc.perform(get("/api/v1/suppliers/99"))
                .andExpect(status().isNotFound());
    }

    // ─── DELETE /delete/{id} ───────────────────────────────────────────────────

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteSupplier_asAdmin_returns200() throws Exception {
        doNothing().when(supplierService).deleteSupplier(1L);

        mockMvc.perform(delete("/api/v1/suppliers/delete/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Supplier deleted successfully"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void deleteSupplier_asUser_returns403() throws Exception {
        mockMvc.perform(delete("/api/v1/suppliers/delete/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteSupplier_notFound_returns404() throws Exception {
        doThrow(new SupplierNotFoundException(5L)).when(supplierService).deleteSupplier(5L);

        mockMvc.perform(delete("/api/v1/suppliers/delete/5"))
                .andExpect(status().isNotFound());
    }
}