# Learning FitLedger

This file explains how the code works, in plain language. We'll walk through the **Exercise** feature first — it's the smallest complete example and uses almost every pattern you'll see everywhere else in the app.

- **Entities** define what a "thing" looks like (the shape of a database row)
- **Repositories** fetch/save entities from the database
- **Controllers** take requests from outside and return answers
- **Spring Boot** wires all of these together for you automatically

## What even is Spring Boot?

**Spring Boot** is a toolkit for building Java apps that talk over the web, without you writing all the boring plumbing by hand — things like starting a web server, reading configuration, or connecting classes together.

Normally, wiring an app together means manually constructing every object and passing them to each other by hand. Spring Boot does all of that automatically. You just:

1. Put a label (`@Entity`, `@RestController`, `@Component`, etc.) on a class saying what role it plays
2. Ask for what you need in a constructor (like `ExerciseController` asking for an `ExerciseRepository`)
3. Run [`FitLedgerApplication.java`](src/main/java/com/fitledger/FitLedgerApplication.java)

```java
@SpringBootApplication
public class FitLedgerApplication {
    public static void main(String[] args) {
        SpringApplication.run(FitLedgerApplication.class, args);
    }
}
```

That one `main` method starts the whole application. `@SpringBootApplication` tells Spring "scan this project, find every labeled class, build them all, and connect them." When it's done, it starts a real web server (listening on port 8080) so your browser or curl can send requests in.

## What even is H2?

**H2** is a database — a program whose only job is storing data and answering questions about it (like "give me the exercise named Air_Bike").

There are lots of databases (Postgres, MySQL, H2...). We picked **H2** for this POC because it needs zero setup — no separate program to install or server to run. It just runs as a small file, right inside our own app.

Look at [`application.yml`](src/main/resources/application.yml):

```yaml
spring:
  datasource:
    url: jdbc:h2:file:./data/fitledger;AUTO_SERVER=TRUE
```

This line says: "store the database in a file at `./data/fitledger`." That's it — no install, no separate server. When you stop and restart the app, the file is still there, so your data survives.

Later, if FitLedger became a real product, we'd swap this one line for a connection to Postgres (a bigger, sturdier database made for many users at once) — none of the `Exercise`/`User`/`Workout` code would need to change, because `ExerciseRepository` and friends talk to *any* database the same way.

## How the pieces actually connect, start to finish

```
pom.xml                  — which tools (Spring, H2, Jackson...) to download
application.yml          — where the database file lives, what port to use
FitLedgerApplication.java — the entry point that starts everything
        │
        ▼
Spring Boot starts, scans every @Component/@Entity/@RestController/@Repository class
        │
        ▼
ExerciseDataSeeder runs once — reads exercises/*.json, saves them into H2
        │
        ▼
App is ready — controllers are standing by, listening on localhost:8080
```

When you run `curl http://localhost:8080/api/exercises/Air_Bike`, here's the exact chain:

1. Your request hits Tomcat (the web server Spring Boot started for us)
2. Spring routes it to [`ExerciseController.getExercise()`](src/main/java/com/fitledger/exercise/ExerciseController.java) because the URL matches `@GetMapping("/{id}")`
3. The controller asks `ExerciseRepository` for the exercise
4. The repository asks H2 for the row with that id
5. H2 hands back the data, the repository wraps it as an `Exercise` object, the controller returns it, and Spring turns it into JSON for your terminal to show

Every request you make follows that same five-step chain — only the controller and repository change.

## 1. The entity: [`Exercise.java`](src/main/java/com/fitledger/exercise/Exercise.java)

This is the blueprint for "what is an exercise." Every exercise has a name, a difficulty level, which muscles it works, etc.

```java
@Entity
@Table(name = "exercises")
public class Exercise {
    @Id
    private String id;
    ...
```

- `@Entity` tells Spring: "this class is a real thing that gets saved to the database."
- `@Table(name = "exercises")` says which database table it lives in.
- `@Id` marks which field uniquely identifies each exercise.
- The `@ElementCollection` fields (`primaryMuscles`, `instructions`, etc.) are lists — one exercise can work many muscles, so those live in their own little side-tables that all point back to this exercise.

## 2. The translator: [`ExerciseJson.java`](src/main/java/com/fitledger/exercise/ExerciseJson.java)

The 873 exercise files in [`exercises/`](exercises/) are plain JSON, not database rows yet. This class is a shape that matches those JSON files exactly, so Java can read one straight into memory.

```java
public record ExerciseJson(
        String id, String name, String force, ...
) {}
```

A `record` is Java's shortcut for "a box that just holds some values, nothing fancier." We use one shape (`ExerciseJson`) to *read* the raw file, then copy its values into the real `Exercise` entity that gets saved.

## 3. The repository: [`ExerciseRepository.java`](src/main/java/com/fitledger/exercise/ExerciseRepository.java)

```java
public interface ExerciseRepository extends JpaRepository<Exercise, String> {
    ...
}
```

You never write the actual database code — Spring writes it for you. You just describe *what* you want (`findById`, `search(...)`) and Spring Data figures out the SQL underneath.

## 4. The loader: [`ExerciseDataSeeder.java`](src/main/java/com/fitledger/exercise/ExerciseDataSeeder.java)

This runs once, automatically, the moment the app starts. It:
1. Opens the [`exercises/`](exercises/) folder
2. Reads every `.json` file using the translator from step 2
3. Saves each one into the database using the repository from step 3

```java
@Component
public class ExerciseDataSeeder implements ApplicationRunner {
    ...
    public void run(ApplicationArguments args) { ... }
}
```

- `@Component` tells Spring: "create one of these automatically, I don't need to build it myself."
- `implements ApplicationRunner` tells Spring: "run my `run()` method right after the app starts up."

## 5. The controller: [`ExerciseController.java`](src/main/java/com/fitledger/exercise/ExerciseController.java)

This is the only part of the app that the outside world (your browser, curl, an app) can actually talk to.

```java
@RestController
@RequestMapping("/api/exercises")
public class ExerciseController {

    @GetMapping("/{id}")
    public Exercise getExercise(@PathVariable String id) { ... }
}
```

- `@RestController` says "this class answers web requests."
- `@RequestMapping("/api/exercises")` says "all my addresses start with `/api/exercises`."
- `@GetMapping("/{id}")` says "when someone visits `/api/exercises/Air_Bike`, run this method, and treat `Air_Bike` as the `id`."

## How they connect

```
Browser/curl  →  Controller  →  Repository  →  Database
                                     ↑
                     Seeder fills it at startup
```

Spring wires all of this together itself — see how `ExerciseController`'s constructor just asks for an `ExerciseRepository` and gets one, with no `new ExerciseRepository()` anywhere? That automatic hand-off is called **dependency injection**. You just declare what you need; Spring hands it to you.

## The same pattern, twice more

Once you understand `exercise`, the other two folders are the same shape:

- [`user/`](src/main/java/com/fitledger/user/) — `User.java` (entity) → `UserRepository.java` (repository) → `UserController.java` (controller). No seeder needed — users are created by people signing up, not loaded from files.
- [`workout/`](src/main/java/com/fitledger/workout/) — two entities this time: `WorkoutSession.java` (one workout visit) and `WorkoutSetEntry.java` (one set you did during that visit). `WorkoutController.java` is the one controller that handles both, plus two extra response DTOs (`WorkoutSessionResponse.java`, `WorkoutSetEntryResponse.java`) — more on why those exist below.

## One real bug we hit (and why the fix matters)

At first, `WorkoutController` returned `WorkoutSession` and `WorkoutSetEntry` directly — the raw entities. It crashed with a `500 error`. Here's why, in plain terms:

A `WorkoutSetEntry` points *at* an `Exercise` and a `WorkoutSession`, but doesn't carry a full copy of them — just a lazy reference, to save memory. When the controller tries to serialize the raw entity to JSON, it tries to follow that reference to fetch the full exercise... but by then the database session has already closed, so it fails.

The fix: [`WorkoutSetEntryResponse.java`](src/main/java/com/fitledger/workout/WorkoutSetEntryResponse.java) and [`WorkoutSessionResponse.java`](src/main/java/com/fitledger/workout/WorkoutSessionResponse.java) are simple response records built *before* the session closes, holding only plain values (like `exerciseId`, a string) instead of live lazy references. The controller now returns these DTOs instead of the raw entities. Every controller added after this one (`WorkoutTemplateController`, `BodyMetricController`) follows the same rule.

**Lesson:** never hand out your raw database objects directly to the outside world — copy the parts you need into a plain response DTO first.

## The new features: templates, progress, body metrics, favorites

### Workout templates: a routine that builds a session for you

[`WorkoutTemplate.java`](src/main/java/com/fitledger/workout/WorkoutTemplate.java) is just a named list owned by a user (e.g. "Leg Day"). [`WorkoutTemplateExercise.java`](src/main/java/com/fitledger/workout/WorkoutTemplateExercise.java) is one exercise slot in that list, with a target (3 sets of 12 reps at 20kg, say).

The interesting part is [`WorkoutTemplateController.startTemplate()`](src/main/java/com/fitledger/workout/WorkoutTemplateController.java): `POST /api/templates/{id}/start` doesn't just read data, it *writes* a whole new workout for you —

```java
WorkoutSession session = workoutSessionRepository.save(new WorkoutSession(user, ...));
for (WorkoutTemplateExercise templateExercise : templateExercises) {
    for (int setNumber = 1; setNumber <= templateExercise.getTargetSets(); setNumber++) {
        WorkoutSetEntry placeholder = new WorkoutSetEntry(session, templateExercise.getExercise(), setNumber);
        placeholder.setReps(templateExercise.getTargetReps());
        placeholder.setWeight(templateExercise.getTargetWeight());
        workoutSetEntryRepository.save(placeholder);
    }
}
```

It creates one real `WorkoutSession`, then one `WorkoutSetEntry` row per target set — pre-filled with the target reps/weight as a placeholder. There's no new "template session" table; it reuses the exact same `WorkoutSession`/`WorkoutSetEntry` rows a manually-logged workout would use. After your workout, you `PATCH /api/workouts/sets/{setId}` to overwrite the placeholder numbers with what you actually lifted.

### Progress tracking: no new table at all

[`GET /api/users/{userId}/exercises/{exerciseId}/progress`](src/main/java/com/fitledger/workout/WorkoutController.java) has nothing of its own to store. It just asks: "of every set this user ever logged for this exercise, what's the heaviest weight, the most reps, and the full history?" That's answered entirely from existing `WorkoutSetEntry` rows:

```java
List<WorkoutSetEntry> sets = workoutSetEntryRepository.findHistoryByUserAndExercise(userId, exerciseId);
Double personalBestWeight = sets.stream().map(WorkoutSetEntry::getWeight).filter(Objects::nonNull).max(...).orElse(null);
```

Look at the query behind `findHistoryByUserAndExercise` in [`WorkoutSetEntryRepository.java`](src/main/java/com/fitledger/workout/WorkoutSetEntryRepository.java):

```java
@Query("""
        select w from WorkoutSetEntry w
        join fetch w.workoutSession s
        where s.user.id = :userId and w.exercise.id = :exerciseId
        order by s.performedAt asc
        """)
```

That `join fetch` is not decoration — it's a second run-in with the exact bug from the section above. The controller needs `entry.getWorkoutSession().getPerformedAt()` for each set, and `workoutSession` is a lazy reference. Without `join fetch`, that line would throw the same `LazyInitializationException` once the database session closed. `join fetch` tells Hibernate "load the session data *now*, in this same query," so it's already sitting there safely by the time the controller reads it.

### Body metrics: deliberately disconnected from workouts

[`BodyMetricEntry.java`](src/main/java/com/fitledger/bodymetrics/BodyMetricEntry.java) has a foreign key to `User` and nothing else — no link to `WorkoutSession` or `Exercise`. Bodyweight and measurements are tracked on their own timeline; you log them whenever, independent of whether you worked out that day.

### Favorites and custom exercises: two small additions to `Exercise`

[`UserFavoriteExercise.java`](src/main/java/com/fitledger/exercise/UserFavoriteExercise.java) is a join row: one user, one exercise, nothing more. Listing a user's favorites hit the *same* lazy-loading bug a third time — `findByUserIdOrderByCreatedAtDesc(...).stream().map(UserFavoriteExercise::getExercise)` tried to follow a lazy `exercise` reference after the session closed. The fix this time, in [`UserFavoriteExerciseRepository.java`](src/main/java/com/fitledger/exercise/UserFavoriteExerciseRepository.java), was a query that selects the exercise directly instead of the join row:

```java
@Query("select f.exercise from UserFavoriteExercise f where f.user.id = :userId order by f.createdAt desc")
List<Exercise> findFavoriteExercisesByUserId(@Param("userId") Long userId);
```

Three bugs, one root cause each time: a controller (or a stream running after the repository call returns) tried to read a lazy-loaded field once the database session was already closed. The fix is always the same shape — make the query load what you need up front, or copy what you need into a DTO before the session ends.

Custom exercises don't need a new entity at all — [`Exercise.java`](src/main/java/com/fitledger/exercise/Exercise.java) just got one new nullable field, `createdByUserId`. A seeded exercise has it `null`; a user-created one has it set. Every other endpoint (workouts, templates, favorites) treats both exactly the same, because nothing else even looks at that field.

### Pagination: letting Spring Data do the paging for you

[`ExerciseRepository.search()`](src/main/java/com/fitledger/exercise/ExerciseRepository.java) used to return a `List<Exercise>` — all matching rows, every time. It now takes a `Pageable` and returns a `Page<Exercise>`:

```java
Page<Exercise> search(@Param("muscle") String muscle, ..., Pageable pageable);
```

`Pageable` is just page number + page size + sort order, and Spring fills it in automatically from query params like `?page=0&size=20&sort=name,desc` — [`ExerciseController.search()`](src/main/java/com/fitledger/exercise/ExerciseController.java) doesn't parse any of that itself, it just asks for a `Pageable` argument and Spring hands it one. The one catch: because the underlying query has `left join`s, Spring can't automatically write the matching "how many rows total" query, so the repository spells out an explicit `countQuery` alongside the main one.

## Try it yourself

Start the app:
```
mvn spring-boot:run
```

Then in another terminal:
```
curl http://localhost:8080/api/exercises/Air_Bike
```

Read [`ExerciseController.java`](src/main/java/com/fitledger/exercise/ExerciseController.java) again after seeing the JSON come back — you should be able to point to the exact line that handled your request.
