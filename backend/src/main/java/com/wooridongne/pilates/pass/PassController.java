package com.wooridongne.pilates.pass;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PassController {
    private final PassService passService;

    PassController(PassService passService) {
        this.passService = passService;
    }

    // 앱에서 전달한 회원 번호로 내 이용권을 조회한다.
    @GetMapping("/api/pass")
    PassResponse getPass(@RequestHeader(name = "X-Member-Id", required = false) String memberId) {
        return passService.getPass(memberId);
    }
}
