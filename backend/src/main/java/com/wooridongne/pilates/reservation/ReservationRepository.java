package com.wooridongne.pilates.reservation;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

interface ReservationRepository extends Repository<Reservation, Long> {
    // 회원 본인의 미출석 예약과 수업 정보를 시작 시각 순으로 함께 읽는다.
    @Query("""
            select r from Reservation r
            join fetch r.pilatesClass c
            where r.memberId = :memberId and r.attendedAt is null
            order by c.startsAt, r.reservationId
            """)
    List<Reservation> findPendingByMemberId(@Param("memberId") String memberId);

    long countByMemberIdAndAttendedAtIsNull(String memberId);

    Reservation save(Reservation reservation);

    // 같은 예약을 동시에 취소해도 먼저 처리한 요청만 삭제할 수 있다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Reservation> findByReservationIdAndMemberId(Long reservationId, String memberId);

    // 출석과 취소가 같은 예약을 동시에 변경하지 않도록 처리 중인 예약을 잠근다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Reservation> findByReservationId(Long reservationId);

    void delete(Reservation reservation);
}
