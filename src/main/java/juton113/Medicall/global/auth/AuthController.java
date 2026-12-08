package juton113.Medicall.global.auth;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import juton113.Medicall.domain.member.Member;
import juton113.Medicall.domain.member.MemberService;
import juton113.Medicall.global.auth.dto.AccessTokenDto;
import juton113.Medicall.global.auth.dto.AdminCreateAccountRequestDto;
import juton113.Medicall.global.auth.dto.AdminCreateAccountResponseDto;
import juton113.Medicall.global.auth.dto.EmailLoginRequestDto;
import juton113.Medicall.global.auth.dto.EmailLoginResponseDto;
import juton113.Medicall.global.auth.dto.RefreshTokenDto;
import juton113.Medicall.global.auth.jwt.TokenService;
import juton113.Medicall.global.config.RefreshCookieProperties;
import juton113.Medicall.global.util.enums.ErrorCode;
import juton113.Medicall.global.exception.CustomException;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@AllArgsConstructor
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private static final String REFRESH_COOKIE_NAME = "rtk";
    private static final String AUTH_COOKIE_PATH = "/api/v1/auth";

    private final AuthService authService;
    private final TokenService tokenService;
    private final MemberService memberService;
    private final RefreshCookieProperties refreshCookieProperties;

    @PostMapping("/login")
    public ResponseEntity<EmailLoginResponseDto> login(@Valid @RequestBody EmailLoginRequestDto requestDto,
                                                        HttpServletRequest request) {
        Member member = authService.authenticate(requestDto.getEmail(), requestDto.getPassword());
        String memberId = String.valueOf(member.getMemberId());

        AccessTokenDto accessTokenDto = authService.issueAccessToken(memberId);
        RefreshTokenDto refreshTokenDto = authService.issueRefreshToken(memberId);

        if (isWebRequest(request)) {
            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, buildRefreshCookie(refreshTokenDto.getRefreshToken()).toString())
                    .body(new EmailLoginResponseDto(member.getMemberId(), accessTokenDto.getAccessToken(), null));
        }

        return ResponseEntity.ok(new EmailLoginResponseDto(
                member.getMemberId(),
                accessTokenDto.getAccessToken(),
                refreshTokenDto.getRefreshToken()
        ));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/accounts")
    public ResponseEntity<AdminCreateAccountResponseDto> createAccount(@Valid @RequestBody AdminCreateAccountRequestDto requestDto) {
        if (memberService.existsByEmail(requestDto.getEmail())) {
            throw new CustomException(ErrorCode.DUPLICATE_EMAIL);
        }

        Member member = memberService.createCredentialMember(
                requestDto.getEmail(),
                requestDto.getPassword(),
                requestDto.getName(),
                requestDto.getRole()
        );

        return ResponseEntity.ok(new AdminCreateAccountResponseDto(
                member.getMemberId(), member.getEmail(), member.getName(), member.getRole()
        ));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'VERIFIED', 'BASIC')")
    @DeleteMapping("/logout")
    public ResponseEntity<?> logout(@RequestHeader("Authorization") String authorization, HttpServletRequest request) {
        String accessToken = resolveToken(authorization);
        authService.logout(accessToken);

        if (resolveRefreshCookie(request) != null) {
            return ResponseEntity.noContent()
                    .header(HttpHeaders.SET_COOKIE, expireRefreshCookie().toString())
                    .build();
        }

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/access-token")
    public ResponseEntity<?> reissueAccessToken(@RequestHeader(value = "Authorization", required = false) String authorization,
                                                HttpServletRequest request) {
        String refreshToken = resolveRefreshToken(authorization, request);
        AccessTokenDto accessTokenDto = authService.reissueAccessToken(refreshToken);

        return ResponseEntity.ok()
                .header("Authorization", "Bearer " + accessTokenDto.getAccessToken())
                .body("AccessToken Reissued");
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<?> reissueRefreshToken(@RequestHeader(value = "Authorization", required = false) String authorization,
                                                 HttpServletRequest request) {
        String refreshToken = resolveRefreshToken(authorization, request);
        RefreshTokenDto refreshTokenDto = authService.reissueRefreshToken(refreshToken);

        return ResponseEntity.ok()
                .header("Authorization", "Bearer " + refreshTokenDto.getRefreshToken())
                .body("RefreshToken Reissued");
    }

    @PreAuthorize("hasAnyRole('ADMIN')")
    @DeleteMapping("/refresh-token/{memberId}")
    public ResponseEntity<?> invalidateRefreshToken(@PathVariable("memberId") String memberId) {
        authService.invalidateRefreshToken(memberId);

        return ResponseEntity.noContent().build();
    }

    private String resolveToken(String bearerToken) {
        if (bearerToken == null) {
            throw new CustomException(ErrorCode.REFRESH_TOKEN_NOT_FOUND);
        } else if (!bearerToken.startsWith("Bearer ")) {
            throw new CustomException(ErrorCode.INVALID_AUTH_HEADER_FORMAT);
        }

        return bearerToken.substring(7);
    }

    // Authorization 헤더가 있으면 기존 계약(헤더 기반)을 그대로 쓰고, 없을 때만 웹 로그인이 심어둔 rtk 쿠키를 대체 소스로 쓴다.
    private String resolveRefreshToken(String authorization, HttpServletRequest request) {
        if (authorization != null) {
            return resolveToken(authorization);
        }

        String cookieValue = resolveRefreshCookie(request);
        if (cookieValue == null) {
            throw new CustomException(ErrorCode.REFRESH_TOKEN_NOT_FOUND);
        }

        return cookieValue;
    }

    private String resolveRefreshCookie(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }

        for (Cookie cookie : request.getCookies()) {
            if (REFRESH_COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }

        return null;
    }

    private ResponseCookie buildRefreshCookie(String refreshToken) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, refreshToken)
                .httpOnly(true)
                .secure(refreshCookieProperties.isSecure())
                .sameSite(refreshCookieProperties.getSameSite())
                .path(AUTH_COOKIE_PATH)
                .maxAge(Duration.ofMillis(tokenService.getRefreshTokenTime()))
                .build();
    }

    private ResponseCookie expireRefreshCookie() {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(refreshCookieProperties.isSecure())
                .sameSite(refreshCookieProperties.getSameSite())
                .path(AUTH_COOKIE_PATH)
                .maxAge(0)
                .build();
    }

    // 기존 CustomOauth2SuccessHandler의 User-Agent 기반 웹/앱 판별 로직을 그대로 이전
    private boolean isWebRequest(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        return userAgent != null && !userAgent.contains("wv");
    }
}
