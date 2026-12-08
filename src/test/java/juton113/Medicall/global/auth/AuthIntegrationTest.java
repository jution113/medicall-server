package juton113.Medicall.global.auth;

import com.jayway.jsonpath.JsonPath;
import juton113.Medicall.domain.member.MemberService;
import juton113.Medicall.global.auth.enums.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// TC-06: 실제 JwtAuthenticationFilter와 로컬 Redis를 사용한 로그인-보호 API-로그아웃-토큰 폐기 end-to-end 검증.
// 로컬 MySQL/Redis/MongoDB 기동이 전제(MedicallApplicationTests와 동일).
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private MemberService memberService;

    @Test
    @DisplayName("이메일·비밀번호 로그인 -> 보호 API 호출 -> 로그아웃 -> 블랙리스트된 ATK 거절 -> 폐기된 RTK 재발급 거절")
    void fullAuthLifecycle_Success() throws Exception {
        memberService.createCredentialMember("tc06@medicall.local", "password1234", "TC-06 Tester", Role.BASIC);

        String loginBody = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"tc06@medicall.local\",\"password\":\"password1234\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String accessToken = JsonPath.read(loginBody, "$.accessToken");
        String refreshToken = JsonPath.read(loginBody, "$.refreshToken");

        mvc.perform(get("/api/v1/members").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());

        mvc.perform(delete("/api/v1/auth/logout").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/members").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/v1/auth/access-token").header("Authorization", "Bearer " + refreshToken))
                .andExpect(status().isUnauthorized());
    }
}
