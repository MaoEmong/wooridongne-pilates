package com.wooridongne.pilates.pass;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "passes")
public class Pass {
    @Id
    @Column(name = "member_id", length = 5)
    private String memberId;

    @Column(name = "remaining_count", nullable = false)
    private int remainingCount;

    @Column(name = "expires_on", nullable = false)
    private LocalDate expiresOn;

    protected Pass() {}

    public int getRemainingCount() {
        return remainingCount;
    }

    // 출석할 때만 호출한다. 남은 횟수가 없으면 차감하지 않는다.
    public boolean useOnce() {
        if (remainingCount <= 0) {
            return false;
        }
        remainingCount--;
        return true;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    // 만료일 당일까지 이용할 수 있다. 잔여 횟수와 만료 여부는 따로 판단한다.
    public boolean isExpiredOn(LocalDate date) {
        return date.isAfter(expiresOn);
    }
}
