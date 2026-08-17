package com.learning.employeemanagement.security.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.session.data.redis.config.annotation.web.http.EnableRedisHttpSession;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;

/**
 * Session storage lives in Redis (was already true at the gateway; unchanged
 * by the monolith refactor, just moved in-process). The cookie itself is the
 * only thing the browser ever sees - no token of any kind reaches the SPA.
 */
@Configuration
@EnableRedisHttpSession(redisNamespace = "employee-management:session")
public class SessionConfig {

    @Bean
    public CookieSerializer cookieSerializer() {
        DefaultCookieSerializer serializer = new DefaultCookieSerializer();
        serializer.setCookieName("SESSION");
        serializer.setUseHttpOnlyCookie(true);
        serializer.setSameSite("Lax");
        serializer.setUseSecureCookie(false); // dev; set true once served over HTTPS
        serializer.setCookiePath("/");
        return serializer;
    }
}
