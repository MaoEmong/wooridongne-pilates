package com.wooridongne.pilates.member;

import org.springframework.data.repository.Repository;

// 예시 데이터에 등록된 회원인지 확인한다.
interface MemberRepository extends Repository<Member, String> {
    boolean existsById(String memberId);
}
