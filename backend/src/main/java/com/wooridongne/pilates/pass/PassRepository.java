package com.wooridongne.pilates.pass;

import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

// 회원당 10회권 한 장이므로 회원 번호가 이용권의 조회 기준이다.
public interface PassRepository extends Repository<Pass, String> {
    Optional<Pass> findById(String memberId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pass p where p.memberId = :memberId")
    Optional<Pass> findByIdForUpdate(@Param("memberId") String memberId);
}
