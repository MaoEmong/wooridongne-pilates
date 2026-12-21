package com.wooridongne.pilates.schedule;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import com.wooridongne.pilates.member.MemberService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ClassService {
    private final ClassRepository classes;
    private final MemberService members;
    private final Clock clock;

    ClassService(ClassRepository classes, MemberService members, Clock clock) {
        this.classes = classes;
        this.members = members;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ClassResponse> getClasses(String memberId, LocalDate date) {
        members.requireMember(memberId);

        // 선택한 날의 자정은 포함하고 다음 날 자정은 제외한다.
        return classes.findSchedule(date.atStartOfDay(), date.plusDays(1).atStartOfDay())
                .stream()
                .map(lesson -> new ClassResponse(
                        lesson.getClassId(),
                        lesson.getStartsAt().atZone(clock.getZone()).toOffsetDateTime(),
                        lesson.getInstructor(),
                        lesson.getCapacity(),
                        lesson.remainingSeats(),
                        lesson.isReservedBy(memberId)))
                .toList();
    }
}
