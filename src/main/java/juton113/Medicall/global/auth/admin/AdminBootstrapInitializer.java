package juton113.Medicall.global.auth.admin;

import juton113.Medicall.domain.member.Member;
import juton113.Medicall.domain.member.MemberRepository;
import juton113.Medicall.global.auth.enums.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// 모든 프로필에서 동작: ADMIN이 한 명도 없을 때 ADMIN_BOOTSTRAP_EMAIL/PASSWORD 환경변수로 최초 관리자 계정을 1회성으로 등록한다.
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrapInitializer implements CommandLineRunner {
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    @Override
    public void run(String... args) {
        String email = environment.getProperty("admin.bootstrap.email", "");
        String password = environment.getProperty("admin.bootstrap.password", "");

        if (email.isBlank() || password.isBlank()) {
            return;
        }

        if (memberRepository.existsByRole(Role.ADMIN)) {
            return;
        }

        if (memberRepository.existsByEmail(email)) {
            log.warn("ADMIN_BOOTSTRAP_EMAIL({})이 이미 다른 계정으로 존재해 관리자 부트스트랩을 건너뜁니다.", email);
            return;
        }

        Member admin = Member.builder()
                .provider("credential")
                .email(email)
                .name("Administrator")
                .passwordHash(passwordEncoder.encode(password))
                .role(Role.ADMIN)
                .build();

        memberRepository.save(admin);
        log.info("ADMIN_BOOTSTRAP_EMAIL({})로 최초 관리자 계정을 생성했습니다.", email);
    }
}
