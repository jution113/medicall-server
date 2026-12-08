package juton113.Medicall.global.auth.admin;

import juton113.Medicall.domain.member.Member;
import juton113.Medicall.domain.member.MemberRepository;
import juton113.Medicall.global.auth.enums.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapInitializerTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private Environment environment;

    @Test
    @DisplayName("ADMIN이 없고 부트스트랩 환경변수가 있으면 관리자를 생성한다")
    void run_CreatesAdmin_WhenNoneExistsAndEnvVarsPresent() {
        given(environment.getProperty("admin.bootstrap.email", "")).willReturn("admin@medicall.local");
        given(environment.getProperty("admin.bootstrap.password", "")).willReturn("admin-password");
        given(memberRepository.existsByRole(Role.ADMIN)).willReturn(false);
        given(memberRepository.existsByEmail("admin@medicall.local")).willReturn(false);
        given(passwordEncoder.encode("admin-password")).willReturn("hashed");

        new AdminBootstrapInitializer(memberRepository, passwordEncoder, environment).run();

        verify(memberRepository).save(any(Member.class));
    }

    @Test
    @DisplayName("ADMIN이 이미 존재하면 아무것도 하지 않는다")
    void run_Skips_WhenAdminAlreadyExists() {
        given(environment.getProperty("admin.bootstrap.email", "")).willReturn("admin@medicall.local");
        given(environment.getProperty("admin.bootstrap.password", "")).willReturn("admin-password");
        given(memberRepository.existsByRole(Role.ADMIN)).willReturn(true);

        new AdminBootstrapInitializer(memberRepository, passwordEncoder, environment).run();

        verify(memberRepository, never()).save(any());
    }

    @Test
    @DisplayName("부트스트랩 환경변수가 비어있으면 아무것도 하지 않는다")
    void run_Skips_WhenEnvVarsBlank() {
        given(environment.getProperty("admin.bootstrap.email", "")).willReturn("");
        given(environment.getProperty("admin.bootstrap.password", "")).willReturn("");

        new AdminBootstrapInitializer(memberRepository, passwordEncoder, environment).run();

        verify(memberRepository, never()).save(any());
    }

    @Test
    @DisplayName("부트스트랩 이메일이 이미 다른 계정으로 존재하면 아무것도 하지 않는다")
    void run_Skips_WhenEmailAlreadyTaken() {
        given(environment.getProperty("admin.bootstrap.email", "")).willReturn("admin@medicall.local");
        given(environment.getProperty("admin.bootstrap.password", "")).willReturn("admin-password");
        given(memberRepository.existsByRole(Role.ADMIN)).willReturn(false);
        given(memberRepository.existsByEmail("admin@medicall.local")).willReturn(true);

        new AdminBootstrapInitializer(memberRepository, passwordEncoder, environment).run();

        verify(memberRepository, never()).save(any());
    }
}
