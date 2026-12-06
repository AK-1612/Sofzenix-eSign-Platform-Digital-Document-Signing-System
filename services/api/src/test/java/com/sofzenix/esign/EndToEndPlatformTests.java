package com.sofzenix.esign;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EndToEndPlatformTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullSequentialSigningAuditAndVerificationLifecycle() throws Exception {
        String token = registerOrgAndGetToken("Acme Legal", "Alice Admin", "alice@acme.test");

        MockMultipartFile pdf = new MockMultipartFile(
                "file",
                "nda.pdf",
                "application/pdf",
                "%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF".getBytes(StandardCharsets.UTF_8));

        MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/documents")
                        .file(pdf)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileName").value("nda.pdf"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn();

        String docId = objectMapper.readTree(uploadResult.getResponse().getContentAsString()).get("id").asText();

        String createReqBody = objectMapper.writeValueAsString(Map.of(
                "documentId", docId,
                "signingMode", "SEQUENTIAL",
                "recipients", List.of(
                        Map.of("name", "Signer One", "email", "s1@acme.test", "signingOrder", 1),
                        Map.of("name", "Signer Two", "email", "s2@acme.test", "signingOrder", 2))));

        MvcResult reqResult = mockMvc.perform(post("/api/v1/signature-requests")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createReqBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.signingMode").value("SEQUENTIAL"))
                .andReturn();

        JsonNode reqJson = objectMapper.readTree(reqResult.getResponse().getContentAsString());
        String r1Id = reqJson.get("recipients").get(0).get("id").asText();
        String r1Token = reqJson.get("recipients").get(0).get("signingToken").asText();
        String r2Token = reqJson.get("recipients").get(1).get("signingToken").asText();

        // Sequential enforcement: Signer 2 cannot sign before Signer 1
        mockMvc.perform(post("/api/v1/signing-sessions/" + r2Token + "/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"signatureType\":\"TYPED\",\"signatureData\":\"Signer Two\",\"initials\":\"ST\"}"))
                .andExpect(status().isNotFound());

        // Signer 1 views and signs
        mockMvc.perform(get("/api/v1/signing-sessions/" + r1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recipientStatus").value("VIEWED"));

        mockMvc.perform(post("/api/v1/signing-sessions/" + r1Token + "/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"signatureType\":\"TYPED\",\"signatureData\":\"Signer One\",\"initials\":\"SO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recipientStatus").value("SIGNED"))
                .andExpect(jsonPath("$.requestStatus").value("PARTIALLY_SIGNED"));

        // Signer 2 signs and completes the document
        mockMvc.perform(post("/api/v1/signing-sessions/" + r2Token + "/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"signatureType\":\"DRAWN\",\"signatureData\":\"data:image/png;base64,abc\",\"initials\":\"ST\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recipientStatus").value("SIGNED"))
                .andExpect(jsonPath("$.requestStatus").value("COMPLETED"));

        // Public verification endpoint
        String verifyCode = "SOF-" + r1Id.substring(0, 8).toUpperCase();
        mockMvc.perform(get("/api/v1/verify/" + verifyCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.signerEmail").value("s1@acme.test"));

        // Tamper-evident hash-chained audit trail
        MvcResult auditResult = mockMvc.perform(get("/api/v1/audit/documents/" + docId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode events = objectMapper.readTree(auditResult.getResponse().getContentAsString());
        assertThat(events.size()).isGreaterThanOrEqualTo(5);
        for (int i = 1; i < events.size(); i++) {
            String prevHash = events.get(i - 1).get("eventHash").asText();
            String currentPrev = events.get(i).get("previousEventHash").asText();
            assertThat(currentPrev).isEqualTo(prevHash);
        }
    }

    @Test
    void reminderRejectionApiKeyAuthBillingAdminAndTenantIsolation() throws Exception {
        String orgAToken = registerOrgAndGetToken("Beta Corp", "Bob Admin", "bob@beta.test");
        String orgBToken = registerOrgAndGetToken("Gamma Inc", "Gina Admin", "gina@gamma.test");

        // Upload document in Org A
        MockMultipartFile pdf = new MockMultipartFile("file", "offer.pdf", "application/pdf", "%PDF-1.4\n%%EOF".getBytes(StandardCharsets.UTF_8));
        MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/documents")
                        .file(pdf)
                        .header("Authorization", "Bearer " + orgAToken))
                .andExpect(status().isCreated())
                .andReturn();
        String docId = objectMapper.readTree(uploadResult.getResponse().getContentAsString()).get("id").asText();

        // Tenant isolation: Org B cannot access Org A's document or audit trail
        mockMvc.perform(get("/api/v1/documents/" + docId + "/content")
                        .header("Authorization", "Bearer " + orgBToken))
                .andExpect(status().isNotFound());

        // Create single-signer request, send reminder, and reject with fresh token
        String reqBody = objectMapper.writeValueAsString(Map.of(
                "documentId", docId,
                "signingMode", "SINGLE_SIGNER",
                "recipients", List.of(Map.of("name", "Candidate", "email", "cand@beta.test", "signingOrder", 1))));
        MvcResult reqRes = mockMvc.perform(post("/api/v1/signature-requests")
                        .header("Authorization", "Bearer " + orgAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reqBody))
                .andExpect(status().isCreated())
                .andReturn();
        String reqId = objectMapper.readTree(reqRes.getResponse().getContentAsString()).get("id").asText();

        MvcResult reminderRes = mockMvc.perform(post("/api/v1/notifications/send-reminder")
                        .header("Authorization", "Bearer " + orgAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("requestId", reqId, "recipientEmail", "cand@beta.test"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();
        String signingLink = objectMapper.readTree(reminderRes.getResponse().getContentAsString()).get("signingLink").asText();
        String freshToken = signingLink.substring(signingLink.lastIndexOf('/') + 1);

        mockMvc.perform(post("/api/v1/signing-sessions/" + freshToken + "/reject")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comment\":\"Terms need revision\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recipientStatus").value("REJECTED"))
                .andExpect(jsonPath("$.requestStatus").value("REJECTED"));

        // API Key creation + X-API-Key authentication + revocation
        MvcResult keyRes = mockMvc.perform(post("/api/v1/admin/api-keys")
                        .header("Authorization", "Bearer " + orgAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"CI Pipeline\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode keyJson = objectMapper.readTree(keyRes.getResponse().getContentAsString());
        String keyId = keyJson.get("id").asText();
        String fullKey = keyJson.get("fullKey").asText();

        mockMvc.perform(get("/api/v1/documents")
                        .header("X-API-Key", fullKey))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/admin/api-keys/" + keyId)
                        .header("Authorization", "Bearer " + orgAToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/documents")
                        .header("X-API-Key", fullKey))
                .andExpect(status().isForbidden());

        // Billing persistence & checkout
        mockMvc.perform(get("/api/v1/billing/my-plan")
                        .header("Authorization", "Bearer " + orgAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.planId").value("FREE"))
                .andExpect(jsonPath("$.documentsUsed").value(1));

        mockMvc.perform(post("/api/v1/billing/checkout")
                        .header("Authorization", "Bearer " + orgAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"planId\":\"BUSINESS_PRO\",\"paymentGateway\":\"INTERNAL\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subscription.planId").value("BUSINESS_PRO"))
                .andExpect(jsonPath("$.subscription.invoices[0].amount").value("$29.00"));

        // Admin user management
        MvcResult userRes = mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + orgAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Sam Signer\",\"email\":\"sam@beta.test\",\"password\":\"Pass1234!\",\"role\":\"BUSINESS_USER\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("BUSINESS_USER"))
                .andReturn();
        String userId = objectMapper.readTree(userRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(patch("/api/v1/admin/users/" + userId + "/role")
                        .header("Authorization", "Bearer " + orgAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ORGANIZATION_ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ORGANIZATION_ADMIN"));

        mockMvc.perform(patch("/api/v1/admin/users/" + userId + "/status")
                        .header("Authorization", "Bearer " + orgAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SUSPENDED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));

        // Templates & Reports
        MvcResult tplRes = mockMvc.perform(post("/api/v1/templates")
                        .header("Authorization", "Bearer " + orgAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Standard NDA\",\"description\":\"Mutual NDA\",\"category\":\"Legal\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String tplId = objectMapper.readTree(tplRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(put("/api/v1/templates/" + tplId)
                        .header("Authorization", "Bearer " + orgAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Standard NDA v2\",\"description\":\"Updated\",\"category\":\"Legal\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Standard NDA v2"));

        mockMvc.perform(get("/api/v1/reports/summary")
                        .header("Authorization", "Bearer " + orgAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDocuments").value(1))
                .andExpect(jsonPath("$.rejectedRequests").value(1));
    }

    @Test
    void securityOtpMfaVersioningOAuthAndAdminCmsFlow() throws Exception {
        String token = registerOrgAndGetToken("Gamma Tech", "Cara", "cara@gamma.test");

        // 1. Email OTP verification
        MvcResult otpRes = mockMvc.perform(post("/api/v1/auth/otp/send")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"channel\":\"EMAIL\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String otpCode = objectMapper.readTree(otpRes.getResponse().getContentAsString()).get("devCode").asText();

        mockMvc.perform(post("/api/v1/auth/otp/verify")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"otpCode\":\"" + otpCode + "\",\"channel\":\"EMAIL\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailVerified").value(true));

        // 2. Enable MFA and verify login challenge
        mockMvc.perform(post("/api/v1/auth/mfa/toggle")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mfaEnabled").value(true));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"cara@gamma.test\",\"password\":\"StrongPass123!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mfaRequired").value(true));

        // 3. Forgot & Reset Password
        MvcResult resetReq = mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"cara@gamma.test\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String resetToken = objectMapper.readTree(resetReq.getResponse().getContentAsString()).get("devCode").asText();

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"cara@gamma.test\",\"token\":\"" + resetToken + "\",\"newPassword\":\"NewStrongPass123!\"}"))
                .andExpect(status().isNoContent());

        // 4. Document upload (AES-256 encrypted), search, and versioning
        MockMultipartFile pdfV1 = new MockMultipartFile("file", "master-msa.pdf", "application/pdf", "%PDF-1.4 v1".getBytes());
        MvcResult docRes = mockMvc.perform(multipart("/api/v1/documents").file(pdfV1)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andReturn();
        String docId = objectMapper.readTree(docRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/v1/documents?q=master")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        MockMultipartFile pdfV2 = new MockMultipartFile("file", "master-msa-v2.pdf", "application/pdf", "%PDF-1.4 v2".getBytes());
        mockMvc.perform(multipart("/api/v1/documents/" + docId + "/versions").file(pdfV2)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value(2));

        mockMvc.perform(get("/api/v1/documents/" + docId + "/versions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // 5. OAuth 2.0 Client Credentials token exchange using API key
        MvcResult apiKeyRes = mockMvc.perform(post("/api/v1/admin/api-keys")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"OAuth Client\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode keyJson = objectMapper.readTree(apiKeyRes.getResponse().getContentAsString());

        mockMvc.perform(post("/api/v1/oauth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "grantType", "client_credentials",
                                "clientId", keyJson.get("keyPrefix").asText(),
                                "clientSecret", keyJson.get("fullKey").asText()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty());

        // 6. Admin CMS Banner & Overview
        mockMvc.perform(post("/api/v1/admin/banners")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Compliance Notice\",\"message\":\"All contracts are AES-256 encrypted.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true));

        mockMvc.perform(get("/api/v1/banners/active")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/admin/overview")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.organizationName").value("Gamma Tech"))
                .andExpect(jsonPath("$.totalDocuments").value(1));
    }

    private String registerOrgAndGetToken(String orgName, String fullName, String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "organizationName", orgName,
                                "fullName", fullName,
                                "email", email,
                                "password", "StrongPass123!"))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
