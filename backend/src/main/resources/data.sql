SET TIME ZONE 'Asia/Seoul';

INSERT INTO members (member_id) VALUES
    ('HJ001'), ('HJ002'), ('HJ003'), ('HJ004'), ('HJ005'), ('HJ006'), ('HJ007');

INSERT INTO passes (member_id, remaining_count, expires_on) VALUES
    ('HJ001',  7, CURRENT_DATE + 30),
    ('HJ002',  1, CURRENT_DATE + 30),
    ('HJ003',  0, CURRENT_DATE + 30),
    ('HJ004',  3, CURRENT_DATE - 1),
    ('HJ005', 10, CURRENT_DATE + 30),
    ('HJ006', 10, CURRENT_DATE + 30),
    ('HJ007', 10, CURRENT_DATE + 30);

-- 실행 날짜가 달라져도 취소 기한 안팎의 예약을 모두 확인할 수 있다.
INSERT INTO classes (starts_at, instructor, capacity) VALUES
    (DATEADD('HOUR', 2, LOCALTIMESTAMP(0)), '한서윤', 6),
    (CURRENT_DATE + 1 + TIME '09:00:00', '한서윤', 6),
    (CURRENT_DATE + 1 + TIME '11:00:00', '이유진', 2),
    (CURRENT_DATE + 1 + TIME '15:00:00', '김하늘', 2),
    (CURRENT_DATE + 1 + TIME '19:00:00', '박지민', 6);

INSERT INTO reservations (member_id, class_id) VALUES
    ('HJ001', 1),
    ('HJ005', 3),
    ('HJ006', 3),
    ('HJ007', 4),
    ('HJ001', 5);
