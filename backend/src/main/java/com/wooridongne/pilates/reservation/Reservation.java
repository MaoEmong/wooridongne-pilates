package com.wooridongne.pilates.reservation;

import java.time.LocalDateTime;

import com.wooridongne.pilates.schedule.PilatesClass;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

// 어느 회원이 어떤 수업을 예약했는지 기록한다.
@Entity
@Table(name = "reservations")
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "reservation_id")
    private Long reservationId;

    @Column(name = "member_id", nullable = false, length = 5)
    private String memberId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_id")
    private PilatesClass pilatesClass;

    @Column(name = "attended_at")
    private LocalDateTime attendedAt;

    protected Reservation() {}

    Reservation(String memberId, PilatesClass pilatesClass) {
        this.memberId = memberId;
        this.pilatesClass = pilatesClass;
    }

    Long getReservationId() {
        return reservationId;
    }

    String getMemberId() {
        return memberId;
    }

    PilatesClass getPilatesClass() {
        return pilatesClass;
    }

    // 19시 수업이라면 16시 정각까지 취소할 수 있다.
    LocalDateTime getCancelUntil() {
        return pilatesClass.getStartsAt().minusHours(3);
    }

    boolean hasAttended() {
        return attendedAt != null;
    }

    LocalDateTime getAttendedAt() {
        return attendedAt;
    }

    void recordAttendance(LocalDateTime time) {
        attendedAt = time;
    }

    boolean canCancelAt(LocalDateTime now) {
        return !hasAttended() && !now.isAfter(getCancelUntil());
    }

    public boolean belongsTo(String memberId) {
        return this.memberId.equals(memberId);
    }
}
