INSERT INTO movies (id, title, genre, language, duration_minutes)
VALUES (1, 'Inception', 'Sci-Fi', 'English', 148),
       (2, 'Dangal', 'Drama', 'Hindi', 161),
       (3, 'Spirited Away', 'Animation', 'Japanese', 125);

INSERT INTO theatres (id, name, city)
VALUES (1, 'Lakeside Cinema', 'Bengaluru'),
       (2, 'Harbour Talkies', 'Mumbai');

INSERT INTO screens (id, theatre_id, name)
VALUES (1, 1, 'Screen 1'),
       (2, 1, 'Screen 2'),
       (3, 2, 'Screen 1'),
       (4, 2, 'Screen 2');

INSERT INTO seats (screen_id, row_label, seat_number)
WITH RECURSIVE numbers (n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM numbers WHERE n < 8)
SELECT sc.id, r.label, numbers.n
FROM screens sc
         CROSS JOIN (SELECT 'A' AS label UNION SELECT 'B' UNION SELECT 'C' UNION SELECT 'D' UNION SELECT 'E') r
         CROSS JOIN numbers
ORDER BY sc.id, r.label, numbers.n;

-- MySQL usually runs in UTC, so take today's date in the same zone as app.time-zone.
SET @today = DATE(CONVERT_TZ(UTC_TIMESTAMP(), '+00:00', '+05:30'));

INSERT INTO shows (movie_id, screen_id, starts_at)
WITH RECURSIVE days (n) AS (SELECT 0 UNION ALL SELECT n + 1 FROM days WHERE n < 6)
SELECT slot.movie_id, sc.id, TIMESTAMP(DATE_ADD(@today, INTERVAL days.n DAY), slot.start_time)
FROM days
         CROSS JOIN screens sc
         JOIN (SELECT 'Screen 1' AS screen, 1 AS movie_id, '10:00:00' AS start_time
               UNION ALL SELECT 'Screen 1', 2, '14:00:00'
               UNION ALL SELECT 'Screen 1', 1, '18:30:00'
               UNION ALL SELECT 'Screen 2', 3, '11:00:00'
               UNION ALL SELECT 'Screen 2', 2, '15:00:00'
               UNION ALL SELECT 'Screen 2', 3, '19:30:00') slot ON slot.screen = sc.name
ORDER BY days.n, sc.id, slot.start_time;

INSERT INTO show_seats (show_id, seat_id, price)
SELECT sh.id, s.id, IF(s.row_label IN ('D', 'E'), 350.00, 250.00)
FROM shows sh
         JOIN seats s ON s.screen_id = sh.screen_id
ORDER BY sh.id, s.id;
