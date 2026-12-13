package com.cxcordex.pennypilot;

import com.cxcordex.pennypilot.entity.UserEntity;
import com.cxcordex.pennypilot.repository.CategoryRepository;
import com.cxcordex.pennypilot.repository.ExpenseRepository;
import com.cxcordex.pennypilot.repository.IncomeRepository;
import com.cxcordex.pennypilot.repository.UserRepository;
import com.cxcordex.pennypilot.service.EmailService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReportAndProfileIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private IncomeRepository incomeRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @MockitoBean
    private EmailService emailService;

    private String token;

    @BeforeEach
    void setUp() throws Exception {
        expenseRepository.deleteAll();
        incomeRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();
        when(emailService.isEmailDeliveryEnabled()).thenReturn(true);
        when(emailService.trySendVerificationEmail(anyString(), anyString(), anyString())).thenReturn(true);

        MvcResult res = mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Priya Sharma",
                                "email", "priya@example.com",
                                "password", "SecurePass@123"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        token = objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void excelReportAndEmailDeliveryShouldWorkSafely() throws Exception {
        // Fetch an income category
        MvcResult catRes = mockMvc.perform(get("/api/v1/categories")
                        .header("Authorization", "Bearer " + token)
                        .param("type", "INCOME"))
                .andReturn();
        long incomeCatId = objectMapper.readTree(catRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        // Create income with potential formula injection payload
        mockMvc.perform(post("/api/v1/income")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "=cmd|' /C calc'!A0",
                                "categoryId", incomeCatId,
                                "amount", 25000.00,
                                "date", "2026-12-10",
                                "description", "+HYPERLINK(\"http://evil\",\"click\")"
                        ))))
                .andExpect(status().isCreated());

        // Download combined XLSX and inspect cell contents
        MvcResult xlsxRes = mockMvc.perform(get("/api/v1/reports/combined/download")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".xlsx")))
                .andReturn();

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsxRes.getResponse().getContentAsByteArray()))) {
            Sheet sheet = wb.getSheetAt(0);
            assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).contains("PennyPilot");
            String sanitizedTitle = sheet.getRow(4).getCell(1).getStringCellValue();
            String sanitizedDesc = sheet.getRow(4).getCell(6).getStringCellValue();
            assertThat(sanitizedTitle).startsWith("'=");
            assertThat(sanitizedDesc).startsWith("'+");
        }

        // Unverified user cannot send email reports
        mockMvc.perform(post("/api/v1/reports/combined/email")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        // Verify email and send report
        UserEntity user = userRepository.findByEmailIgnoreCase("priya@example.com").orElseThrow();
        mockMvc.perform(post("/api/v1/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", user.getVerificationToken()))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/reports/combined/email")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(emailService).sendReportEmail(
                org.mockito.ArgumentMatchers.eq("priya@example.com"),
                org.mockito.ArgumentMatchers.eq("Priya Sharma"),
                anyString(),
                anyString(),
                any(byte[].class),
                anyString()
        );
    }

    @Test
    void profilePhotoUploadValidationAndPasswordChangeShouldWork() throws Exception {
        // Reject fake image bytes
        MockMultipartFile fakeFile = new MockMultipartFile(
                "file", "evil.png", "image/png", "not-actually-an-image".getBytes());
        mockMvc.perform(multipart("/api/v1/profile/photo")
                        .file(fakeFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        // Upload valid PNG image
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream pngOut = new ByteArrayOutputStream();
        ImageIO.write(img, "png", pngOut);
        MockMultipartFile validFile = new MockMultipartFile(
                "file", "avatar.png", "image/png", pngOut.toByteArray());

        mockMvc.perform(multipart("/api/v1/profile/photo")
                        .file(validFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasProfileImage").value(true));

        mockMvc.perform(get("/api/v1/profile/photo")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG));

        mockMvc.perform(delete("/api/v1/profile/photo")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasProfileImage").value(false));

        // Update name and change password
        mockMvc.perform(put("/api/v1/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("fullName", "Priya S. Mehta"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Priya S. Mehta"));

        mockMvc.perform(put("/api/v1/profile/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", "SecurePass@123",
                                "newPassword", "NewSecurePass@456"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "priya@example.com",
                                "password", "NewSecurePass@456"
                        ))))
                .andExpect(status().isOk());
    }
}
