package com.wooridongne.pilates.schedule;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface ClassRepository extends Repository<PilatesClass, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from PilatesClass c where c.classId = :classId")
    Optional<PilatesClass> findByIdForUpdate(@Param("classId") Long classId);

    // 예약이 없는 수업도 포함해 하루치 수업과 예약을 한 번에 읽는다.
    @Query("""
            select c from PilatesClass c
            left join fetch c.reservations
            where c.startsAt >= :start and c.startsAt < :end
            order by c.startsAt, c.classId
            """)
    List<PilatesClass> findSchedule(@Param("start") LocalDateTime start,
                                    @Param("end") LocalDateTime end);
}
