package br.com.identidadevisual.security;

import br.com.identidadevisual.config.SecurityProperties;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityFiltersTest {

    @Test
    void shouldEnforceApiKeyWhenEnabledAndBypassNonApiPaths() throws Exception {
        SecurityProperties props = new SecurityProperties(true, "segredo-123", true, 60, 15);
        ApiKeyAuthenticationFilter filter = new ApiKeyAuthenticationFilter(props);

        // Sem credencial -> 401 RFC 7807
        MockHttpServletRequest unauthReq = new MockHttpServletRequest("GET", "/api/v1/skills");
        MockHttpServletResponse unauthResp = new MockHttpServletResponse();
        AtomicInteger chainCalls = new AtomicInteger();
        FilterChain chain = (req, resp) -> chainCalls.incrementAndGet();

        filter.doFilter(unauthReq, unauthResp, chain);
        assertThat(unauthResp.getStatus()).isEqualTo(401);
        assertThat(unauthResp.getContentType()).contains("application/problem+json");
        assertThat(unauthResp.getContentAsString()).contains("urn:identidade-visual:error:unauthorized");
        assertThat(chainCalls.get()).isZero();

        // X-API-Key valido -> passa
        MockHttpServletRequest headerReq = new MockHttpServletRequest("GET", "/api/v1/skills");
        headerReq.addHeader("X-API-Key", "segredo-123");
        MockHttpServletResponse headerResp = new MockHttpServletResponse();
        filter.doFilter(headerReq, headerResp, chain);
        assertThat(headerResp.getStatus()).isEqualTo(200);
        assertThat(chainCalls.get()).isEqualTo(1);

        // Authorization Bearer valido -> passa
        MockHttpServletRequest bearerReq = new MockHttpServletRequest("GET", "/api/v1/skills");
        bearerReq.addHeader("Authorization", "Bearer segredo-123");
        MockHttpServletResponse bearerResp = new MockHttpServletResponse();
        filter.doFilter(bearerReq, bearerResp, chain);
        assertThat(bearerResp.getStatus()).isEqualTo(200);
        assertThat(chainCalls.get()).isEqualTo(2);

        // /actuator/health -> nao filtrado
        MockHttpServletRequest healthReq = new MockHttpServletRequest("GET", "/actuator/health");
        MockHttpServletResponse healthResp = new MockHttpServletResponse();
        filter.doFilter(healthReq, healthResp, chain);
        assertThat(chainCalls.get()).isEqualTo(3);
    }

    @Test
    void shouldRejectAllWhenApiKeyEnabledWithBlankKey() throws Exception {
        SecurityProperties props = new SecurityProperties(true, "", false, 60, 15);
        ApiKeyAuthenticationFilter filter = new ApiKeyAuthenticationFilter(props);

        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/skills");
        req.addHeader("X-API-Key", "");
        MockHttpServletResponse resp = new MockHttpServletResponse();
        filter.doFilter(req, resp, (r1, r2) -> {});
        assertThat(resp.getStatus()).isEqualTo(401);
    }

    @Test
    void shouldEnforceTokenBucketRateLimitAndSeparateChatQuota() throws Exception {
        SecurityProperties props = new SecurityProperties(false, "", true, 5, 2);
        RateLimitingFilter filter = new RateLimitingFilter(props);

        AtomicInteger passed = new AtomicInteger();
        FilterChain chain = (req, resp) -> passed.incrementAndGet();

        // 2 chamadas para /messages passam, a 3a bloqueia (429)
        for (int i = 0; i < 2; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/sessions/s1/messages");
            req.setRemoteAddr("10.20.30.40");
            MockHttpServletResponse resp = new MockHttpServletResponse();
            filter.doFilter(req, resp, chain);
            assertThat(resp.getStatus()).isEqualTo(200);
            assertThat(resp.getHeader("X-RateLimit-Limit")).isEqualTo("2");
        }

        MockHttpServletRequest blockedReq = new MockHttpServletRequest("POST", "/api/v1/sessions/s1/messages");
        blockedReq.setRemoteAddr("10.20.30.40");
        MockHttpServletResponse blockedResp = new MockHttpServletResponse();
        filter.doFilter(blockedReq, blockedResp, chain);
        assertThat(blockedResp.getStatus()).isEqualTo(429);
        assertThat(blockedResp.getHeader("Retry-After")).isNotBlank();
        assertThat(blockedResp.getContentType()).contains("application/problem+json");
        assertThat(blockedResp.getContentAsString()).contains("urn:identidade-visual:error:rate-limit-exceeded");
        assertThat(passed.get()).isEqualTo(2);

        // Rota geral /skills do mesmo IP usa bucket separado (limite 5)
        MockHttpServletRequest skillsReq = new MockHttpServletRequest("GET", "/api/v1/skills");
        skillsReq.setRemoteAddr("10.20.30.40");
        MockHttpServletResponse skillsResp = new MockHttpServletResponse();
        filter.doFilter(skillsReq, skillsResp, chain);
        assertThat(skillsResp.getStatus()).isEqualTo(200);
        assertThat(passed.get()).isEqualTo(3);
    }
}
