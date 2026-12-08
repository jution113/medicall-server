package juton113.Medicall.domain.member;

import juton113.Medicall.domain.member.dto.*;
import juton113.Medicall.global.util.enums.ErrorCode;
import juton113.Medicall.global.auth.enums.Role;
import juton113.Medicall.global.exception.CustomException;
import lombok.AllArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@AllArgsConstructor
public class MemberService {
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Member findOrCreateMember(CreateMemberDto createMemberDto) {
        String email = createMemberDto.getEmail();
        Optional<Member> optionalMember = memberRepository.findByEmail(email);

        if(optionalMember.isPresent()) {
            return optionalMember.get();
        }

        Member member = Member.builder()
                .provider(createMemberDto.getProvider())
                .providerId(createMemberDto.getProviderId())
                .name(createMemberDto.getName())
                .email(email)
                .profileUrl(createMemberDto.getProfileUrl())
                .role(Role.BASIC)
                .build();

        return memberRepository.save(member);
    }

    @Transactional(readOnly = true)
    public GetMemberResponseDto getMember(Long memberId) {
        Member member = findByMemberId(memberId);

        return GetMemberResponseDto.builder()
                .name(member.getName())
                .nickName(member.getNickName())
                .email(member.getEmail())
                .profileUrl(member.getProfileUrl())
                .role(member.getRole())
                .certificationType(member.getCertificationType())
                .certificationNumber(member.getCertificationNumber())
                .build();

    }

    @Transactional
    public GetMemberResponseDto updateMemberProfile(UpdateMemberDto updateMemberDto) {
        Member member = findByMemberId(updateMemberDto.getMemberId());
        member.updateProfile(updateMemberDto.getName(),
                updateMemberDto.getNickName(),
                updateMemberDto.getProfileUrl());

        return GetMemberResponseDto.builder()
                .name(member.getName())
                .nickName(member.getNickName())
                .email(member.getEmail())
                .profileUrl(member.getProfileUrl())
                .role(member.getRole())
                .certificationType(member.getCertificationType())
                .certificationNumber(member.getCertificationNumber())
                .build();
    }

    @Transactional
    public GetMemberResponseDto updateMemberRole(UpdateMemberRoleRequestDto updateMemberRequestDto) {
        Member member = findByMemberId(updateMemberRequestDto.getMemberId());
        member.updateRole(updateMemberRequestDto.getRole());

        return GetMemberResponseDto.builder()
                .name(member.getName())
                .nickName(member.getNickName())
                .email(member.getEmail())
                .profileUrl(member.getProfileUrl())
                .role(member.getRole())
                .certificationType(member.getCertificationType())
                .certificationNumber(member.getCertificationNumber())
                .build();
    }

    @Transactional
    public GetMemberResponseDto updateMemberCertification(UpdateMemberCertificationInfoDto updateMemberCertificationInfoDto) {
        Member member = findByMemberId(updateMemberCertificationInfoDto.getMemberId());
        member.updateCertificationInfo(updateMemberCertificationInfoDto.getCertificationType(), updateMemberCertificationInfoDto.getCertificationNumber());

        return GetMemberResponseDto.builder()
                .name(member.getName())
                .nickName(member.getNickName())
                .email(member.getEmail())
                .profileUrl(member.getProfileUrl())
                .role(member.getRole())
                .certificationType(member.getCertificationType())
                .certificationNumber(member.getCertificationNumber())
                .build();
    }

    public Member findMemberByEmail(String email) {
        return memberRepository.findByEmail(email).orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
    }

    public Optional<Member> findMemberByEmailOptional(String email) {
        return memberRepository.findByEmail(email);
    }

    public Member findByMemberId(Long memberId) {
        return memberRepository.findById(memberId).orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
    }

    public boolean existsByEmail(String email) {
        return memberRepository.existsByEmail(email);
    }

    @Transactional
    public Member createCredentialMember(String email, String rawPassword, String name, Role role) {
        Member member = Member.builder()
                .provider("credential")
                .email(email)
                .name(name)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .role(role)
                .build();

        return memberRepository.save(member);
    }
}
