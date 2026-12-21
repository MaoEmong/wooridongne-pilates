package com.wooridongne.pilates.pass;

import java.time.Clock;
import java.time.LocalDate;

import com.wooridongne.pilates.common.ApiException;
import com.wooridongne.pilates.member.MemberService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PassService {
    private final PassRepository passes;
    private final MemberService members;
    private final Clock clock;

    PassService(PassRepository passes, MemberService members, Clock clock) {
        this.passes = passes;
        this.members = members;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PassResponse getPass(String memberId) {
        members.requireMember(memberId);
        Pass pass = passes.findById(memberId).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "PASS_NOT_FOUND", "이용권을 찾을 수 없습니다."));

        // 예약만 한 수업은 차감하지 않으므로 저장된 잔여 횟수를 그대로 보여준다.
        return new PassResponse(pass.getRemainingCount(), pass.getExpiresOn(),
                pass.isExpiredOn(LocalDate.now(clock)));
    }
}
