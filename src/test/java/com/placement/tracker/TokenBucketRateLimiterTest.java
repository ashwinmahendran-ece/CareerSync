package com.placement.tracker;

import com.placement.tracker.security.RateLimitingFilter;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class TokenBucketRateLimiterTest {

    @Test
    void allowsFiveAttemptsThenBlocksSixthOnLoginAndApply() throws Exception {
        RateLimitingFilter filter = new RateLimitingFilter(null);
        ReflectionTestUtils.setField(filter, "enabled", true);
        ReflectionTestUtils.setField(filter, "bucketCapacity", 5);
        ReflectionTestUtils.setField(filter, "refillTokens", 5);
        ReflectionTestUtils.setField(filter, "windowSeconds", 60L);
        ReflectionTestUtils.setField(filter, "redisEnabled", false);

        FilterChain passThrough = (req, res) -> {};

        // 5 login attempts allowed
        for (int i = 0; i < 5; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/auth/login");
            req.setRemoteAddr("10.0.0.1");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, passThrough);
            assertThat(res.getStatus()).isEqualTo(200);
        }

        // 6th login attempt -> 429 Too Many Requests
        MockHttpServletRequest blockedLogin = new MockHttpServletRequest("POST", "/auth/login");
        blockedLogin.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse blockedLoginRes = new MockHttpServletResponse();
        filter.doFilter(blockedLogin, blockedLoginRes, passThrough);
        assertThat(blockedLoginRes.getStatus()).isEqualTo(429);
        assertThat(blockedLoginRes.getHeader("X-RateLimit-Remaining")).isEqualTo("0");

        // 5 student drive apply attempts allowed, 6th -> 429
        for (int i = 0; i < 5; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/student/drives/1/apply");
            req.setRemoteAddr("10.0.0.1");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, passThrough);
            assertThat(res.getStatus()).isEqualTo(200);
        }

        MockHttpServletRequest blockedApply = new MockHttpServletRequest("POST", "/student/drives/2/apply");
        blockedApply.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse blockedApplyRes = new MockHttpServletResponse();
        filter.doFilter(blockedApply, blockedApplyRes, passThrough);
        assertThat(blockedApplyRes.getStatus()).isEqualTo(429);
    }
}
