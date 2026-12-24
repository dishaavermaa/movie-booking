CREATE TABLE movies (
    id               BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title            VARCHAR(200) NOT NULL,
    genre            VARCHAR(50)  NOT NULL,
    language         VARCHAR(50)  NOT NULL,
    duration_minutes INT          NOT NULL
);

CREATE TABLE theatres (
    id   BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    city VARCHAR(100) NOT NULL,
    INDEX idx_theatres_city (city)
);

CREATE TABLE screens (
    id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    theatre_id BIGINT      NOT NULL,
    name       VARCHAR(50) NOT NULL,
    CONSTRAINT uk_screens_name UNIQUE (theatre_id, name),
    CONSTRAINT fk_screens_theatre FOREIGN KEY (theatre_id) REFERENCES theatres (id)
);

CREATE TABLE seats (
    id          BIGINT     NOT NULL AUTO_INCREMENT PRIMARY KEY,
    screen_id   BIGINT     NOT NULL,
    row_label   VARCHAR(2) NOT NULL,
    seat_number INT        NOT NULL,
    CONSTRAINT uk_seats_position UNIQUE (screen_id, row_label, seat_number),
    CONSTRAINT fk_seats_screen FOREIGN KEY (screen_id) REFERENCES screens (id)
);

CREATE TABLE shows (
    id        BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    movie_id  BIGINT      NOT NULL,
    screen_id BIGINT      NOT NULL,
    starts_at DATETIME(6) NOT NULL,
    INDEX idx_shows_movie_start (movie_id, starts_at),
    CONSTRAINT uk_shows_screen_start UNIQUE (screen_id, starts_at),
    CONSTRAINT fk_shows_movie FOREIGN KEY (movie_id) REFERENCES movies (id),
    CONSTRAINT fk_shows_screen FOREIGN KEY (screen_id) REFERENCES screens (id)
);

CREATE TABLE seat_holds (
    id             BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    show_id        BIGINT       NOT NULL,
    customer_email VARCHAR(254) NOT NULL,
    expires_at     DATETIME(6)  NOT NULL,
    CONSTRAINT fk_seat_holds_show FOREIGN KEY (show_id) REFERENCES shows (id)
);

CREATE TABLE show_seats (
    id         BIGINT                               NOT NULL AUTO_INCREMENT PRIMARY KEY,
    show_id    BIGINT                               NOT NULL,
    seat_id    BIGINT                               NOT NULL,
    price      DECIMAL(10, 2)                       NOT NULL,
    status     ENUM ('AVAILABLE', 'HELD', 'BOOKED') NOT NULL DEFAULT 'AVAILABLE',
    hold_id    BIGINT                               NULL,
    held_until DATETIME(6)                          NULL,
    INDEX idx_show_seats_expiry (status, held_until),
    CONSTRAINT uk_show_seats UNIQUE (show_id, seat_id),
    CONSTRAINT fk_show_seats_show FOREIGN KEY (show_id) REFERENCES shows (id),
    CONSTRAINT fk_show_seats_seat FOREIGN KEY (seat_id) REFERENCES seats (id),
    CONSTRAINT fk_show_seats_hold FOREIGN KEY (hold_id) REFERENCES seat_holds (id)
);

CREATE TABLE bookings (
    id             BIGINT                          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    reference      VARCHAR(10)                     NOT NULL,
    hold_id        BIGINT                          NOT NULL,
    show_id        BIGINT                          NOT NULL,
    customer_email VARCHAR(254)                    NOT NULL,
    total_amount   DECIMAL(10, 2)                  NOT NULL,
    status         ENUM ('CONFIRMED', 'CANCELLED') NOT NULL,
    created_at     DATETIME(6)                     NOT NULL,
    INDEX idx_bookings_email (customer_email),
    CONSTRAINT uk_bookings_reference UNIQUE (reference),
    CONSTRAINT uk_bookings_hold UNIQUE (hold_id),
    CONSTRAINT fk_bookings_hold FOREIGN KEY (hold_id) REFERENCES seat_holds (id),
    CONSTRAINT fk_bookings_show FOREIGN KEY (show_id) REFERENCES shows (id)
);

CREATE TABLE booking_seats (
    booking_id   BIGINT NOT NULL,
    show_seat_id BIGINT NOT NULL,
    PRIMARY KEY (booking_id, show_seat_id),
    CONSTRAINT fk_booking_seats_booking FOREIGN KEY (booking_id) REFERENCES bookings (id),
    CONSTRAINT fk_booking_seats_show_seat FOREIGN KEY (show_seat_id) REFERENCES show_seats (id)
);
