package com.lms.auth;

import com.lms.auth.AuthDtos.ChangePasswordRequest;
import com.lms.auth.AuthDtos.LoginRequest;
import com.lms.auth.AuthDtos.MeResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

import static com.lms.security.SecurityUtils.currentUserId;

/** Logout is handled by Spring Security's LogoutFilter at POST /api/auth/logout (see SecurityConfig). */
@Tag(name = "Auth")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Ensures the XSRF-TOKEN cookie is set (call once before the first POST)")
    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName());
    }

    @Operation(summary = "Log in; on success the response sets the LMS_SESSION cookie")
    @PostMapping("/login")
    public MeResponse login(@Valid @RequestBody LoginRequest request,
                            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        return authService.login(request, httpRequest, httpResponse);
    }

    @GetMapping("/me")
    public MeResponse me() {
        return authService.me(currentUserId());
    }

    @PostMapping("/change-password")
    public MeResponse changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                     HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        return authService.changePassword(currentUserId(), request, httpRequest, httpResponse);
    }
}
