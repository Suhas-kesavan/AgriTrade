package com.agritradeinsights.backend.exception;

 import org.springframework.http.HttpStatus;
 import org.springframework.web.bind.annotation.ResponseStatus;

 @ResponseStatus(HttpStatus.BAD_REQUEST) // 400 Bad Request for invalid/expired tokens
 public class InvalidTokenException extends RuntimeException {
     public InvalidTokenException(String tokenType, String message) {
         super(String.format("Invalid %s token: %s", tokenType, message));
     }
      public InvalidTokenException(String message) { // Constructor overload
         super(message);
     }
 }
