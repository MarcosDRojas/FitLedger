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
- `Exercise` — id (reuses the exercise's slug, e.g. `Air_Bike`), name, force, level, mechanic, equipment, category, primaryMuscles[], secondaryMuscles[], instructions[], images[], createdByUserId (set only for user-created custom exercises)
- `WorkoutSession` — id, user (FK), performedAt, notes — one logged workout
- `WorkoutSetEntry` — id, workoutSession (FK), exercise (FK), setNumber, reps, weight, weightUnit, durationSeconds, notes — one set within a session
- `WorkoutTemplate` — id, user (FK), name, createdAt — a reusable routine (e.g. "Leg Day")
- `WorkoutTemplateExercise` — id, workoutTemplate (FK), exercise (FK), position, targetSets, targetReps, targetWeight, notes — one exercise slot within a template
- `BodyMetricEntry` — id, user (FK), recordedAt, weightKg, waistCm, chestCm, hipsCm, notes — a bodyweight/measurement snapshot
- `UserFavoriteExercise` — id, user (FK), exercise (FK), createdAt — a user's saved favorite exercise (unique per user+exercise)

```mermaid
erDiagram
    USER ||--o{ WORKOUT_SESSION : logs
    USER ||--o{ WORKOUT_TEMPLATE : owns
    USER ||--o{ BODY_METRIC_ENTRY : tracks
    USER ||--o{ USER_FAVORITE_EXERCISE : favorites
    EXERCISE ||--o{ WORKOUT_SET_ENTRY : "used in"
    EXERCISE ||--o{ WORKOUT_TEMPLATE_EXERCISE : "used in"
    EXERCISE ||--o{ USER_FAVORITE_EXERCISE : "favorited as"
    WORKOUT_SESSION ||--o{ WORKOUT_SET_ENTRY : contains
    WORKOUT_TEMPLATE ||--o{ WORKOUT_TEMPLATE_EXERCISE : contains

    USER {
        Long id
        string username
        string email
    }
    EXERCISE {
        string id
        string name
        string level
        string category
        Long createdByUserId
    }
    WORKOUT_SESSION {
        Long id
        Long userId
        Instant performedAt
        string notes
    }
    WORKOUT_SET_ENTRY {
        Long id
        Long workoutSessionId
        string exerciseId
        int setNumber
        Integer reps
        Double weight
    }
    WORKOUT_TEMPLATE {
        Long id
        Long userId
        string name
    }
    WORKOUT_TEMPLATE_EXERCISE {
        Long id
        Long workoutTemplateId
        string exerciseId
        int position
        int targetSets
    }
    BODY_METRIC_ENTRY {
        Long id
        Long userId
        Instant recordedAt
        double weightKg
    }
    USER_FAVORITE_EXERCISE {
        Long id
        Long userId
        string exerciseId
    }
```

## How the pieces fit together

The six features built on top of the original users/exercises/workouts core aren't independent — templates in particular exist specifically to *produce* workout sessions, and progress tracking exists to *read back* what was logged. There's no new "progress" or "template snapshot" table; both derive from data that's already there.

- **Templates → sessions → sets**: a `WorkoutTemplate` is just a named list of `WorkoutTemplateExercise` slots (exercise + target sets/reps/weight). `POST /api/templates/{id}/start` creates a real `WorkoutSession`, then writes one placeholder `WorkoutSetEntry` per target set, pre-filled with the template's target reps/weight. Nothing new to learn here — it reuses the exact same `WorkoutSetEntry` table a manually-logged set would use.
- **Editing closes the loop**: those placeholder sets are just normal rows, so `PATCH /api/workouts/sets/{setId}` (built for exactly this) is how you swap the "planned" numbers for what you actually lifted after the workout.
- **Progress reads, it doesn't store**: `GET /api/users/{userId}/exercises/{exerciseId}/progress` has no table of its own — it queries every `WorkoutSetEntry` a user has ever logged for one exercise, ordered by session date, and computes the max weight/reps and a time-ordered history from that. Log a set anywhere (manually or via a template), and progress reflects it immediately.
- **Body metrics are separate on purpose**: `BodyMetricEntry` has no FK to workouts at all — bodyweight/measurements are tracked on their own timeline, not tied to a specific session.
- **Favorites and custom exercises both hang off `Exercise`**: a favorite is just a join row between `User` and `Exercise`; a custom exercise is a normal `Exercise` row with `createdByUserId` set instead of null. Once created, a custom exercise works identically everywhere — it can go in a template, get logged in a set, or be favorited — because none of that code distinguishes seeded from custom exercises.

```mermaid
graph TD
    A["POST /api/users/{userId}/templates<br/>create a template"] --> B["POST /api/templates/{id}/exercises<br/>add exercise slots + targets"]
    B --> C["POST /api/templates/{id}/start"]
    C --> D["new WorkoutSession"]
    C --> E["placeholder WorkoutSetEntry rows<br/>(reps/weight copied from targets)"]
    E --> F["PATCH /api/workouts/sets/{setId}<br/>fill in what you actually lifted"]
    F --> G["GET /api/users/{userId}/exercises/{exerciseId}/progress"]
    G --> H["personal best + weight-over-time history"]
```

Both `GET /api/users/{userId}/body-metrics` and the progress endpoint above return plain, time-ordered series (one point per entry/set) — that's deliberate, so a future frontend can plot either one directly (e.g. bodyweight/waist trend, or bench press weight over time) without any extra aggregation step.

## Exercise data seeding
`exercises/` contains ~873 exercises, each a `<Name>.json` file plus a `<Name>/` folder of JPGs (sourced from [free-exercise-db](https://github.com/yuhonas/free-exercise-db)). On startup, `ExerciseDataSeeder` walks that directory, parses each JSON file, and upserts it into the `exercises` table by id — so restarting the app re-syncs the data without duplicating rows. Images stay on disk; Spring serves them directly at `/images/<Name>/<n>.jpg`.

## REST API

**Users**

| Method | Path | Description |
|---|---|---|
| GET | `/api/users` | List users |
| POST | `/api/users` | Create user (`{username, email}`) |
| GET | `/api/users/{id}` | Get a user |

**Exercises**

| Method | Path | Description |
|---|---|---|
| GET | `/api/exercises` | Search exercises (`?muscle=&category=&equipment=&q=`), paginated (`?page=&size=&sort=name,desc`) |
| GET | `/api/exercises/{id}` | Get one exercise |
| POST | `/api/exercises` | Create a custom exercise (`{userId, name, force, level, mechanic, equipment, category, primaryMuscles, secondaryMuscles, instructions}`) |
| POST | `/api/users/{userId}/favorites/{exerciseId}` | Favorite an exercise |
| DELETE | `/api/users/{userId}/favorites/{exerciseId}` | Unfavorite an exercise |
| GET | `/api/users/{userId}/favorites` | List a user's favorite exercises |
| GET | `/images/{exercise}/{n}.jpg` | Static exercise images |

**Workouts**

| Method | Path | Description |
|---|---|---|
| POST | `/api/users/{userId}/workouts` | Start a workout session (`{notes}`) |
| GET | `/api/users/{userId}/workouts` | List a user's workout history |
| PATCH | `/api/workouts/{sessionId}` | Update a session's notes |
| DELETE | `/api/workouts/{sessionId}` | Delete a session and its sets |
| POST | `/api/workouts/{sessionId}/sets` | Log a set (`{exerciseId, setNumber, reps, weight, weightUnit, durationSeconds, notes}`) |
| GET | `/api/workouts/{sessionId}/sets` | List sets in a session |
| PATCH | `/api/workouts/sets/{setId}` | Update a logged (or placeholder) set |
| DELETE | `/api/workouts/sets/{setId}` | Delete a set |
| GET | `/api/users/{userId}/exercises/{exerciseId}/progress` | Personal best + weight-over-time history for one exercise |

**Workout templates**

| Method | Path | Description |
|---|---|---|
| POST | `/api/users/{userId}/templates` | Create a template (`{name}`) |
| GET | `/api/users/{userId}/templates` | List a user's templates |
| GET | `/api/templates/{id}` | Get one template |
| DELETE | `/api/templates/{id}` | Delete a template and its exercise slots |
| POST | `/api/templates/{id}/exercises` | Add an exercise slot (`{exerciseId, position, targetSets, targetReps, targetWeight, notes}`) |
| GET | `/api/templates/{id}/exercises` | List a template's exercise slots |
| POST | `/api/templates/{id}/start` | Start a session from the template (`{userId}`) — creates a session + placeholder sets |

**Body metrics**

| Method | Path | Description |
|---|---|---|
| POST | `/api/users/{userId}/body-metrics` | Log a bodyweight/measurement entry (`{weightKg, waistCm, chestCm, hipsCm, notes}`) |
| GET | `/api/users/{userId}/body-metrics` | List a user's entries, ordered by date |
| DELETE | `/api/body-metrics/{id}` | Delete an entry |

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

`ExerciseDataSeederTest` confirms every JSON file in `exercises/` was loaded correctly; `ExerciseControllerTest` confirms the search/get endpoints work against seeded data; `WorkoutTemplateControllerTest` confirms starting a template creates a session with correctly pre-filled placeholder sets.

## Not yet built (deliberately out of POC scope)
- Authentication/login (currently anyone can act as any user id)
- Frontend (web or mobile UI)
- Postgres wiring for a real deployment
