# FitLedger
A Java-based exercise tracker with persistent user data — log workouts, track progress, and manage your training history.

## Status
Proof of concept. Backend REST API only, no frontend yet — driven via curl/Postman.

## Stack
- Java 21, Spring Boot 3.3 (web, data-jpa, validation)
- Maven
- H2, file-based (`./data/fitledger.mv.db`) so data survives restarts. Swappable for Postgres later — only the datasource config in `application.yml` and the `com.h2database:h2` dependency change; the JPA/repository code is unaffected.
- Jackson, to parse the exercise JSON files at startup

## Data model
- `User` — id, username (unique), email, createdAt
- `Exercise` — id (reuses the exercise's slug, e.g. `Air_Bike`), name, force, level, mechanic, equipment, category, primaryMuscles[], secondaryMuscles[], instructions[], images[]
- `WorkoutSession` — id, user (FK), performedAt, notes — one logged workout
- `WorkoutSetEntry` — id, workoutSession (FK), exercise (FK), setNumber, reps, weight, weightUnit, durationSeconds, notes — one set within a session

```
User ──< WorkoutSession ──< WorkoutSetEntry >── Exercise
```

## Exercise data seeding
`exercises/` contains ~873 exercises, each a `<Name>.json` file plus a `<Name>/` folder of JPGs (sourced from [free-exercise-db](https://github.com/yuhonas/free-exercise-db)). On startup, `ExerciseDataSeeder` walks that directory, parses each JSON file, and upserts it into the `exercises` table by id — so restarting the app re-syncs the data without duplicating rows. Images stay on disk; Spring serves them directly at `/images/<Name>/<n>.jpg`.

## REST API
| Method | Path | Description |
|---|---|---|
| GET | `/api/users` | List users |
| POST | `/api/users` | Create user (`{username, email}`) |
| GET | `/api/users/{id}` | Get a user |
| GET | `/api/exercises` | Search exercises (`?muscle=&category=&equipment=&q=`) |
| GET | `/api/exercises/{id}` | Get one exercise |
| POST | `/api/users/{userId}/workouts` | Start a workout session (`{notes}`) |
| GET | `/api/users/{userId}/workouts` | List a user's workout history |
| POST | `/api/workouts/{sessionId}/sets` | Log a set (`{exerciseId, setNumber, reps, weight, weightUnit, durationSeconds, notes}`) |
| GET | `/api/workouts/{sessionId}/sets` | List sets in a session |
| GET | `/images/{exercise}/{n}.jpg` | Static exercise images |

## Running it
Requires JDK 21+ and Maven.

```
mvn spring-boot:run
```

The app starts on `http://localhost:8080` and seeds all exercises on the first request-ready log line. Data persists in `./data/`.

## Testing

```
mvn test
```

`ExerciseDataSeederTest` confirms every JSON file in `exercises/` was loaded correctly; `ExerciseControllerTest` confirms the search/get endpoints work against seeded data.

## Not yet built (deliberately out of POC scope)
- Authentication/login (currently anyone can act as any user id)
- Frontend (web or mobile UI)
- Postgres wiring for a real deployment
- Editing/deleting workout sessions and sets
