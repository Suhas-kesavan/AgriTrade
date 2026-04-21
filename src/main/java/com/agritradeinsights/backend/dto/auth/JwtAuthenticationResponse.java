package com.agritradeinsights.backend.dto.auth;

import com.agritradeinsights.backend.dto.users.UserDto;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class JwtAuthenticationResponse {
    private String message;
    private UserDto userDetails; // Send back user details

    public JwtAuthenticationResponse(String message, UserDto userDetails) {
        this.message = message;
        this.userDetails = userDetails;
    }
}
