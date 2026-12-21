package com.wooridongne.pilates.reservation;

import java.time.OffsetDateTime;
import java.time.ZonedDateTime;

import com.wooridongne.pilates.schedule.PilatesClass;

// 앱에서 마감 시각을 다시 계산하지 않도록 수업 정보와 함께 보낸다.
record ReservationListItem(
        long reservationId,
        long classId,
        OffsetDateTime startsAt,
        String instructor,
        OffsetDateTime cancelUntil,
        boolean cancellable
) {
    static ReservationListItem from(Reservation reservation, ZonedDateTime now) {
        PilatesClass lesson = reservation.getPilatesClass();
        return new ReservationListItem(
                reservation.getReservationId(),
                lesson.getClassId(),
                lesson.getStartsAt().atZone(now.getZone()).toOffsetDateTime(),
                lesson.getInstructor(),
                reservation.getCancelUntil().atZone(now.getZone()).toOffsetDateTime(),
                reservation.canCancelAt(now.toLocalDateTime()));
    }
}
