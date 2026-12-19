package com.coffeechain.exception;

import com.coffeechain.models.dto.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Moi loi deu tra ve ApiResponse {status, success:false, message, data:null, errors?}.
 * - Loi nghiep vu (LocalizedException): dich qua khoa thong bao.
 * - Loi cua Spring (sai kieu, thieu param, sai Content-Type, 404 tai nguyen...): lop cha xu ly,
 *   handleExceptionInternal ben duoi doi ProblemDetail thanh ApiResponse.
 * - Loi khong luong truoc: 500, ghi log, khong lo chi tiet ra ngoai.
 */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @Qualifier("messageSource")
    private final MessageSource messages;

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(ResourceNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, localize(ex), null);
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadRequest(BadRequestException ex) {
        return error(HttpStatus.BAD_REQUEST, localize(ex), null);
    }

    // 409: trung du lieu / dang duoc su dung (vd xoa danh muc con san pham)
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiResponse<Void>> handleConflict(ConflictException ex) {
        return error(HttpStatus.CONFLICT, localize(ex), null);
    }
    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnauthorized(UnauthorizedException ex) {
        return error(HttpStatus.UNAUTHORIZED, localize(ex), null);
    }
    // Du phong khi hai yeu cau trung nhau cung luc va vuot qua buoc kiem tra o service (vd ten danh muc)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Vi pham rang buoc du lieu: {}", ex.getMostSpecificCause().getMessage());
        return error(HttpStatus.CONFLICT, message("error.conflict"), null);
    }

    // ?sort=truongkhongtontai tren cac API danh sach phan trang. Tuy noi sinh ra loi, Spring Data co the nem
    // PropertyReferenceException hoac boc no trong InvalidDataAccessApiUsageException, nen bat ca hai.
    @ExceptionHandler(InvalidDataAccessApiUsageException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataAccessUsage(InvalidDataAccessApiUsageException ex) {
        return handleUnexpected(ex);
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleForbidden() {
        return error(HttpStatus.FORBIDDEN, message("error.forbidden"), null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception ex) {
        if (isInvalidSort(ex)) {
            return error(HttpStatus.BAD_REQUEST, message("error.invalidSort"), null);
        }
        log.error("Loi khong xu ly duoc", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, message("error.internal"), null);
    }

    // Loi @Valid: message chung + errors theo tung truong, deu da dich
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> errors.putIfAbsent(e.getField(), fieldErrorMessage(e)));

        return handleExceptionInternal(ex, ApiResponse.error(status, message("error.badRequest"), errors),
                headers, status, request);
    }

    // Diem chung cho moi loi do lop cha xu ly: doi ProblemDetail thanh ApiResponse
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        // Khong de ProblemDetail mac dinh cua Spring (tieng Anh) lot ra response.
        if (statusCode.is4xxClientError() && !(body instanceof ApiResponse<?>)) {
            body = ApiResponse.error(statusCode, springErrorMessage(ex), null);
        }
        if (body == null && ex instanceof ErrorResponse errorResponse) {
            body = errorResponse.updateAndGetBody(messages, LocaleContextHolder.getLocale());
        }
        if (body instanceof ProblemDetail problem) {
            body = ApiResponse.error(statusCode, problem.getDetail(), null);
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request);
    }

    private ResponseEntity<ApiResponse<Void>> error(HttpStatus status, String message, Map<String, String> errors) {
        return ResponseEntity.status(status).body(ApiResponse.error(status, message, errors));
    }

    private String localize(LocalizedException ex) {
        return messages.getMessage(ex.getMessageKey(), ex.getArgs(), ex.getMessageKey(),
                LocaleContextHolder.getLocale());
    }

    private String message(String key) {
        return message(key, new Object[0]);
    }

    private String message(String key, Object... args) {
        return messages.getMessage(key, args, key, LocaleContextHolder.getLocale());
    }

    private static boolean isInvalidSort(Throwable ex) {
        for (Throwable t = ex; t != null; t = (t.getCause() == t ? null : t.getCause())) {
            if ("PropertyReferenceException".equals(t.getClass().getSimpleName())) {
                return true;
            }
            String text = t.getMessage();
            if (text != null && (text.contains("Unable to locate Attribute") || text.contains("No property"))) {
                return true;
            }
        }
        return false;
    }

    private String fieldErrorMessage(org.springframework.validation.FieldError error) {
        if ("typeMismatch".equals(error.getCode()) || error.isBindingFailure()) {
            if ("openTime".equals(error.getField()) || "closeTime".equals(error.getField())) {
                return message("typeMismatch.java.time.LocalTime");
            }
            if ("latitude".equals(error.getField()) || "longitude".equals(error.getField())
                    || "lat".equals(error.getField()) || "lng".equals(error.getField())) {
                return message("typeMismatch.java.lang.Double");
            }
            return message("typeMismatch");
        }
        String value = error.getDefaultMessage();
        return value == null || value.startsWith("must ") || value.startsWith("Failed to ")
                ? message("error.badRequest") : value;
    }

    private String springErrorMessage(Exception ex) {
        if (ex instanceof org.springframework.web.servlet.resource.NoResourceFoundException
                || ex instanceof org.springframework.web.servlet.NoHandlerFoundException) {
            return message("error.notFound");
        }
        if (ex instanceof org.springframework.web.multipart.MaxUploadSizeExceededException) {
            return message("error.fileTooLarge");
        }
        if (ex instanceof org.springframework.web.bind.MissingServletRequestParameterException e) {
            return message("error.missingParameter", e.getParameterName());
        }
        if (ex instanceof org.springframework.web.multipart.support.MissingServletRequestPartException e) {
            return message("error.missingPart", e.getRequestPartName());
        }
        if (ex instanceof org.springframework.http.converter.HttpMessageNotReadableException) {
            return message("error.invalidJson");
        }
        if (ex instanceof org.springframework.web.HttpMediaTypeNotSupportedException) {
            return message("error.unsupportedContentType");
        }
        if (ex instanceof org.springframework.web.HttpRequestMethodNotSupportedException) {
            return message("error.methodNotSupported");
        }
        if (ex instanceof org.springframework.beans.TypeMismatchException
                || ex instanceof org.springframework.web.method.annotation.MethodArgumentTypeMismatchException) {
            return message("error.invalidParameter");
        }
        return message("error.badRequest");
    }
}