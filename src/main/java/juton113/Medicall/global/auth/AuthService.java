package juton113.Medicall.global.auth;

import io.jsonwebtoken.Claims;
import juton113.Medicall.domain.member.Member;
import juton113.Medicall.domain.member.MemberService;
import juton113.Medicall.global.auth.dto.AccessTokenDto;
import juton113.Medicall.global.auth.dto.RefreshTokenDto;
import juton113.Medicall.global.auth.enums.TokenType;
import juton113.Medicall.global.auth.jwt.TokenService;
import juton113.Medicall.global.exception.CustomException;
import juton113.Medicall.global.util.RedisService;
import juton113.Medicall.global.util.enums.ErrorCode;
import lombok.AllArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class AuthService {
    private final TokenService tokenService;
    private final RedisService redisService;
    private final MemberService memberService;
    private final PasswordEncoder passwordEncoder;

    public Member authenticate(String email, String rawPassword) {
        Member member = memberService.findMemberByEmailOptional(email)
                .filter(m -> m.getPasswordHash() != null && passwordEncoder.matches(rawPassword, m.getPasswordHash()))
                .orElseThrow(() -> new CustomException(ErrorCode.INVALID_CREDENTIALS));

        return member;
    }

    public void logout(String accessToken) {
        Claims claims = tokenService.parseToken(accessToken);

        String memberId = claims.getSubject();
        invalidateRefreshToken(memberId);
        redisService.saveBlacklistedAccessToken(accessToken, "logout");
    }

    public AccessTokenDto reissueAccessToken(String refreshToken) {
        Claims claims = tokenService.parseToken(refreshToken);
        tokenService.validateTokenType(claims, TokenType.REFRESH);

        String memberId = claims.getSubject();
        redisService.validateStoredToken(memberId, refreshToken);

        return issueAccessToken(memberId);
    }

    public RefreshTokenDto reissueRefreshToken(String refreshToken) {
        Claims claims = tokenService.parseToken(refreshToken);
        tokenService.validateTokenType(claims, TokenType.REFRESH);

        String memberId = claims.getSubject();
        redisService.validateStoredToken(memberId, refreshToken);

        return issueRefreshToken(memberId);
    }

    public AccessTokenDto issueAccessToken(String memberId) {
        String newAccessToken = tokenService.createAccessToken(memberId);

        return new AccessTokenDto(newAccessToken);
    }

    public RefreshTokenDto issueRefreshToken(String memberId) {
        String newRefreshToken = tokenService.createRefreshToken(memberId);
        redisService.saveRefreshToken(memberId, newRefreshToken);

        return new RefreshTokenDto(newRefreshToken);
    }

    public void invalidateRefreshToken(String memberId) {
        redisService.deleteToken(memberId);
    }
}
