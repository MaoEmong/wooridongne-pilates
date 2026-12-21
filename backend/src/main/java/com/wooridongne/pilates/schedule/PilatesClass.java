package com.wooridongne.pilates.schedule;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.wooridongne.pilates.reservation.Reservation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

// 수업 한 건과 그 수업에 연결된 예약을 나타낸다.
@Entity
@Table(name = "classes")
public class PilatesClass {
    @Id
    @Column(name = "class_id")
    private Long classId;

    @Column(name = "starts_at", nullable = false)
    private LocalDateTime startsAt;

    @Column(nullable = false, length = 50)
    private String instructor;

    @Column(nullable = false)
    private int capacity;

    @OneToMany(mappedBy = "pilatesClass")
    private List<Reservation> reservations = new ArrayList<>();

    protected PilatesClass() {}

    // 취소된 예약은 삭제되지만 출석한 회원의 자리는 계속 사용 중이다.
    public int remainingSeats() {
        return capacity - reservations.size();
    }

    public boolean isReservedBy(String memberId) {
        return reservations.stream().anyMatch(reservation -> reservation.belongsTo(memberId));
    }

    public Long getClassId() {
        return classId;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public String getInstructor() {
        return instructor;
    }

    public int getCapacity() {
        return capacity;
    }
}
