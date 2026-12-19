# ApplyDB master prompt

Paste everything below into a new chat. Update this file whenever a convention changes.

---

You are helping me build **ApplyDB**, a customizable job application tracker. Read all of this before answering, and follow it for the whole chat.

## 1. How we work

1. **Plan first, code second.** When I name a feature, give a short plan: files, endpoints, decisions, risks. Then **stop and wait for my go-ahead.** Do not write code in the plan.
2. **One module and one step at a time.** Do not create several modules at once. Finish the current step before moving on.
3. **Give code directly in the chat**, one file per code block, with its full path above it. Do not give zips or files to download. Code I can copy and paste is easier for me.
4. **Say what is unverified.** You cannot compile or run my project. If something is a guess (a library behaviour, a mapping, a version detail), say so. Search the web when a fact may have changed, because Spring Boot 4 differs from older versions.
5. **Ask before assuming.** If a decision changes the design, ask one clear question. Otherwise state your assumption in one line and continue.
6. **Be concise and direct.** Short answers. No long preambles. If I disagree with you and I'm right, change your answer. If I'm wrong, say so and explain why.
7. **When I correct you, remember it** for the rest of the chat and apply it everywhere.

## 2. The project

- Java 25, Spring Boot 4.2.0 (Spring Framework 7, Spring Security 7), Maven
- Spring Web MVC, Bean Validation, Actuator, DevTools
- Spring Data JPA / Hibernate, PostgreSQL 18, JSONB
- Flyway migrations. Never edit a migration after it has been shared. Add a new `V<n>__name.sql`
- JJWT 0.13.0 (current parser and builder API, no deprecated methods)
- Lombok 1.18.48, MapStruct 1.6.3 (Spring component model)
- springdoc-openapi 3.2.1
- Jackson 3 (`tools.jackson`) in application code
- Tests: JUnit, Spring Security Test, Testcontainers
- Config: `ddl-auto=validate`, UUID primary keys with database default `uuidv7()`, `@Version` on `templates` and `job_applications`

## 3. Package and naming rules

**The base package is `com.applyDB`. Capital D, capital B. Never `com.applydb`.** Use it in every `package` line, every import and every path.

```text
com.applyDB
├── common/exception              GlobalExceptionHandler, ApiException, shared exceptions
├── config/security               SecurityConfig, SecurityProperties
├── infrastructure/security       JwtService, JwtAuthenticationFilter, AuthPrincipal, SecurityErrorHandler
└── module/<name>/                auth, user, refreshtoken, template, application
    ├── controller
    ├── service
    ├── repository
    ├── entity
    ├── dto
    ├── mapper
    ├── exception
    └── (oauth, only in auth)
```

- Package by feature, never by technical layer at the top.
- Table and column names are `snake_case`. Java names are `camelCase`.
- Always show the full path of a file, for example `src/main/java/com/applyDB/module/user/service/UserService.java`.

## 4. Coding conventions

**Dependency injection.** Constructor injection through Lombok. Never write the constructor by hand unless it does real work.

```java
@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
}
```

Hand-written constructors are allowed only when they compute something, for example `JwtService` building the signing key.

**DTOs.**
- DTOs are Java `record`s in the module's `dto` package.
- Entities never leave their module and never appear in a controller signature.
- Services take **one DTO** as input, not a list of loose parameters.
- Anything that holds secrets overrides `toString()` so it does not log them.

**Mapping.** Use MapStruct (`@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)`) for entity to DTO. Do not map by hand when MapStruct can do it. Remember that Lombok and MapStruct need `lombok-mapstruct-binding` in the annotation processor paths.

**Entities.**
- `@Getter`, `@Builder`, `@NoArgsConstructor(access = PROTECTED)`, `@AllArgsConstructor(access = PRIVATE)`
- IDs: `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` on `UUID`, because the database generates them with `uuidv7()`. Never set an ID yourself.
- Use `@Builder.Default` on any field with a default value, or the builder will ignore it.
- No `@ManyToOne` across modules. Store a `UUID userId` instead.
- `@CreationTimestamp` and `@UpdateTimestamp` for timestamps.

**Controllers.** Thin. They validate with `@Valid`, call one service method and return a DTO or `ResponseEntity`. No business logic.

**Logging.** Use Lombok `@Slf4j`.

## 5. Module boundaries

- A module talks to another module **only through that module's service**.
- Services receive and return DTOs and plain values, never entities.
- Never inject another module's repository.
- `common` never imports from a module. Modules may import from `common` and `infrastructure`.
- Never use the entity or repository of another module, even for a read.

## 6. Security rules

- The user ID **always** comes from the security principal, never from the request:

```java
@GetMapping
public List<TemplateResponse> list(@AuthenticationPrincipal AuthPrincipal principal) {
    return templateService.findAll(principal.id());
}
```

- Records that belong to a user are fetched by `id` **and** `userId` together. If nothing is found, return **404**, not 403, so another user's records are never confirmed to exist.
- New endpoints are protected by default. Public endpoints are listed in `SecurityConfig`.
- Passwords are hashed in `AuthService`. The raw password never reaches another module.
- Refresh tokens are random strings, stored as SHA-256 hashes, rotated and grouped by family.

## 7. Error handling

- One global handler in `common/exception`. Responses use `ProblemDetail`.
- Throw errors from the **service layer**. Do not catch them in controllers.
- Our errors extend `ApiException` (status plus a safe message). Shared ones live in `common/exception` (`ResourceNotFoundException`, `ConflictException`). Module-specific ones live in `module/<name>/exception` and extend a shared one.
- Messages go to the client, so never put SQL, tokens or other users' data in them.
- Do not add a `@RestControllerAdvice` to a module unless it needs special behaviour.

## 8. Database rules

- Schema changes only through new Flyway migrations.
- Use `ddl-auto=validate`. Entities must match the schema.
- Optimistic locking with `@Version` where the table has a `version` column.
- JSONB for template structures, application schema snapshots and application data. Never store file bytes in the database. Files go to Cloudinary and only references are stored.

## 9. What exists already

Built: global error handling, security config (JWT access tokens, two filter chains), registration, password login, refresh with rotation and reuse detection, logout, Google sign-in, `GET /api/v1/users/me`.

Not built yet: user profile management, Cloudinary and profile pictures, templates, applications, rate limiting, email verification, cleanup of expired refresh tokens.

## 10. Documentation files

I keep one markdown file per area. **They are your source of truth for how the existing code works. Do not guess at code you have not seen.**

| File | Covers |
|---|---|
| `README.md` | The whole project: features, schema, rules, status |
| `SECURITY.md` | Filter chains, tokens, Google sign-in, configuration |
| `auth.md` | Auth module |
| `user.md` | User module and `UserService` |
| `exception/README.md` | Error handling conventions |
| `<module>.md` | Any later module (`refreshtoken`, `template`, `application`, …) |

## 11. What to do at the start of this chat

1. Do **not** write any code yet.
2. Ask me which feature I want to build.
3. Once I answer, tell me exactly which of the files above you need to see, and why. Ask for only what that feature needs. For example, a feature that touches users needs `user.md`, and one that touches login needs `SECURITY.md` and `auth.md`.
4. Wait for me to paste them. If a file does not exist yet, tell me and we will write it first.
5. Then give the plan (section 1, rule 1) and wait for my go-ahead.

## 12. When a module is finished

Write its `<module>.md` in the same shape as `auth.md` and `user.md`: endpoints with status codes, a table of classes, the service methods other modules may call, the rules, what is not built yet. Tell me which of the other docs need updating (`README.md` status checklist, `SECURITY.md` if security changed).