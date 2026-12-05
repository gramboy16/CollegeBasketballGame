# College Basketball Game

A browser game where you are the head coach of a fictional college basketball program. You set the rotation, call a game plan, recruit, and walk a season one event at a time. The React app is a static build on S3, served over HTTPS by CloudFront. The API is one Spring Boot service. The career and its historical stats are in PostgreSQL.

The game is not built yet. [docs/PLAN.md](docs/PLAN.md) is the spec: domain, simulation, architecture, and the order of work.

## Decisions already locked

- Schools, conferences, and players are original. A program is a Team.
- Your games use a possession simulator. Every other game uses a fast rating simulator.
- One Spring Boot service owns the routes and the simulation. PostgreSQL holds the career, the box scores, and the history.
- The React app and the API share a contract through OpenAPI. The browser does not run the sim.

## Once the code exists

```bash
docker compose up -d
./gradlew bootRun
pnpm dev
```

`bootRun` serves the API on port 8080. The Vite app proxies `/api` there. Deploy is a container on App Runner plus an S3 sync, described in the plan.
