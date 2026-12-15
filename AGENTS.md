# LifeOS AI & Team Development Guidelines

## 1. Architecture Boundaries (V1.0 Baseline)
- **Target Platform**: Windows Desktop Web (Chrome / Edge 1280px–1920px).
- **Backend**: Modular Monolith on Java 21 bytecode (`--release 21`, runnable on JDK 21/25), Spring Boot 3.5.x, Spring Security, MyBatis-Plus 3.5.x, MySQL 8 + Flyway, zero Lombok, zero Redis.
- **Frontend**: Vue 3 + TypeScript + Vite + Element Plus (customized modern minimalist theme) + Tailwind CSS + Pinia + Axios + Tiptap + ECharts.
- **Database**: 12 core tables managed strictly via Flyway (`backend/src/main/resources/db/migration/`). Never modify applied migration SQL; always add `V2__*.sql`, `V3__*.sql`, etc.

## 2. Hard Rules
1. **Strict User Data Isolation**: Always obtain `userId` from Spring Security context (`CurrentUserUtil.requireUserId()`). Never trust client-supplied `userId`. Every read/update/delete must verify ownership.
2. **Real Data Only**: Never hardcode mock statistics in Dashboard or Insights. Every metric must come from real database aggregation.
3. **Token Revocation**: Increment `users.token_version` on logout and password change; `JwtAuthenticationFilter` verifies `tokenVersion` on every authenticated request.
4. **D-Drive First**: Keep Maven local repository (`D:\Maven\.m2\repository`), pnpm store, and local avatar uploads (`D:/agy/data/lifeos/uploads`) on D drive. Never commit real database passwords (`application-local.yml` is gitignored).
5. **Test Before Claiming Done**: Run `mvn test` in `backend/` and `pnpm run type-check && pnpm run build` in `frontend/` after code changes.
