package com.wooridongne.pilates.reservation;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ReservationController {
    private final ReservationService reservationService;

    ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    record ReservationRequest(@NotNull @Positive Long classId) {}

    // 내 예약 화면에 보여줄 출석 전 수업을 조회한다.
    @GetMapping("/api/reservations")
    List<ReservationListItem> getReservations(@RequestHeader(name = "X-Member-Id", required = false) String memberId) {
        return reservationService.getReservations(memberId);
    }

    // 회원이 선택한 수업을 예약하고 새 예약 번호를 돌려준다.
    @PostMapping("/api/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    ReservationResponse reserve(@RequestHeader(name = "X-Member-Id", required = false) String memberId,
                                @Valid @RequestBody ReservationRequest request) {
        return reservationService.reserve(memberId, request.classId());
    }

    // 수업 번호가 아니라 회원이 예약할 때 받은 예약 번호를 사용한다.
    @DeleteMapping("/api/reservations/{reservationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancel(@RequestHeader(name = "X-Member-Id", required = false) String memberId,
                @PathVariable @Positive Long reservationId) {
        reservationService.cancel(memberId, reservationId);
    }

    // 출석할 회원은 예약 번호로 확인하고 출석 시각은 서버가 기록한다.
    @PutMapping("/api/reservations/{reservationId}/attendance")
    AttendanceResponse attend(@PathVariable @Positive Long reservationId) {
        return reservationService.attend(reservationId);
    }
}
