package juton113.Medicall.global.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// 웹 클라이언트의 RTK(Refresh Token) 쿠키 속성. 로컬(HTTP)과 운영(HTTPS)에서 Secure/SameSite 값이 달라 프로필별로 분리한다.
@Component
@Getter
public class RefreshCookieProperties {
    @Value("${security.refresh-cookie.secure}")
    private boolean secure;

    @Value("${security.refresh-cookie.same-site}")
    private String sameSite;
}
