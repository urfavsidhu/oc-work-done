package com.ocworkdone.shared.exceptions;

import java.time.Instant;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import com.ocworkdone.passport.face.FaceDetectorUnavailableException;
import com.ocworkdone.passport.layout.LayoutValidationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiErrorResponse> handleApiException(
            ApiException exception, HttpServletRequest request) {
        return response(exception.status(), exception.code(), exception.getMessage(), request);
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ApiErrorResponse> handleNotFound(HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, "NOT_FOUND", "The requested resource was not found.", request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodNotAllowed(HttpServletRequest request) {
        return response(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED",
                "The HTTP method is not supported for this resource.", request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidRequest(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
        List<ApiErrorDetail> errors = exception.getBindingResult().getFieldErrors().stream()
                .limit(20)
                .map(error -> new ApiErrorDetail(error.getField(), "INVALID_VALUE", error.getDefaultMessage() == null
                        ? "The value is invalid." : error.getDefaultMessage()))
                .toList();
        return invalidFields(errors, request);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleUploadTooLarge(HttpServletRequest request) {
        return response(HttpStatus.PAYLOAD_TOO_LARGE, "REQUEST_TOO_LARGE", "The multipart request exceeds the configured size limit.", request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleUnsupportedMediaType(HttpServletRequest request) {
        return response(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE", "The request content type is not supported.", request);
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingPart(HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST,"MISSING_REQUEST_PART","A required multipart part is missing.",request);
    }

    @ExceptionHandler(FaceDetectorUnavailableException.class)
    public ResponseEntity<ApiErrorResponse> handleDetectorUnavailable(HttpServletRequest request) {
        return response(HttpStatus.SERVICE_UNAVAILABLE,"MODEL_UNAVAILABLE","Automatic face detection is unavailable because no local detector is configured.",request);
    }

    @ExceptionHandler(LayoutValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleLayoutValidation(LayoutValidationException exception,HttpServletRequest request) {
        return response(HttpStatus.UNPROCESSABLE_ENTITY,exception.code(),exception.getMessage(),request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableBody(HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "The JSON request part is invalid.", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpectedException(HttpServletRequest request) {
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "The request could not be completed.", request);
    }

    private ResponseEntity<ApiErrorResponse> response(
            HttpStatus status, String code, String detail, HttpServletRequest request) {
        return response(status, code, detail, request, List.of());
    }

    private ResponseEntity<ApiErrorResponse> invalidFields(List<ApiErrorDetail> errors, HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "One or more request fields are invalid.", request, errors);
    }

    private ResponseEntity<ApiErrorResponse> response(
            HttpStatus status, String code, String detail, HttpServletRequest request, List<ApiErrorDetail> errors) {
        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(), status.value(), code, status.getReasonPhrase(), detail, request.getRequestURI(), errors);
        return ResponseEntity.status(status).body(body);
    }
}
