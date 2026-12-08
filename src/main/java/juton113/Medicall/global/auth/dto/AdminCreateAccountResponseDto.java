package juton113.Medicall.global.auth.dto;

import juton113.Medicall.global.auth.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AdminCreateAccountResponseDto {
    private Long memberId;
    private String email;
    private String name;
    private Role role;
}
