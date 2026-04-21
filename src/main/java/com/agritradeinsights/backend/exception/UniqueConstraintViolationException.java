package com.agritradeinsights.backend.exception;

 import org.springframework.http.HttpStatus;
 import org.springframework.web.bind.annotation.ResponseStatus;

 @ResponseStatus(HttpStatus.CONFLICT) // 409 Conflict is appropriate
 public class UniqueConstraintViolationException extends RuntimeException {
     public UniqueConstraintViolationException(String resourceName, String fieldName, Object fieldValue) {
         super(String.format("%s with %s '%s' already exists.", resourceName, fieldName, fieldValue));
     }
 }
