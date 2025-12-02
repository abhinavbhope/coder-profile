
package com.coderprofile.codeprofile_backend.controllers;

import com.coderprofile.codeprofile_backend.models.UserProfile;
import com.coderprofile.codeprofile_backend.repository.UserProfileRepository;
import com.coderprofile.codeprofile_backend.security.JwtAuthenticationFilter.AuthUser;
import com.coderprofile.codeprofile_backend.utils.JwtUtil;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final JwtUtil jwtUtil;
    private final UserProfileRepository userProfileRepository;// for optional re-issue or validity check

    /* 1.  Triggers Google OAuth flow (front-end simply opens this URL) */
    @GetMapping("/login")
    public Map<String, String> login() {
        // Tell SPA where to redirect user
        return Map.of("url", "http://localhost:8080/oauth2/authorization/google");
    }

    /* 2.  Current user info (we already had this) */
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(@AuthenticationPrincipal AuthUser authUser) {
        if (authUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "User not authenticated"));
        }

        // Fetch full user from MongoDB using authUser.id()
        UserProfile user = userProfileRepository.findById(authUser.id()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "User not found"));
        }

        return ResponseEntity.ok(Map.of(
                "userId", user.getId(),
                "email", user.getEmail(),
                "name", user.getFullName(),
                "picture", user.getProfilePictureUrl()
        ));
    }

    @GetMapping("/status")
    public Map<String, Boolean> status(HttpServletRequest request) {
        String token = null;
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if ("AUTH-TOKEN".equals(cookie.getName())) {
                    token = cookie.getValue();
                    break;
                }
            }
        }

        boolean valid = token != null && jwtUtil.validateToken(token);
        return Map.of("valid", valid);
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletResponse response) {
        Cookie cookie = new Cookie("AUTH-TOKEN", null);
        cookie.setHttpOnly(true);
        cookie.setSecure(true); // ✅ true in production (HTTPS)
        cookie.setPath("/");
        cookie.setMaxAge(0);
        cookie.setAttribute("SameSite", "Lax"); // ✅ Use Lax
        response.addCookie(cookie);

        return Map.of("message", "Logged out successfully");
    }
}
