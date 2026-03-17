package comics.lezin.comics.global.exception;

import comics.lezin.comics.global.common.response.ErrorResponse;
import comics.lezin.comics.global.common.response.GlobalResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

	@ExceptionHandler(CustomException.class)
	public ResponseEntity<GlobalResponse> handleCustomException(CustomException ex) {
		log.error("CustomException : {}", ex.getMessage());

		ErrorCode errorCode = ex.getErrorCode();
		ErrorResponse errorResponse = ErrorResponse.of(errorCode.name(), errorCode.getMessage());
		GlobalResponse response = GlobalResponse.fail(errorCode.getHttpStatus().value(), errorResponse);

		return ResponseEntity.status(errorCode.getHttpStatus()).body(response);
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<GlobalResponse> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
		log.error("DataIntegrityViolationException : {}", ex.getMessage());

		ErrorCode errorCode = ErrorCode.BAD_REQUEST;
		String message = ex.getMessage();

		if (message != null && message.toUpperCase().contains("UK_PURCHASE_USER_EPISODE")) {
			errorCode = ErrorCode.ALREADY_PURCHASED;
		}

		ErrorResponse errorResponse = ErrorResponse.of(ex.getClass().getSimpleName(), errorCode.getMessage());
		GlobalResponse response = GlobalResponse.fail(errorCode.getHttpStatus().value(), errorResponse);

		return ResponseEntity.status(errorCode.getHttpStatus()).body(response);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<GlobalResponse> handleException(Exception ex) {
		log.error("Exception : {}", ex.getMessage(), ex);

		ErrorCode errorCode = ErrorCode.INTERNAL_SERVER_ERROR;
		ErrorResponse errorResponse = ErrorResponse.of(ex.getClass().getSimpleName(), ex.getMessage());
		GlobalResponse response = GlobalResponse.fail(errorCode.getHttpStatus().value(), errorResponse);

		return ResponseEntity.status(errorCode.getHttpStatus()).body(response);
	}
}
