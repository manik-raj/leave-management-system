package com.lms.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.util.StringUtils;

import java.util.function.Supplier;

/**
 * CSRF for a single-page app (pattern from the Spring Security reference docs).
 * <p>
 * Session cookies are sent automatically by the browser, so a malicious site could make the browser send
 * a request with the user's session (CSRF). Defence: the server puts a random token in a readable
 * {@code XSRF-TOKEN} cookie; our React app copies it into the {@code X-XSRF-TOKEN} header. Another site
 * cannot read our cookie, so it cannot forge the header.
 * <ul>
 *   <li>Header value (sent by the SPA) is the raw token -> resolve it plainly.</li>
 *   <li>Request parameter (server-rendered forms) is BREACH-protected (XOR-masked) -> resolve with XOR handler.</li>
 * </ul>
 */
public final class SpaCsrfTokenRequestHandler implements CsrfTokenRequestHandler {

    private final CsrfTokenRequestHandler plain = new CsrfTokenRequestAttributeHandler();
    private final CsrfTokenRequestHandler xor = new XorCsrfTokenRequestAttributeHandler();

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, Supplier<CsrfToken> csrfToken) {
        this.xor.handle(request, response, csrfToken);
        // Load the (deferred) token so the XSRF-TOKEN cookie is always written to the response.
        csrfToken.get();
    }

    @Override
    public String resolveCsrfTokenValue(HttpServletRequest request, CsrfToken csrfToken) {
        String headerValue = request.getHeader(csrfToken.getHeaderName());
        return (StringUtils.hasText(headerValue) ? this.plain : this.xor).resolveCsrfTokenValue(request, csrfToken);
    }
}
