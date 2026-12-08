package juton113.Medicall.global.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import juton113.Medicall.domain.member.Member;
import juton113.Medicall.domain.member.MemberService;
import juton113.Medicall.global.auth.dto.AccessTokenDto;
import juton113.Medicall.global.auth.dto.RefreshTokenDto;
import juton113.Medicall.global.auth.enums.Role;
import juton113.Medicall.global.auth.jwt.TokenService;
import juton113.Medicall.global.config.MethodSecurityConfig;
import juton113.Medicall.global.config.RefreshCookieProperties;
import juton113.Medicall.global.config.SecurityConfig;
import juton113.Medicall.global.auth.jwt.JwtAuthenticationFilter;
import juton113.Medicall.global.exception.CustomException;
import juton113.Medicall.global.util.enums.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = {SecurityConfig.class, JwtAuthenticationFilter.class}))
@Import(MethodSecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private TokenService tokenService;

    @MockitoBean
    private MemberService memberService;

    @MockitoBean
    private RefreshCookieProperties refreshCookieProperties;

    @Test
    @DisplayName("POST /api/v1/auth/login - 웹 클라이언트는 ATK는 바디, RTK는 HttpOnly 쿠키로 받는다")
    @WithMockUser
    void login_Web_Success() throws Exception {
        given(refreshCookieProperties.isSecure()).willReturn(false);
        given(refreshCookieProperties.getSameSite()).willReturn("Lax");
        given(tokenService.getRefreshTokenTime()).willReturn(1_209_600_000L);
        given(authService.authenticate("user@medicall.local", "password"))
                .willReturn(Member.builder().memberId(1L).email("user@medicall.local").role(Role.BASIC).build());
        given(authService.issueAccessToken("1")).willReturn(new AccessTokenDto("access-token"));
        given(authService.issueRefreshToken("1")).willReturn(new RefreshTokenDto("refresh-token"));

        mvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .header("User-Agent", "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15)")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@medicall.local\",\"password\":\"password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value(1))
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andExpect(cookie().exists("rtk"))
                .andExpect(cookie().httpOnly("rtk", true))
                .andExpect(cookie().value("rtk", "refresh-token"));
    }

    @Test
    @DisplayName("POST /api/v1/auth/login - 앱 클라이언트(WebView)는 ATK/RTK 모두 바디로 받는다")
    @WithMockUser
    void login_App_Success() throws Exception {
        given(authService.authenticate("user@medicall.local", "password"))
                .willReturn(Member.builder().memberId(1L).email("user@medicall.local").role(Role.BASIC).build());
        given(authService.issueAccessToken("1")).willReturn(new AccessTokenDto("access-token"));
        given(authService.issueRefreshToken("1")).willReturn(new RefreshTokenDto("refresh-token"));

        mvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .header("User-Agent", "Mozilla/5.0 (Linux; Android 10; wv) AppleWebKit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@medicall.local\",\"password\":\"password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-token"))
                .andExpect(cookie().doesNotExist("rtk"));
    }

    @Test
    @DisplayName("POST /api/v1/auth/login - 잘못된 자격증명은 401")
    @WithMockUser
    void login_Fail_InvalidCredentials() throws Exception {
        willThrow(new CustomException(ErrorCode.INVALID_CREDENTIALS))
                .given(authService).authenticate("user@medicall.local", "wrong-password");

        mvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@medicall.local\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /api/v1/auth/accounts - 성공 (ADMIN)")
    @WithMockUser(roles = "ADMIN")
    void createAccount_Success() throws Exception {
        given(memberService.existsByEmail("new-user@medicall.local")).willReturn(false);
        given(memberService.createCredentialMember(eq("new-user@medicall.local"), eq("password"), eq("김구급대원"), eq(Role.BASIC)))
                .willReturn(Member.builder().memberId(3L).email("new-user@medicall.local").name("김구급대원").role(Role.BASIC).build());

        mvc.perform(post("/api/v1/auth/accounts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"new-user@medicall.local\",\"password\":\"password\",\"name\":\"김구급대원\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value(3))
                .andExpect(jsonPath("$.role").value("BASIC"));
    }

    @Test
    @DisplayName("POST /api/v1/auth/accounts - 실패 (비-ADMIN은 권한 없음)")
    @WithMockUser(roles = "VERIFIED")
    void createAccount_Fail_InsufficientRole() throws Exception {
        mvc.perform(post("/api/v1/auth/accounts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"new-user@medicall.local\",\"password\":\"password\",\"name\":\"김구급대원\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /api/v1/auth/accounts - 실패 (중복 이메일 409)")
    @WithMockUser(roles = "ADMIN")
    void createAccount_Fail_DuplicateEmail() throws Exception {
        given(memberService.existsByEmail("dup@medicall.local")).willReturn(true);

        mvc.perform(post("/api/v1/auth/accounts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"dup@medicall.local\",\"password\":\"password\",\"name\":\"김구급대원\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("DELETE /api/v1/auth/logout - 성공 (BASIC)")
    @WithMockUser(roles = "BASIC")
    void logout_Success() throws Exception {
        willDoNothing().given(authService).logout("test-token");

        mvc.perform(delete("/api/v1/auth/logout")
                        .with(csrf())
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("POST /api/v1/auth/access-token - Authorization 헤더 없이 rtk 쿠키만으로 재발급 성공")
    @WithMockUser
    void reissueAccessToken_FromCookie_Success() throws Exception {
        given(authService.reissueAccessToken("cookie-refresh-token")).willReturn(new AccessTokenDto("new-access-token"));

        mvc.perform(post("/api/v1/auth/access-token")
                        .with(csrf())
                        .cookie(new jakarta.servlet.http.Cookie("rtk", "cookie-refresh-token")))
                .andExpect(status().isOk())
                .andExpect(header().string("Authorization", "Bearer new-access-token"));
    }

    @Test
    @DisplayName("POST /api/v1/auth/access-token - 헤더와 쿠키 모두 없으면 401")
    @WithMockUser
    void reissueAccessToken_Fail_NoToken() throws Exception {
        mvc.perform(post("/api/v1/auth/access-token").with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("DELETE /api/v1/auth/refresh-token/{memberId} - 성공 (ADMIN)")
    @WithMockUser(roles = "ADMIN")
    void invalidateRefreshToken_Success() throws Exception {
        willDoNothing().given(authService).invalidateRefreshToken("1");

        mvc.perform(delete("/api/v1/auth/refresh-token/1").with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("DELETE /api/v1/auth/refresh-token/{memberId} - 실패 (VERIFIED는 권한 없음)")
    @WithMockUser(roles = "VERIFIED")
    void invalidateRefreshToken_Fail_InsufficientRole() throws Exception {
        mvc.perform(delete("/api/v1/auth/refresh-token/1").with(csrf()))
                .andExpect(status().isForbidden());
    }
}
