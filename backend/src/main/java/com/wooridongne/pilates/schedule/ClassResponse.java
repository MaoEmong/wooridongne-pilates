package com.wooridongne.pilates.schedule;

import java.time.OffsetDateTime;

// 수업 목록 한 줄에 필요한 정보만 반환한다.
public record ClassResponse(
        long classId,
        OffsetDateTime startsAt,
        String instructor,
        int capacity,
        int remainingSeats,
        boolean reserved
) {}
