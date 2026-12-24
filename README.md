# Movie booking

A backend for booking cinema seats. You browse movies, pick a show, hold up to six seats for five minutes, and confirm the hold to get a booking reference. A booking can be cancelled until two hours before the show, which puts the seats back on sale.

It is a Spring Boot 4 application on Java 21, with MySQL for storage and Flyway for the schema and seed data. There is no frontend and no login.

## Running it

You need Java 21 and Docker.

```bash
docker compose up -d --wait
./mvnw spring-boot:run
```

The API is on port 8080, and Swagger UI is at http://localhost:8080/swagger-ui.html.

On first start Flyway adds three movies, a theatre each in Bengaluru and Mumbai, and seven days of shows starting today. The seed runs once, so after a week there are no upcoming shows left. `docker compose down -v` clears the database so the next start seeds it again.

To use another MySQL server, set `DB_URL`, `DB_USER` and `DB_PASSWORD`.

Run the tests with `./mvnw test`. The integration tests start MySQL through Testcontainers, so Docker has to be running, but the compose database does not.

## Trying it out

List movies, then find the shows for one of them on a given day in the next week:

```bash
curl localhost:8080/api/movies
curl "localhost:8080/api/shows?movieId=1&city=Bengaluru&date=2026-12-25"
```

Look at the seat map of a show. Each seat has a `showSeatId`, which is what you send when holding it:

```bash
curl localhost:8080/api/shows/13/seats
```

Hold two seats, then confirm using the `id` from the response:

```bash
curl -X POST localhost:8080/api/shows/13/holds \
  -H "Content-Type: application/json" \
  -d '{"showSeatIds": [481, 482], "customerEmail": "asha@example.com"}'

curl -X POST localhost:8080/api/holds/1/confirm
```

List bookings for an email address, or cancel one by its reference:

```bash
curl "localhost:8080/api/bookings?email=asha@example.com"
curl -X POST localhost:8080/api/bookings/K7PM2XQA/cancel
```

Errors come back as `application/problem+json`. A seat that is already taken gives 409, and confirming an expired hold gives 410.

## How seat locking works

Every seat of every show has its own row in `show_seats`, with its status, the hold it belongs to and when that hold runs out. To hold seats, the service selects the requested rows with `SELECT ... FOR UPDATE`, checks that all of them are free, and marks them as held in the same transaction. If any seat is taken, nothing changes.

Two people going for the same seat queue up on the row lock. The second one gets the lock after the first commits, sees the seat is held, and gets a 409. Rows are always locked in id order, so two requests for overlapping seats cannot each wait on a row the other already has.

Expiry does not depend on the cleanup job. A held seat whose `held_until` has passed counts as available wherever the status is checked. A job runs every 30 seconds to reset those rows, which mostly keeps the table tidy.

Confirming locks the hold row first. If two confirm requests arrive together, the second waits, finds the booking the first one made, and returns it.

### Why not optimistic locking

With a version column, everyone going for a seat would read it as free and do the work, and all but one would fail when writing. That suits data where conflicts are rare. Here the good seats for a popular show are exactly what people compete for, so conflicts are the normal case.

A hold can also cover several seats. With optimistic locking, a conflict on the last seat means rolling back the others and either retrying or turning a version error into a useful message. With row locks, the check happens once, against current data, and the answer is a plain yes or no.

The cost is that requests for the same seats wait for each other and keep a database connection while they do. The transactions are a few short queries with no outside calls, so I think that is a fair trade. If payment were added, it would have to happen outside the lock.

## Known limitations

There is no authentication. Anyone who knows a hold id can confirm it, anyone with a reference can cancel the booking, and anyone can list bookings for any email address. Hold ids are sequential, so they are easy to guess.

Payment is not modelled. Confirming a hold books the seats straight away.

Nothing stops one person from holding many seats through repeated requests, since the limit of six applies per hold.

All times are local times in one zone, set by `app.time-zone` (Asia/Kolkata by default). Theatres in different zones would need a zone per theatre. The seed data also assumes this zone when working out today's date.

Hold expiry uses the application's clock. If you run several instances, their clocks need to be in sync.

Shows, theatres and prices can only be changed in the database. There are no admin endpoints.
