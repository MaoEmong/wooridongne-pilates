CREATE TABLE members (
    member_id VARCHAR(5) PRIMARY KEY
);

-- 회원 한 명당 10회권 한 장을 사용한다.
CREATE TABLE passes (
    member_id VARCHAR(5) PRIMARY KEY REFERENCES members(member_id),
    remaining_count INTEGER NOT NULL CHECK (remaining_count BETWEEN 0 AND 10),
    expires_on DATE NOT NULL
);

CREATE TABLE classes (
    class_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    starts_at TIMESTAMP NOT NULL,
    instructor VARCHAR(50) NOT NULL,
    capacity INTEGER NOT NULL CHECK (capacity > 0)
);

-- 취소하면 예약을 삭제한다. 출석한 예약은 중복 차감을 막기 위해 보관한다.
CREATE TABLE reservations (
    reservation_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id VARCHAR(5) NOT NULL REFERENCES passes(member_id),
    class_id BIGINT NOT NULL REFERENCES classes(class_id),
    attended_at TIMESTAMP,
    UNIQUE (member_id, class_id)
);
