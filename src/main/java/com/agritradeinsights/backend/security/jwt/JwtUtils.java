package com.agritradeinsights.backend.security.jwt;

import com.agritradeinsights.backend.security.services.UserDetailsImpl;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class JwtUtils {
    private static final Logger logger = LoggerFactory.getLogger(JwtUtils.class);

    @Value("${jwt.secret}") // From application.properties
    private String jwtSecret;

    @Value("${jwt.expiration.ms}") // From application.properties
    private int jwtExpirationMs;

    @Value("${jwt.cookieName}") // Define in application.properties (e.g., jwt.cookieName=accessToken)
    private String jwtCookieName;


    // Generates the ACCESS token string using email
    public String generateAccessToken(String email) {
        return Jwts.builder()
                .subject(email)
                .issuedAt(new Date())
                .expiration(new Date((new Date()).getTime() + jwtExpirationMs))
                .signWith(key())
                .compact();
    }

    // Creates the HttpOnly cookie for the ACCESS token
    public ResponseCookie generateAccessJwtCookie(UserDetailsImpl userPrincipal) {
        String jwt = generateAccessToken(userPrincipal.getEmail());
        // Using the specific Access Token cookie name and expiration
        return ResponseCookie.from(jwtCookieName, jwt)
                .path("/api")
                .maxAge(jwtExpirationMs / 1000) // Use access token duration
                .httpOnly(true)
                .secure(true) // Should be true in prod
                .sameSite("Strict") // Or Lax
                .build();
    }

    // --- Refresh Token Cookie Creation Helper (uses RefreshTokenService results) ---
    // Moved cookie creation logic here to keep it consistent

    @Value("${jwt.refresh.cookieName}") // Inject refresh token cookie name
    private String jwtRefreshCookieName;

    public ResponseCookie generateRefreshJwtCookie(String refreshToken, long durationMs) {
        // Using the specific Refresh Token cookie name and duration
        return ResponseCookie.from(jwtRefreshCookieName, refreshToken)
                .path("/api/auth/token/refresh") // Specific path for refresh token
                .maxAge(durationMs / 1000) // Use refresh token duration
                .httpOnly(true)
                .secure(true) // Should be true in prod
                .sameSite("Strict")
                .build();
    }


    // --- Common methods remain ---
    public ResponseCookie getCleanJwtCookie(String cookieName, String path) { // Make generic for cleaning
        return ResponseCookie.from(cookieName, null)
                .path(path) // Use appropriate path
                .maxAge(0)
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .build();
    }

    // Get specific cookie (Helper)
    public String getJwtFromCookies(HttpServletRequest request, String cookieName) {
        Cookie cookie = WebUtils.getCookie(request, cookieName);
        if (cookie != null) {
            return cookie.getValue();
        } else {
            return null;
        }
    }

    // Reuse for getting Access Token specifically
    public String getAccessJwtFromCookies(HttpServletRequest request) {
        return getJwtFromCookies(request, jwtCookieName);
    }
    // Reuse for getting Refresh Token specifically
    public String getRefreshJwtFromCookies(HttpServletRequest request) {
        return getJwtFromCookies(request, jwtRefreshCookieName);
    }


    // Validate the JWT
    public boolean validateJwtToken(String authToken) {
        try {
            Jwts.parser().verifyWith(key()).build().parseSignedClaims(authToken);
            return true;
        } catch (MalformedJwtException e) {
            logger.error("Invalid JWT token: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            logger.error("JWT token is expired: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            logger.error("JWT token is unsupported: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            logger.error("JWT claims string is empty: {}", e.getMessage());
        } catch (Exception e) { // Catch broader security exceptions if using newer jjwt versions
            logger.error("JWT validation error: {}", e.getMessage());
        }
        return false;
    }

    // Extract username from JWT
    public String getEmailFromJwtToken(String token) { // Renamed from getUserNameFromJwtToken
        return Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload().getSubject();
    }

    // Generate the signing key from the secret
    private SecretKey key() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
    }

}
