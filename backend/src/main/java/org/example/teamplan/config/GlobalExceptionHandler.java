package org.example.teamplan.config;

import java.util.ArrayList;
import java.util.List;
import org.example.teamplan.dto.ErrorResponse;
import org.example.teamplan.dto.FieldErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;

// 모든 오류를 api-spec.md 1.5의 형식으로 바꾼다
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // Service는 new ResponseStatusException(상태, "오류 코드")로 오류를 알린다
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleResponseStatus(ResponseStatusException exception) {
        String code = exception.getReason();
        List<FieldErrorResponse> fieldErrors = new ArrayList<>();

        if ("TEAM_NOT_FOUND".equals(code)) {
            return createResponse(HttpStatus.NOT_FOUND, code, "볼 수 없는 팀입니다.", fieldErrors);
        }
        if ("INVALID_ASSIGNEE".equals(code)) {
            fieldErrors.add(new FieldErrorResponse("assigneeId", "담당자로 정할 수 없는 사람입니다"));
            return createResponse(HttpStatus.BAD_REQUEST, code, "담당자로 정할 수 없는 사람입니다.", fieldErrors);
        }
        // 명세에 없는 코드는 서버 코드의 실수다
        return handleUnexpected(exception);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleNotValid(MethodArgumentNotValidException exception) {
        List<FieldErrorResponse> fieldErrors = new ArrayList<>();
        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            fieldErrors.add(new FieldErrorResponse(fieldError.getField(), fieldError.getDefaultMessage()));
        }
        return createValidationResponse(fieldErrors);
    }

    // 없는 날짜나 크기처럼 JSON을 읽지 못한 경우
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException exception) {
        List<FieldErrorResponse> fieldErrors = new ArrayList<>();
        if (exception.getCause() instanceof JacksonException jsonException && !jsonException.getPath().isEmpty()) {
            String field = jsonException.getPath().get(0).getPropertyName();
            if (field != null) {
                fieldErrors.add(new FieldErrorResponse(field, "올바른 값을 입력해 주세요"));
            }
        }
        return createValidationResponse(fieldErrors);
    }

    // 팀 번호가 숫자가 아니면 없는 팀과 똑같이 답한다
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return createResponse(HttpStatus.NOT_FOUND, "TEAM_NOT_FOUND", "볼 수 없는 팀입니다.", new ArrayList<>());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception exception) throws Exception {
        // 없는 주소나 지원하지 않는 메서드는 명세에 코드가 없으므로 Spring의 기본 응답을 쓴다
        if (exception instanceof org.springframework.web.ErrorResponse) {
            throw exception;
        }
        return handleUnexpected(exception);
    }

    private ResponseEntity<ErrorResponse> handleUnexpected(Exception exception) {
        log.error("처리하지 못한 오류", exception);
        return createResponse(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "서버에서 오류가 발생했습니다.", new ArrayList<>());
    }

    private ResponseEntity<ErrorResponse> createValidationResponse(List<FieldErrorResponse> fieldErrors) {
        return createResponse(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "입력한 내용을 확인해 주세요.", fieldErrors);
    }

    private ResponseEntity<ErrorResponse> createResponse(
            HttpStatus status, String code, String message, List<FieldErrorResponse> fieldErrors) {
        return ResponseEntity.status(status).body(new ErrorResponse(code, message, fieldErrors));
    }
}
