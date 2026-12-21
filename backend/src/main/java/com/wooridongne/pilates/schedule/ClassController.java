package com.wooridongne.pilates.schedule;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ClassController {
    private final ClassService classService;

    ClassController(ClassService classService) {
        this.classService = classService;
    }

    // 달력에서 선택한 날짜와 회원 번호로 수업 목록을 조회한다.
    @GetMapping("/api/classes")
    List<ClassResponse> getClasses(
            @RequestHeader(name = "X-Member-Id", required = false) String memberId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return classService.getClasses(memberId, date);
    }
}
