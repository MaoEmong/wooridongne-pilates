package com.wooridongne.pilates.reservation;

import java.time.OffsetDateTime;

// 처음 출석할 때와 같은 요청을 다시 보낼 때 모두 최초 출석 시각을 반환한다.
record AttendanceResponse(long reservationId, OffsetDateTime attendedAt) {}
