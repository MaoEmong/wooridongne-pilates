package com.wooridongne.pilates.reservation;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.List;

import com.wooridongne.pilates.common.ApiException;
import com.wooridongne.pilates.member.MemberService;
import com.wooridongne.pilates.pass.Pass;
import com.wooridongne.pilates.pass.PassRepository;
import com.wooridongne.pilates.schedule.ClassRepository;
import com.wooridongne.pilates.schedule.PilatesClass;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ReservationService {
    private final MemberService members;
    private final PassRepository passes;
    private final ClassRepository classes;
    private final ReservationRepository reservations;
    private final Clock clock;

    ReservationService(MemberService members, PassRepository passes, ClassRepository classes,
                       ReservationRepository reservations, Clock clock) {
        this.members = members;
        this.passes = passes;
        this.classes = classes;
        this.reservations = reservations;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ReservationListItem> getReservations(String memberId) {
        members.requireMember(memberId);
        List<Reservation> pending = reservations.findPendingByMemberId(memberId);

        // 목록 전체에 같은 조회 시각을 적용해 취소 가능 여부를 판단한다.
        ZonedDateTime now = ZonedDateTime.now(clock);
        return pending.stream()
                .map(reservation -> ReservationListItem.from(reservation, now))
                .toList();
    }

    @Transactional
    public ReservationResponse reserve(String memberId, Long classId) {
        members.requireMember(memberId);

        // 이용권을 먼저 잠가 같은 회원이 남은 1회로 두 수업을 동시에 예약하지 못하게 한다.
        Pass pass = lockPass(memberId);
        // 수업도 잠가 두 회원이 마지막 한 자리를 동시에 차지하지 못하게 한다.
        PilatesClass lesson = classes.findByIdForUpdate(classId).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "CLASS_NOT_FOUND", "수업을 찾을 수 없습니다."));

        if (lesson.isReservedBy(memberId)) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_RESERVED", "이미 예약한 수업입니다.");
        }
        if (lesson.remainingSeats() <= 0) {
            throw new ApiException(HttpStatus.CONFLICT, "CLASS_FULL", "남은 자리가 없습니다.");
        }
        checkPass(memberId, pass, lesson.getStartsAt().toLocalDate());

        Reservation saved = reservations.save(new Reservation(memberId, lesson));
        return new ReservationResponse(saved.getReservationId(), lesson.getClassId());
    }

    @Transactional
    public void cancel(String memberId, Long reservationId) {
        // 목록을 본 뒤 시간이 지날 수 있어 취소 요청이 들어온 시각으로 다시 확인한다.
        LocalDateTime requestedAt = LocalDateTime.now(clock);
        members.requireMember(memberId);
        Reservation reservation = reservations.findByReservationIdAndMemberId(reservationId, memberId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "RESERVATION_NOT_FOUND", "예약을 찾을 수 없습니다."));

        if (reservation.hasAttended()) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_ATTENDED", "이미 출석한 수업은 취소할 수 없습니다.");
        }
        if (!reservation.canCancelAt(requestedAt)) {
            throw new ApiException(HttpStatus.CONFLICT, "CANCELLATION_CLOSED", "수업 시작 3시간 전까지만 취소할 수 있습니다.");
        }

        // 예약할 때 횟수를 차감하지 않았으므로 예약만 삭제하면 한 자리가 돌아온다.
        reservations.delete(reservation);
    }

    // 출석 시각과 이용권 차감은 함께 저장하며, 하나라도 실패하면 둘 다 되돌린다.
    @Transactional
    public AttendanceResponse attend(Long reservationId) {
        Reservation reservation = reservations.findByReservationId(reservationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "RESERVATION_NOT_FOUND", "예약을 찾을 수 없습니다."));

        // 뒤에 도착한 요청은 앞선 요청이 저장한 시각을 그대로 돌려준다.
        if (!reservation.hasAttended()) {
            // 같은 회원의 서로 다른 두 수업이 동시에 처리돼도 각 1회씩 차감한다.
            Pass pass = lockPass(reservation.getMemberId());
            checkClassDate(pass, reservation.getPilatesClass().getStartsAt().toLocalDate());
            if (!pass.useOnce()) {
                throw new ApiException(HttpStatus.CONFLICT, "NO_AVAILABLE_USES", "이용권에 남은 횟수가 없습니다.");
            }
            reservation.recordAttendance(LocalDateTime.now(clock).withNano(0));
        }

        return new AttendanceResponse(reservationId,
                reservation.getAttendedAt().atZone(clock.getZone()).toOffsetDateTime());
    }

    private Pass lockPass(String memberId) {
        return passes.findByIdForUpdate(memberId).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "PASS_NOT_FOUND", "이용권을 찾을 수 없습니다."));
    }

    // 출석 요청이 늦어져도 수업 당일에 유효했던 이용권은 사용할 수 있다.
    private void checkClassDate(Pass pass, LocalDate classDate) {
        if (pass.isExpiredOn(classDate)) {
            throw new ApiException(HttpStatus.CONFLICT, "CLASS_AFTER_EXPIRY", "이용권 만료일 이후의 수업입니다.");
        }
    }

    private void checkPass(String memberId, Pass pass, LocalDate classDate) {
        if (pass.isExpiredOn(LocalDate.now(clock))) {
            throw new ApiException(HttpStatus.CONFLICT, "PASS_EXPIRED", "이용권이 만료되었습니다.");
        }
        checkClassDate(pass, classDate);

        // 실제 차감은 출석할 때 한다. 지금은 출석 전 예약만 남은 횟수와 비교한다.
        long pending = reservations.countByMemberIdAndAttendedAtIsNull(memberId);
        if (pending >= pass.getRemainingCount()) {
            throw new ApiException(HttpStatus.CONFLICT, "NO_AVAILABLE_USES", "추가로 예약할 수 있는 횟수가 없습니다.");
        }
    }
}
