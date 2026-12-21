package com.wooridongne.pilates.member;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// 과제에서는 회원 번호만으로 회원을 구분한다.
@Entity
@Table(name = "members")
public class Member {
    @Id
    @Column(name = "member_id", length = 5)
    private String memberId;

    protected Member() {}
}
