package com.wooridongne.pilates.member;

import com.wooridongne.pilates.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

// 회원 번호가 필요한 요청은 여기서 등록 여부를 확인한다.
@Service
public class MemberService {
    private final MemberRepository members;

    public MemberService(MemberRepository members) {
        this.members = members;
    }

    public void requireMember(String memberId) {
        if (memberId == null || memberId.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MEMBER_ID_REQUIRED", "회원 번호를 입력해 주세요.");
        }
        if (!members.existsById(memberId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND", "등록된 회원을 찾을 수 없습니다.");
        }
    }
}
