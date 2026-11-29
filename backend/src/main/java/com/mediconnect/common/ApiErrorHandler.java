package com.mediconnect.common;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/** Every error reaches the frontend as {"message": "..."}; its API client shows that text. */
@RestControllerAdvice
public class ApiErrorHandler {

	private static final Logger log = LoggerFactory.getLogger(ApiErrorHandler.class);

	@ExceptionHandler(ApiException.class)
	ResponseEntity<Map<String, String>> api(ApiException e) {
		return body(e.status(), e.getMessage());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<Map<String, String>> invalid(MethodArgumentNotValidException e) {
		var error = e.getBindingResult().getAllErrors().get(0);
		return body(HttpStatus.BAD_REQUEST, error.getDefaultMessage());
	}

	@ExceptionHandler(HandlerMethodValidationException.class)
	ResponseEntity<Map<String, String>> invalidParams(HandlerMethodValidationException e) {
		return body(HttpStatus.BAD_REQUEST, e.getAllErrors().get(0).getDefaultMessage());
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	ResponseEntity<Map<String, String>> unreadable(HttpMessageNotReadableException e) {
		return body(HttpStatus.BAD_REQUEST, "The request body is not valid");
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	ResponseEntity<Map<String, String>> tooLarge(MaxUploadSizeExceededException e) {
		return body(HttpStatus.PAYLOAD_TOO_LARGE, "Files must be under 10 MB");
	}

	@ExceptionHandler(RestClientException.class)
	ResponseEntity<Map<String, String>> identityDown(RestClientException e) {
		log.error("Call to Keycloak failed", e);
		return body(HttpStatus.BAD_GATEWAY, "The sign-in service is not reachable. Please try again.");
	}

	private static ResponseEntity<Map<String, String>> body(HttpStatus status, String message) {
		return ResponseEntity.status(status).body(Map.of("message", message));
	}
}
