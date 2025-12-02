
package com.coderprofile.codeprofile_backend.security;

import com.coderprofile.codeprofile_backend.models.UserProfile;
import com.coderprofile.codeprofile_backend.repository.UserProfileRepository;
import com.coderprofile.codeprofile_backend.utils.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final UserProfileRepository userProfileRepository;
    private final JwtUtil jwtUtil;

    @Value("${app.frontend.url:http://localhost:9002}")
    private String frontendUrl;

    @Value("${app.cookie.secure:false}")
    private boolean cookieSecure;

    @Value("${app.jwt.expiration-hours:1}")
    private int jwtExpirationHours;

    // ✅ Allowlist of valid redirect URLs
    @Value("${app.frontend.allowed-redirects:http://localhost:9002,http://localhost:3000}")
    private List<String> allowedRedirects;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {

        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();

        String email    = oAuth2User.getAttribute("email");
        String name     = oAuth2User.getAttribute("name");
        String googleId = oAuth2User.getAttribute("sub");
        String picture  = oAuth2User.getAttribute("picture");

        if (email == null || email.isBlank()) {
            log.warn("OAuth2 login attempt with no email");
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Email not available from Google account");
            return;
        }

        Optional<UserProfile> existing = userProfileRepository.findByEmail(email);

        UserProfile profile;
        if (existing.isPresent()) {
            profile = existing.get();
            // ✅ Update user info in case it changed
            profile.setFullName(name);
            profile.setProfilePictureUrl(picture);
            profile.setGoogleId(googleId);
            log.info("Google login for existing user: {}", email);
        } else {
            profile = new UserProfile();
            profile.setEmail(email);
            profile.setFullName(name);
            profile.setGoogleId(googleId);
            profile.setProfilePictureUrl(picture);
            profile.setAuthProvider(UserProfile.AuthProvider.GOOGLE);
            log.info("Created new user from Google login: {}", email);
        }

        profile.setLastLoginAt(LocalDateTime.now());

        try {
            userProfileRepository.save(profile);
        } catch (Exception e) {
            log.error("Failed to save user profile for {}: {}", email, e.getMessage());
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to save user profile");
            return;
        }

        // ✅ Generate JWT with proper expiration
        int expirySeconds = jwtExpirationHours * 3600;
        String token = jwtUtil.generate(profile.getId(), email);

        // ✅ Create HttpOnly cookie with security attributes
        Cookie cookie = new Cookie("AUTH-TOKEN", token);
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure); // true in production
        cookie.setPath("/");
        cookie.setMaxAge(expirySeconds); // Match JWT expiration
        cookie.setAttribute("SameSite", "Lax"); // ✅ Use Lax for cross-origin redirects
        response.addCookie(cookie);

        // ✅ Validate redirect URL against allowlist
        String redirectUrl = validateRedirectUrl(request.getParameter("redirect"));

        log.info("Successful OAuth2 login for user: {}, redirecting to: {}", email, redirectUrl);
        getRedirectStrategy().sendRedirect(request, response, redirectUrl);
    }

    /**
     * ✅ Validates redirect URL against allowlist to prevent open redirect attacks
     */
    private String validateRedirectUrl(String requestedUrl) {
        if (requestedUrl != null && allowedRedirects.contains(requestedUrl)) {
            return requestedUrl;
        }
        // Default to configured frontend URL
        return frontendUrl;
    }
}
