package com.ish.document.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.common.security.jwt.JwtTokenProvider;
import com.ish.document.dto.request.DispatchNoticeRequest;
import com.ish.document.dto.request.ReviewDocumentRequest;
import com.ish.document.entity.DeliveryChannel;
import com.ish.document.entity.DocumentVerificationStatus;
import com.ish.document.entity.NoticeTemplateCode;
import com.ish.document.event.CorrespondenceEventPublisher;
import com.ish.document.repository.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DocumentIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    private String tokenFor(String username, String role) {
        return jwtTokenProvider.generateAccessToken(
                username + "-uuid", username, username + "@ish.gov",
                List.of(role), List.of("DOCUMENT_UPLOAD", "DOCUMENT_REVIEW"));
    }

    @Test
    void healthShouldBePublic() throws Exception {
        mockMvc.perform(get("/api/v1/documents/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("document-correspondence-service"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void citizenUploadAndStaffVerificationShouldComputeSha256AndGuardMimeAndOwner() throws Exception {
        String citJwt = tokenFor("cit.doc", "ROLE_CITIZEN");
        String otherCitJwt = tokenFor("cit.otherdoc", "ROLE_CITIZEN");
        String cwJwt = tokenFor("cw.doc", "ROLE_CASEWORKER");

        // Unsupported MIME type rejected -> 422
        MockMultipartFile exeFile = new MockMultipartFile(
                "file", "malware.exe", "application/x-msdownload", "MZ".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/documents/upload")
                        .file(exeFile)
                        .param("documentType", "INCOME_PAYSTUB")
                        .header("Authorization", "Bearer " + citJwt))
                .andExpect(status().isUnprocessableEntity());

        // Valid PDF upload
        MockMultipartFile pdfFile = new MockMultipartFile(
                "file", "paystub_dec2026.pdf", "application/pdf", "%PDF-1.4 synthetic paystub content".getBytes(StandardCharsets.UTF_8));
        MvcResult uploadRes = mockMvc.perform(multipart("/api/v1/documents/upload")
                        .file(pdfFile)
                        .param("documentType", "INCOME_PAYSTUB")
                        .param("applicationNumber", "APP-2026-70001")
                        .header("Authorization", "Bearer " + citJwt))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sha256Checksum").isNotEmpty())
                .andExpect(jsonPath("$.verificationStatus").value("UPLOADED"))
                .andReturn();

        String docUuid = objectMapper.readTree(uploadRes.getResponse().getContentAsString()).get("documentUuid").asText();

        // Owner download succeeds; unrelated citizen receives 403
        mockMvc.perform(get("/api/v1/documents/" + docUuid + "/download")
                        .header("Authorization", "Bearer " + citJwt))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/documents/" + docUuid + "/download")
                        .header("Authorization", "Bearer " + otherCitJwt))
                .andExpect(status().isForbidden());

        // Caseworker verifies document
        mockMvc.perform(patch("/api/v1/documents/" + docUuid + "/review")
                        .header("Authorization", "Bearer " + cwJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ReviewDocumentRequest.builder()
                                .status(DocumentVerificationStatus.VERIFIED)
                                .reviewNotes("Verified Employer Dec 2026 paystub")
                                .build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.reviewedBy").value("cw.doc"));
    }

    @Test
    void dispatchNoticeShouldDeliverToCitizenInboxEmitOutboxAndMarkRead() throws Exception {
        String cwJwt = tokenFor("cw.notice", "ROLE_CASEWORKER");
        String citJwt = tokenFor("cit.inbox", "ROLE_CITIZEN");

        MvcResult disp = mockMvc.perform(post("/api/v1/notices/dispatch")
                        .header("Authorization", "Bearer " + cwJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(DispatchNoticeRequest.builder()
                                .caseNumber("CASE-2026-70001")
                                .citizenUsername("cit.inbox")
                                .templateCode(NoticeTemplateCode.APPROVAL_NOTICE)
                                .deliveryChannel(DeliveryChannel.PORTAL_INBOX)
                                .templateVariables(Map.of("monthlyAmount", "$536.00"))
                                .build())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deliveryStatus").value("DELIVERED"))
                .andReturn();

        String noticeUuid = objectMapper.readTree(disp.getResponse().getContentAsString()).get("noticeUuid").asText();

        assertThat(outboxEventRepository.findAll())
                .anySatisfy(e -> assertThat(e.getTopic()).isEqualTo(CorrespondenceEventPublisher.TOPIC_CORRESPONDENCE_DISPATCHED));

        mockMvc.perform(get("/api/v1/notices/my-inbox")
                        .header("Authorization", "Bearer " + citJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].noticeUuid").value(noticeUuid));

        mockMvc.perform(patch("/api/v1/notices/" + noticeUuid + "/read")
                        .header("Authorization", "Bearer " + citJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveryStatus").value("READ"));
    }
}
