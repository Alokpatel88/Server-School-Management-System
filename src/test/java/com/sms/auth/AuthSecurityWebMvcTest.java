package com.sms.auth;

import com.sms.auth.api.AppConfigController;
import com.sms.auth.api.AuthController;
import com.sms.auth.service.AuthenticationService;
import com.sms.shared.security.JwtAuthFilter;
import com.sms.shared.security.JwtUtil;
import com.sms.shared.security.RateLimitFilter;
import com.sms.shared.security.SecurityConfig;
import com.sms.shared.tenant.TenantSchemaManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AuthController.class, AppConfigController.class})
@Import({SecurityConfig.class, RateLimitFilter.class, JwtAuthFilter.class, JwtUtil.class})
@TestPropertySource(properties = {
        "app.jwt.secret=test-only-secret-key-at-least-32-bytes-long-for-webmvc-test"
})
class AuthSecurityWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthenticationService authenticationService;

    @MockitoBean
    private TenantSchemaManager tenantSchemaManager;

    @Test
    void publicAppConfigEndpointIsAccessibleWithoutAuth() throws Exception {
        mockMvc.perform(get("/api/v1/public/app-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.minAndroidVersion").exists());
    }

    @Test
    void protectedEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout").param("deviceId", "dev-1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginEndpointEnforcesBucket4jRateLimit() throws Exception {
        String payload = "{\"email\":\"a@b.com\",\"password\":\"Secret@123\",\"deviceId\":\"d1\",\"platform\":\"WEB\"}";
        for (int i = 0; i < 15; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .header("X-Forwarded-For", "198.51.100.42")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "198.51.100.42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.errorCode").value("RATE_LIMIT_EXCEEDED"));
    }
}
