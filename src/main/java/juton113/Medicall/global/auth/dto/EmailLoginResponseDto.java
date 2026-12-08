package juton113.Medicall.global.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Getter;

// 웹 클라이언트는 refreshToken을 HttpOnly 쿠키로 받으므로 바디에는 null로 내려가고, NON_NULL로 생략된다.
@Getter
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class EmailLoginResponseDto {
    private Long memberId;
    private String accessToken;
    private String refreshToken;
}
