package comics.lezin.comics.global.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum ErrorCode {

	// Common
	INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류, 관리자에게 문의하세요"),
	BAD_REQUEST(HttpStatus.BAD_REQUEST, "잘못된 요청입니다."),

	// User
	USER_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 유저입니다."),

	// Episode
	EPISODE_NOT_FOUND(HttpStatus.NOT_FOUND, "회차를 찾을 수 없습니다."),
	EPISODE_IS_FREE(HttpStatus.BAD_REQUEST, "무료 회차는 구매할 필요 없습니다."),

	// Purchase
	ALREADY_PURCHASED(HttpStatus.CONFLICT, "이미 구매한 회차입니다."),
	INSUFFICIENT_COIN(HttpStatus.BAD_REQUEST, "코인이 부족합니다."),
	ACCESS_DENIED(HttpStatus.FORBIDDEN, "구매하지 않은 회차입니다."),

	;

	private HttpStatus httpStatus;
	private String message;
}
