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

-- 내일의 네 수업을 오늘부터 다음 주 일요일까지 반복한다. 월요일은 1, 일요일은 7이다.
-- 이미 넣은 내일 일정과 취소 마감 예시 수업(1번)에 겹치는 시각은 건너뛴다.
INSERT INTO classes (starts_at, instructor, capacity)
SELECT DATEADD('DAY', d.x - 1, c.starts_at), c.instructor, c.capacity
FROM SYSTEM_RANGE(0, 14 - ISO_DAY_OF_WEEK(CURRENT_DATE)) d
CROSS JOIN classes c
WHERE c.class_id BETWEEN 2 AND 5
  AND d.x <> 1
  AND DATEADD('DAY', d.x - 1, c.starts_at) <>
      (SELECT DATE_TRUNC('MINUTE', starts_at) FROM classes WHERE class_id = 1)
ORDER BY 1;

INSERT INTO reservations (member_id, class_id) VALUES
    ('HJ001', 1),
    ('HJ005', 3),
    ('HJ006', 3),
    ('HJ007', 4),
    ('HJ001', 5);
