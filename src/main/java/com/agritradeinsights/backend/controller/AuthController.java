package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.MessageResponse;
import com.agritradeinsights.backend.dto.PasswordResetConfirmDto;
import com.agritradeinsights.backend.dto.PasswordResetRequestDto;
import com.agritradeinsights.backend.dto.auth.JwtAuthenticationResponse;
import com.agritradeinsights.backend.dto.auth.LoginRequest;
import com.agritradeinsights.backend.dto.auth.SignUpRequest;
import com.agritradeinsights.backend.dto.users.UserDto;
import com.agritradeinsights.backend.entity.Role;
import com.agritradeinsights.backend.entity.User;
import com.agritradeinsights.backend.entity.UserRefreshToken;
import com.agritradeinsights.backend.entity.enums.ERole;
import com.agritradeinsights.backend.exception.TokenRefreshException;
import com.agritradeinsights.backend.mapper.UserMapper;
import com.agritradeinsights.backend.repository.RoleRepository;
import com.agritradeinsights.backend.repository.UserRepository;
import com.agritradeinsights.backend.security.jwt.JwtUtils;
import com.agritradeinsights.backend.security.services.UserDetailsImpl;
import com.agritradeinsights.backend.service.PasswordResetService;
import com.agritradeinsights.backend.service.RefreshTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@CrossOrigin(origins = "*", maxAge = 3600) // Or configure CORS globally as shown in WebSecurityConfig
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class); // Logger

    @Autowired
    AuthenticationManager authenticationManager;

    @Autowired
    UserRepository userRepository;

    @Autowired
    RoleRepository roleRepository;

    @Autowired
    PasswordEncoder encoder;

    @Autowired
    JwtUtils jwtUtils;

    @Autowired
    RefreshTokenService refreshTokenService; // Inject RefreshTokenService

    @Autowired
    UserMapper userMapper;

    @Autowired
    private PasswordResetService passwordResetService; // Inject PasswordResetService


    @Value("${jwt.refresh.duration.ms}") // Inject duration to pass to cookie helper
    private Long refreshTokenDurationMs;


    @Value("${jwt.cookieName}")
    private String accessTokenCookieName; // Access token cookie name
    @Value("${jwt.refresh.cookieName}")
    private String refreshTokenCookieName; // Refresh token cookie name


    @PostMapping("/signin") // Keep path
    public ResponseEntity<?> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {

        Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(loginRequest.getEmail(), loginRequest.getPassword()));

        SecurityContextHolder.getContext().setAuthentication(authentication);

        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

        // Generate ACCESS token cookie using JwtUtils
        ResponseCookie jwtAccessCookie = jwtUtils.generateAccessJwtCookie(userDetails);

        // Create/Get REFRESH token from the database via service
        UserRefreshToken refreshToken = refreshTokenService.createRefreshToken(userDetails.getId());

        // Generate REFRESH token cookie using JwtUtils helper
        ResponseCookie jwtRefreshCookie = jwtUtils.generateRefreshJwtCookie(refreshToken.getToken(), refreshTokenDurationMs);


        List<String> roles = userDetails.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();

        UserDto userDto = userMapper.userDetailsToUserDto(userDetails);

        // Set BOTH cookies in the response header
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, jwtAccessCookie.toString()).header(HttpHeaders.SET_COOKIE, jwtRefreshCookie.toString()) // Add second Set-Cookie header
                .body(new JwtAuthenticationResponse("Login successful!", userDto));
    }

    @PostMapping("/signup")
    public ResponseEntity<?> registerUser(@Valid @RequestBody SignUpRequest signUpRequest) {

        if (userRepository.existsByEmail(signUpRequest.getEmail())) {
            return ResponseEntity.badRequest().body(new MessageResponse("Error: Email is already in use!"));
        }

        User user = new User(signUpRequest.getEmail(), // Use email
                encoder.encode(signUpRequest.getPassword()), signUpRequest.getFirstName(), signUpRequest.getLastName());

        Set<String> strRoles = signUpRequest.getRoles();
        Set<Role> roles = new HashSet<>();

        if (strRoles == null || strRoles.isEmpty()) {
            // Default role if none provided (e.g., ROLE_USER or ROLE_FARMER)
            Role userRole = roleRepository.findByName(ERole.ROLE_USER).orElseThrow(() -> new RuntimeException("Error: Default Role FARMER is not found."));
            roles.add(userRole);
        } else {
            strRoles.forEach(role -> {
                switch (role.toLowerCase()) {
                    case "admin":
                        Role adminRole = roleRepository.findByName(ERole.ROLE_ADMIN).orElseThrow(() -> new RuntimeException("Error: Role ADMIN is not found."));
                        roles.add(adminRole);
                        break;
                    case "officer":
                        Role officerRole = roleRepository.findByName(ERole.ROLE_REGIONAL_OFFICER).orElseThrow(() -> new RuntimeException("Error: Role OFFICER is not found."));
                        roles.add(officerRole);
                        break;
                    case "trader":
                        Role traderRole = roleRepository.findByName(ERole.ROLE_TRADER).orElseThrow(() -> new RuntimeException("Error: Role TRADER is not found."));
                        roles.add(traderRole);
                        break;
                    case "farmer":
                        Role farmerRole = roleRepository.findByName(ERole.ROLE_FARMER).orElseThrow(() -> new RuntimeException("Error: Role FARMER is not found."));
                        roles.add(farmerRole);
                        break;
                    default: // Default to User/Farmer if role name is unrecognized
                        Role userRole = roleRepository.findByName(ERole.ROLE_USER) // Or ROLE_FARMER
                                .orElseThrow(() -> new RuntimeException("Error: Default Role USER is not found."));
                        roles.add(userRole);
                }
            });
        }

        user.setRoles(roles);
        userRepository.save(user);

        return ResponseEntity.ok(new MessageResponse("User registered successfully!"));
    }


    @PostMapping("/token/refresh")
    public ResponseEntity<?> refreshToken(HttpServletRequest request) {
        // 1. Get refresh token from cookie
        String requestRefreshToken = jwtUtils.getRefreshJwtFromCookies(request);

        if ((requestRefreshToken != null) && (requestRefreshToken.length() > 0)) {
            // 2. Find token in DB and verify
            return refreshTokenService.findByToken(requestRefreshToken).map(refreshTokenService::verifyExpiration) // Throws TokenRefreshException if expired
                    .map(UserRefreshToken::getUser).map(user -> {
                        // 3. Generate new access token
                        ResponseCookie jwtAccessCookie = jwtUtils.generateAccessJwtCookie(UserDetailsImpl.build(user)); // Build UserDetails to pass

                        log.info("Successfully refreshed token for user: {}", user.getEmail());

                        // 4. Return response with new access token cookie (empty body)
                        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, jwtAccessCookie.toString()).body(new MessageResponse("Token refreshed successfully!")); // Or empty body: .build()

                    })
                    // If findByToken failed or verifyExpiration threw TokenRefreshException (caught by handler)
                    // Or more explicitly handle not found case:
                    .orElseThrow(() -> new TokenRefreshException(requestRefreshToken, "Refresh token not found in database!"));
        }

        // If cookie was missing or empty
        // Use the custom exception which results in 403 Forbidden
        throw new TokenRefreshException(null, "Refresh token is missing or empty.");
        // Alternatively, return a 400 or 401 response directly:
        // return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new MessageResponse("Refresh token is missing."));
    }


    @PostMapping("/signout")
    // No @PreAuthorize needed here as AuthTokenFilter runs first.
    // If filter passes, we have authenticated context. If not, filter chain stops (or AuthEntryPoint handles).
    // Requires CSRF token if CSRF protection is enabled.
    public ResponseEntity<?> logoutUser(HttpServletRequest request) {
        // Pass request if needed, maybe not strictly necessary here
        // Get user ID from current security context
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Long userId = null;

        if (authentication != null && authentication.getPrincipal() instanceof UserDetailsImpl userDetails) {
            userId = userDetails.getId();
            log.info("Signing out user ID: {}", userId); // Log who is signing out
            // Invalidate the refresh token in the database
            try {
                refreshTokenService.deleteByUserId(userId);
                log.info("Refresh token deleted for user ID: {}", userId);
            } catch (Exception e) {
                // Log error but proceed with clearing cookies anyway
                log.error("Error deleting refresh token for user ID {}: {}", userId, e.getMessage());
            }
        } else {
            // Should not happen if AuthTokenFilter worked, but log if it does
            log.warn("User details not found in security context during signout for request: {}", request.getRequestURI());
            // Proceed to clear cookies even if backend token deletion fails or user context is missing
        }

        // Generate cookies to clear the existing ones on the client
        // Use the correct names and paths
        ResponseCookie cleanAccessCookie = jwtUtils.getCleanJwtCookie(accessTokenCookieName, "/api"); // Path for access token
        ResponseCookie cleanRefreshCookie = jwtUtils.getCleanJwtCookie(refreshTokenCookieName, "/api/auth/token/refresh"); // Path for refresh token

        // Clear the security context
        SecurityContextHolder.clearContext();

        // Return response telling the browser to clear cookies
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cleanAccessCookie.toString()).header(HttpHeaders.SET_COOKIE, cleanRefreshCookie.toString()).body(new MessageResponse("You've been signed out successfully!"));
    }


    // --- GET /user endpoint (next step) ---
    @GetMapping("/user")
    @PreAuthorize("isAuthenticated()") // Ensures only authenticated users can access
    public ResponseEntity<UserDto> getUserProfile() {
        // Retrieve the authentication object from the security context
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        // The principal should be UserDetailsImpl as set by AuthTokenFilter
        if (authentication != null && authentication.getPrincipal() instanceof UserDetailsImpl userDetails) {

            // Extract roles as strings
            Set<String> roles = userDetails.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet());

            // Create the UserDto (ensure fields match UserDetailsImpl and UserDto definition)
            UserDto userDto = userMapper.userDetailsToUserDto(userDetails);

            return ResponseEntity.ok(userDto);
        } else {
            // This case should technically not be reached if @PreAuthorize works correctly,
            // but adding a fallback response is good practice.
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(null); // Or return an ErrorDetailsDto
        }
    }

    @PostMapping("/password/reset")
    public ResponseEntity<MessageResponse> requestPasswordReset(@Valid @RequestBody PasswordResetRequestDto requestDto) {
        // Service handles logic including checking if user exists and sending email
        // It doesn't throw an error if email not found for security reasons
        passwordResetService.initiatePasswordReset(requestDto.getEmail());
        // Return generic success message
        return ResponseEntity.ok(new MessageResponse("If an account with that email exists, a password reset link has been sent."));
    }

    @PostMapping("/password/reset/confirm")
    public ResponseEntity<MessageResponse> confirmPasswordReset(@Valid @RequestBody PasswordResetConfirmDto confirmDto) {
        // Service handles token validation and password update
        // Throws InvalidTokenException if token is bad (handled by GlobalExceptionHandler -> 400)
        passwordResetService.resetPassword(confirmDto.getToken(), confirmDto.getNewPassword());
        return ResponseEntity.ok(new MessageResponse("Password has been reset successfully."));
    }


}
