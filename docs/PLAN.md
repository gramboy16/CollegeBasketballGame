# College Basketball Game — build plan

A single-player college basketball head-coach game. The browser is a React app on S3 and CloudFront. The season runs in one Spring Boot service. The career and its history live in PostgreSQL.

Working title in the game: **The Program**. The repository is CollegeBasketballGame.

## What the player does

You take a head-coaching job at a fictional program. The clock is the season day. Sim walks it forward by a day, a week, a month, the rest of the year, or to the next game.

1. **Prep.** Set the rotation and the team's game plan. The rotation is the depth chart. On Mondays, spend recruiting actions. Prep is not its own event.
2. **Game day.** Tip off. You get a box score and a short list of highlights.
3. **The rest of that night.** Other games on the same date are resolved, and the standings move.
4. **Tournaments.** Conference tournament, then a 64-team national bracket.
5. **Offseason.** Seniors leave, a few underclassmen turn pro, the portal opens, your class signs, returning players develop, and job offers arrive.

The first schools file is one conference of ten teams. The national map comes later, in the same save format.

### Lakes Conference seed

These ten schools ship in `schools/lakes.json`. A new career copies the conference of the school you take. Each copied team keeps that school's id, plus the name and opening prestige from the file at that moment. A later edit to the file, including a file a user uploads, applies to the next career. The budget, strength, game plan, and results belong to the save.

| Team | Prestige |
| --- | --- |
| Lakehaven State | 5 |
| Red Clay | 3 |
| Iron Range Tech | 2 |
| St. Brigid | 6 |
| Miller County | 3 |
| North Glass | 4 |
| Port Ada | 2 |
| Calumet College | 4 |
| Whiteoak | 3 |
| Hearth University | 5 |

Prestige runs from 1 to 7. The player can start at any of the ten. The other nine are coached by the computer. Roster quality follows prestige: initial ratings center on `58 + prestige * 4`, spread 8, clamped to 40–86, so the opening world has no finished pros.

Each roster has 13 players: 3 seniors, 4 juniors, 3 sophomores, 3 freshmen. Names come from a first-and-last corpus written for this game, chosen by a seed. Every team, conference, and player name is original. Hometowns are real US cities. The same seed draws a state by high-school talent weight, then a city in that state.

## Locked decisions

| Topic | Choice |
| --- | --- |
| Career | One human coach. The server owns the save. |
| Match engine | Possession sim for the user's game. Rating sim for every other game. |
| API | One Spring Boot service on Java 21. Routes under `/api`. |
| Data | Aurora PostgreSQL through JDBC. History and the career are rows. DynamoDB waits for a feature that needs it. |
| Front end | Vite + React + TypeScript. Private S3 bucket, CloudFront in front, `/api/*` on the same distribution. |
| Auth | Cognito user pool, hosted UI, PKCE, public app client. Spring Security validates the JWT. |
| Infra | AWS CDK in TypeScript. Stages `dev` and `prod`. Region `us-east-1`. |
| Copy | Highlight lines are templates filled from the event list. |
| Tuning | Every magic number lives in `com.program.sim.Balance`. |

Region is `us-east-1` so a later CloudFront certificate, the API, and the database sit in one region. CloudFront edges serve the app close to the player. A turn-based click can tolerate the API round trip.

Numbers in this document are the initial contents of `Balance`. They are meant to be tuned there, in one class.

## Domain

A **Team** is the program. Lakehaven State is a team. There is no separate School type. A **Career** is the save. A **Coach** is the person. A **Job** is that coach's employment at one team, so a later offer can move them without rewriting history.

```mermaid
flowchart TD
  user[User]
  career[Career]
  coach[Coach]
  job[Job]
  team[Team]
  conference[Conference]
  season[Season]
  player[Player]
  game[Game]
  stats[PlayerGameStats]
  prospect[Prospect]
  event[CalendarEvent]
  user --> career
  career --> coach
  career --> season
  coach --> job
  job --> team
  team --> conference
  season --> game
  season --> event
  game --> stats
  player --> stats
  team --> player
  season --> prospect
```

Every game entity is scoped by `careerId`. Identifiers are UUIDs generated in Java. JPA maps these types. A service loads a season, a roster, or a game. It does not load the whole career as one object.

### Entities

**User.** Cognito `sub`, display name.

**Career.** The save. Owner, current season, optimistic `version`.

**Coach.** Name, permanent focus, and reputation. Reputation survives a job change and is what later offers look at. Focus is `RECRUITER`, `TACTICIAN`, or `DEVELOPER`.

**Job.** Coach, team, start season, end season, and `security`. Security starts at 70. The job with no end season is the current one. Expectations and firing apply to the job, not to the coach's whole life.

**Conference.** Name, belonging to one career. The Lakes Conference is copied from the schools file.

**Team.** Program id, name, conference, prestige from 1 to 7, NIL budget, a strength rating used by the fast engine, whether the user controls it, and the game plan. The program id is the stable key from the schools file. The name and opening prestige are copied onto the team when the career starts, so a later change to the file leaves this save alone. The plan is pace, shot profile, and defense. It belongs to the team and stays there until someone changes it. Wins and losses are derived from games. Computer teams do not store a 13-player roster. Their strength rating is enough until the user plays them, and their plan starts balanced.

**Season.** Year, the opening date, the day the coach is on, phase, and the user's team for that year. The season opens on the first Tuesday of November. Phase is `PRESEASON`, `REGULAR`, `CONFERENCE_TOURNAMENT`, `NATIONAL_TOURNAMENT`, or `OFFSEASON`. The team is stored on the season because a coach can change jobs between years.

**Player.** Name, position, class year, hometown, state, height, weight, wingspan, recruiting rank, ratings, current team, morale, assigned minutes, and origin. Position is `PG`, `SG`, `SF`, `PF`, or `C`. Class year is `FRESHMAN`, `SOPHOMORE`, `JUNIOR`, or `SENIOR`. Hometown is a real US city. State is the two-letter code. The state is drawn by high-school talent weight, then a city in that state, so listing more cities does not make a state produce more players. Height, weight, and wingspan are inches and pounds. The position sets that range: guards are shorter than centers. Wingspan is the height plus a small offset. Recruiting rank is empty when the player is outside the ranked range. A lower number is a higher rank. Prestige makes a rank more likely, and so does a hometown in a heavy talent state. A player from a state below the baseline is usually unranked, and a top rank from one of those states is rare. Origin is `INITIAL`, `RECRUIT`, or `PORTAL`. Current team is empty after a player leaves, and a departure reason records graduated, turned pro, or entered the portal. Past box scores stay attached to the player.

**Game.** Season, day index, home team, away team, scores, whether it counts in the standings, whether the user coached it, which engine ran it, the seed, and highlights. Engine is `POSSESSION` or `RATING`. Scores are empty until the game is played. The game plan is read from each team.

**PlayerGameStats.** One box line per player per user-coached game: minutes, points, rebounds, assists, steals, blocks, turnovers, and made and attempted field goals, threes, and free throws. Career leaders are a sum of these rows. Opponent names in a recap are generated from team id plus game id and stored as JSON on the game. They are not stat rows, so leaders only include players who have been on the user's roster.

**Prospect.** A player who is not on a roster yet. Ratings stay hidden until scouted. Also interest, pitch preferences, scholarship state, and season. A commit creates a Player and spends one of 13 scholarships.

**CalendarEvent.** The ordered clock for a season. Kind is `GAME`, `SLATE`, `TOURNAMENT`, or `OFFSEASON`. Status is `PENDING` or `DONE`. A game event points at its Game. The schedule writes `GAME` when the user plays that day and `SLATE` when anyone else plays. It does not write a prep event, and an off day has no event.

### Value objects

**Ratings.** Finishing, midrange, three, playmaking, handle, rebound, perimeter defense, interior defense, stamina, IQ, and potential. Overall is computed when a screen needs it. It is not stored.

**GamePlan.** Pace `SLOW`, `NEUTRAL`, or `FAST`. Shot profile `RIM`, `BALANCED`, or `THREE`. Defense `DROP` or `PRESSURE`.

**Record.** Wins and losses, derived from games that count.

### Read models

These are query results, not tables.

- **Standing** — a team's wins, losses, and place in a conference for a season.
- **LeaderLine** — a player and a summed stat line for a season or a career.
- **RecruitingRank** — prospects for a season, ordered by interest.

**Command** is an infrastructure row: the idempotency key and the stored response. It is not a game concept. Unique on `(careerId, idempotencyKey)`.

### How the pieces relate

A User has one current Career. The Career has one Coach and many Seasons. The Coach has many Jobs. Each Job is at one Team. Each Team is in one Conference. A Season has many Games and CalendarEvents, and a recruiting class of Prospects. A Game has many PlayerGameStats. A Player has many PlayerGameStats across seasons, and at most one current Team.

## How a season is structured

The schedule generator builds the event list when the season starts. Prep is not an event. One sim command walks from the current day through a target day and bumps the career version once. The spans are a day, a week, a month, the rest of the year, and the next game.

| Event | Player | Server |
| --- | --- | --- |
| Game | Tip off. | Possession sim. Stores the box score, the seed, and highlights. Updates the record. |
| Slate | Included when the clock moves through that night | Possession engine for every other game that night, after the user's game. Stores a box line for both teams. Updates standings. |
| Conference tournament | Same as a game, if the team is alive | Single elimination. Top two of ten get a bye. |
| National tournament | Same as a game | 64 teams. Conference champions auto-bid. The rest fill by a rating built from win percentage and opponent win percentage. Four regions. The First Four is left out so the bracket is a clean 64. |
| Offseason step | Portal, class, job offer | Departures, development, new event list for the next year. |

Slice 2 uses the Lakes Conference plus eight non-conference opponents that exist only as team rows. A full season for one team is 1 exhibition (does not count), 8 non-conference games, and 18 conference games (home and home). The season opens on the first Tuesday of November of its year. Day index is the number of days after opening day. Games in a round are spread across the week, and the user's games prefer Tuesday and Saturday. The exhibition shares opening day.

### Coaching levers

The coach sets the rotation as a matrix. Regulation is 20 segments of 2 minutes, and each segment is five players. A full matrix is 200 minutes, and a player can be checked into at most 40. Overtime is one lineup of five, used for each 5-minute extra period when regulation ends tied, up to four overtimes. Garbage is one lineup of five, used once a team leads or trails by 20 or more inside the last 8 minutes. The user's possessions use only the five on the floor. The opponent still uses a minutes-weighted rotation. The order of those five is the floor position for that block, from point guard through center. Shot share among the five still uses listed position. The roster minute column is the regulation plan. The box score is the minutes actually on the floor.

Stamina maps to a comfort threshold: `20 + stamina / 5` minutes. At stamina 50 that is 30 minutes. At 80 it is 36. Assigned minutes above the threshold scale effectiveness down, linearly, to 0.85 at eight minutes over.

The game plan belongs to the team. It stays in place until it is changed. Pace and shot diet are sliders from 1 to 10. Defense is pressure or drop.

Pace 1 uses a 0.90 factor, pace 5 is 1.00, and pace 10 is 1.12. Values between those anchors sit on a straight line. Both teams share the average, so a game has one tempo.

Shot diet sets the rim, midrange, and three weights before the roster pulls on them. Diet 1 is 0.62 / 0.18 / 0.20. Diet 5 is 0.42 / 0.22 / 0.36. Diet 10 is 0.28 / 0.12 / 0.60. The weights run in a straight line from 1 to 5 and from 5 to 10, and midrange peaks at 5.

The sim blends 70% of the plan with 30% of what the roster is good at. A diet of threes on a roster that cannot shoot still hoists more threes, and it misses them. That is the coaching trade.

Defense `PRESSURE` raises turnovers and free throws. `DROP` lowers both.

Chemistry is a smaller two-way boost for players who have been together. Years in the program come from the class year: freshman 1, sophomore 2, junior 3, senior 4. Two players overlap by the shorter year. A recruit or a portal arrival counts as 1 year, even when the class year says senior, and starts with no shared minutes. Minutes shared on the floor this season are the second signal, stored per pair, and the two signals add together. The five on a scripted segment use that group's number. A team without a floor plan, including both teams in a slate game, uses one number weighted by planned minutes. Low chemistry adds nothing. High chemistry lifts make chance a little and trims turnovers a little, and it raises the five's perimeter and interior defense before the shot contest so the opponent makes fewer shots, with a small bump to steal chance. The cap on each end stays below the talent gap, so five seniors do not beat five more talented freshmen on chemistry alone. The selected rotation block shows that five's chemistry.

### Coach identity

Chosen at career start, permanent:

| Focus | Effect |
| --- | --- |
| Recruiter | 6 recruiting actions on a Monday instead of 5 |
| Tactician | Plan weights count 85% instead of 70% |
| Developer | Offseason skill gains use a higher cap |

### Expectations and the job

| Prestige | A year that meets the job |
| --- | --- |
| 1–2 | A handful of wins |
| 3–4 | Around .500 and a conference-tournament spot |
| 5–6 | In the conference race |
| 7 | A national seed |

Job security starts at 70. It moves at season end: a bad miss drops it hard, meeting the job nudges it up, a national title jumps it and opens offers from higher-prestige teams. The exact deltas live in `Balance`. Security at 0 ends the job and opens the offer screen. That screen arrives in slice 5. Earlier slices track the number and keep the coach employed.

## Simulation

Two engines share the domain types and a seeded RNG. The seed is stored on the game before any roll, so a retry replays the stored result.

`com.program.sim` does not import Spring or AWS. JUnit covers it.

### Possession engine (the user's game)

Team skill for a category is the minutes-weighted average of the rotation.

- Total possessions = `round(68 * sharedPaceFactor)`. Home team takes the first. Teams alternate. The home team also gets the 3.5 home-court margin on the shot, split evenly between its own shot and the opponent's.
- Turnover check uses ball handling, defensive pressure, and pace.
- Otherwise a shot zone is drawn from the blended weights. The shooter is drawn from usage (minutes times a role weight). Defense is the opponent's team defense rating for that zone. A later slice can match up individual defenders. Zone make-rates differ: rim is the easiest, midrange the hardest, threes in between. Base rates live in `Balance`.
- A miss gets one offensive-rebound chance, then a second shot, then a dead ball.
- Free throws are a per-possession rate, higher under pressure defense. There is no foul counter and no bonus in the first version. Points in the box score are the sum of the made shots, so the totals always match the events.

Highlights, at most 12 lines, chosen from the event list: an unanswered run of 8 or more, a player scoring 8 in a short span, a lead change in the last minute. The strings are templates. The seed fully determines them.

Computer teams do not get a possession box score. When the user plays them, this engine runs and the fast engine does not.

### Rating engine (everyone else)

Home margin starts at `homeRating - awayRating + 3.5`.

`p(home wins) = 1 / (1 + 10 ^ (-margin / 40))`.

The winner is sampled from `p`. Both scores are drawn around a mean of 72 with a spread of 8, then ordered so the sampled winner has the higher score. Scores clamp to 48–105. Standings update. Individual computer-player stats are not stored.

### Recruiting

Monday action points: 5, or 6 for a recruiter.

| Action | Cost | Result |
| --- | --- | --- |
| Scout | 1 | Reveals a rating band on a prospect |
| Contact | 1 | Small interest gain if the pitch matches the prospect |
| Scholarship offer | 1 | Larger interest gain. A commit spends one of 13 scholarships. |
| Official visit | 2 | One visit that week. Largest interest gain. |

Pitches are playing time, NIL, prestige, and system fit. Each prospect has a preference. NIL is a budget that comes with the team's prestige. Spending it on one prospect spends it for the cycle.

A 14th scholarship is refused by the server.

### Offseason

- Seniors leave.
- An underclassman with a high overall can turn pro. The probability table is in `Balance`. Freshmen almost never leave in year one.
- Portal: a generated list of about 15 players. The same action economy applies for one portal week.
- Development: each returning player gains a few points in skills they used, scaled by potential, minutes, and the developer focus.
- A new schedule and a new event list are written for the next season.

Redshirts, a full staff, and boosters are later features. The first offseason is the list above.

## AWS architecture

```mermaid
flowchart LR
  browser[React SPA]
  cf[CloudFront]
  s3[S3 private bucket]
  cog[Cognito user pool]
  app[App Runner Spring Boot]
  pg[Aurora PostgreSQL]
  browser --> cf
  browser --> cog
  cf --> s3
  cf --> app
  app --> pg
```

The browser has one origin: the CloudFront domain.

- Default behavior serves the SPA from S3 through Origin Access Control. The bucket blocks public access.
- Behavior `/api/*` forwards to the App Runner service.
- Cognito hosted UI lives on the Cognito domain. The SPA uses authorization code with PKCE. The app client has no secret.
- Spring Security is an OAuth2 resource server. It checks the Cognito JWT on every route except `GET /api/health`. The service reads `sub` from the token. A career id in the URL is loaded and checked against that `sub`.

The service is one container. App Runner runs it and connects into the VPC where Aurora sits, so JDBC works. A warm JVM is why this is not a Lambda. Minimum capacity is one small instance. An idle week costs that instance plus Aurora storage.

Aurora is PostgreSQL 16, Serverless, minimum 0 ACU, in private subnets. Idle capacity pauses and is not billed. A request after a pause wakes the cluster, usually about 15 seconds, and longer if it has slept more than a day. The JDBC connection timeout covers that wake-up. If the database is resuming, the API responds `503` with code `database_waking` and the client retries. Dev and prod both start at 0 ACU. If that wake-up feels slow in real play, raise the minimum above zero and raise the budget alarm with it.

Flyway migrations live in `services/api/src/main/resources/db/migration`. They run as a release step before the new version takes traffic. springdoc publishes the OpenAPI document. The React app generates its client from that document.

The image is built in CI and pushed to ECR. CDK deploys the App Runner service, the cluster, the bucket, and CloudFront. CDK stays TypeScript.

CloudFront cache: hashed files for one year, `index.html` with no cache. Deploy syncs the Vite build to the bucket and invalidates `index.html` only.

Stages `dev` and `prod` are the same stack with a stage context. The prod cluster has removal policy RETAIN and backups. The dev cluster can be destroyed. An AWS Budget alarm is part of the stack, default $25 a month, pointed at an email, and easy to change. Prod waits until a season is fun and a save should survive a schema experiment.

Custom DNS is optional. The CloudFront domain is enough to play. Route 53 waits until someone wants a real hostname.

### Local play, before the account exists

Postgres 16 runs in Docker Compose. `./gradlew bootRun` uses the `local` profile and listens on port 8080. That profile accepts the header `X-Dev-User: local`. The `prod` profile does not register that filter, and a test proves it.

Vite proxies `/api` to 8080. The client always calls `/api/...`.

### Repository

```
apps/web       Vite, React, React Router, TanStack Query, Tailwind, shadcn/ui
services/api   Spring Boot. One package per domain, plus sim and web.
infra          CDK stack
```

Java 21. Gradle. JUnit 5 for the sim. Spring tests use Testcontainers with Postgres. pnpm runs the web app.

The web app generates types from the OpenAPI document. It does not contain the sim. Results are server-authoritative.

Inside `services/api`:

- `com.program.sim` — the engines, `Balance`, ratings, and the game plan. No Spring.
- `com.program.user` — the account.
- `com.program.career` — the save, who owns it, opening a career, and the career summary. The summary is the payload behind the Office screen: record, job security, opening date, current day, next event, and last result.
- `com.program.coach` — the coach and the permanent focus. A handler is the only class that reads or writes an entity's table. `CareerCreator` and `SeasonInstantiator` call handlers.
- `com.program.job` — employment at one team.
- `com.program.conference` — a conference inside one career.
- `com.program.schools` — the schools file. `SchoolReader` reads the shipped file and a user's file into the same list of schools. A career copies one conference from that list when it starts.
- `com.program.team` — the program inside a career, its roster, assigned minutes, and game plan.
- `com.program.season` — one year of a career.
- `com.program.player` — a player, class year, the name list, the places file, the opening roster, and the mapping into a sim lineup.
- `com.program.game` — games and the possession result.
- `com.program.event` — the calendar. `CalendarAdvancer` lives here.
- `com.program.command` — idempotency. Not a game concept.
- `com.program.web` — security, the exception handler, and health. A controller lives in the package of the entity it changes.

### Client screens, in the order they appear

The career layout keeps the coach, the current date, the record, and the next event on screen. Tabs swap the body. The date stays in the header on every career page.

1. Sign in. That creates the account.
2. Career home: the current career, or a button to create one.
3. New career: name, focus, team.
4. Office: record, job security, last result. `GET /api/careers/:id`
5. Team: Roster, Rotation, and Strategy. The roster is a read-only sheet with Bio, Ratings, and Stats views. Clicking a column sorts that view. Stats are per game for the current season's counting games. Exhibition is excluded. Assigned minutes are shown, not edited. `GET /api/careers/:id/roster`
6. Season: Standings, Leaders, Scores, and later an AP poll. `GET /api/careers/:id/standings`. `GET /api/careers/:id/leaders?stat=pts`
7. Calendar: the clock, with sim day, week, month, year, and next game. The month shows the coach's own games. Opening a day lists every game that day. That list filters to ranked games, or to a conference. Until the poll exists, the top ten teams by counting-game record are ranked. `GET /api/careers/:id/schedule`
8. Teams: the other programs.
9. Recruiting board. `GET /api/careers/:id/recruiting`
10. Bracket (slice 5).
11. Career history (slice 6).

Empty, loading, and error states are part of each screen. The header explains the next event in a sentence. Leaders and standings explain an empty season before any game counts. TanStack Query keeps a tab the coach already opened, and a successful sim marks those queries stale.

## Save model

PostgreSQL is the source of truth. Tables follow the domain.

| Table | Holds |
| --- | --- |
| `users` | Cognito sub, display name |
| `careers` | Owner, current season, optimistic `version` |
| `coaches` | Name, focus, reputation |
| `jobs` | Coach, team, start season, end season, security |
| `conferences` | Name, per career |
| `teams` | Program id, name, prestige, NIL budget, strength rating, user-controlled flag |
| `seasons` | Year, opening date, current day, phase, the user's team that year |
| `players` | Identity, hometown and state, size, recruiting rank, ratings columns, class year, current team, minutes, `chart_position`, `chart_string`, morale, origin |
| `games` | Schedule and final score, seed, engine, plan, highlights, whether it counts |
| `player_game_stats` | One box line per player per user-coached game |
| `events` | Ordered calendar |
| `prospects` | Interest, pitch preferences, scholarship state, hidden ratings |
| `commands` | Idempotency key and the stored response |

### Queries this schema is for

- Career scoring and shooting: `SUM` over `player_game_stats` joined to `games`.
- A player's game log, ordered by season day.
- Program record by season, from `games`.
- Head-to-head against one team.
- Conference standings for a season, grouped from `games`.
- A recruiting class: prospects who committed in a given season, ordered by interest for the recruiting tab.

Indexes: `games (career_id, season_id, day_index)`, `player_game_stats (player_id)`, `players (career_id, team_id)`, `events (season_id, seq)`.

### A sim transaction

`CalendarAdvancer` runs inside one `CommandRunner.once` transaction. The command name is `sim`.

1. Insert the `commands` row. A unique conflict means this key already ran; return the stored office.
2. `UPDATE careers SET version = version + 1 WHERE id = ? AND version = ?`. Zero rows is a 409. This happens once for the whole span, not once per day.
3. Walk each day from the current day through the target, inclusive. Pending events on that day resolve in order: prep (old saves only; the event is marked done), then the user's game, then the slate. The season's current day then becomes the next day.

A second click with the same `Idempotency-Key` returns the stored office and does not play again. A stale version asks the client to refetch.

Today is `season.currentDay`. The calendar date is `opensOn` plus that many days.

- **DAY.** The target is today. An off day still moves the current day forward by one.
- **WEEK.** The target is today plus six, seven days including today. The current day ends seven days ahead.
- **MONTH.** The target is the last calendar day of the month that contains today, including today. The current day ends on the first day of the next month.
- **YEAR.** The target is the last day index that has a game or an event this season. If nothing is left, the current day stays where it is. After that last day is played, the current day moves one past it.
- **NEXT_GAME.** Find the user's next unplayed game on or after today. Resolve every day before that day, leave the current day on the game's day, and do not play that day's events. If today is already that day, or the user has no upcoming game, the calendar does not move.

The user's game is played before the rest of that night.

Ownership is `careers.user_id = sub` from the JWT. Another account gets 404.

## Where DynamoDB fits

The career, the box scores, and the history stay in Postgres. DynamoDB earns a table when the write is a single hot key, a TTL, or a race between two people. A single-player season has none of those.

Add a table when one of these features ships:

| Feature | What DynamoDB holds | Why that shape |
| --- | --- | --- |
| Live watch | WebSocket connection id to career id, with a TTL | Connections are short-lived and looked up by connection id. The possession log being watched still lives in Postgres or S3. |
| Shared recruiting world | The current commit lock on a prospect | A conditional write so two coaches cannot sign the same player. The signing is then inserted in Postgres, which remains the history. |
| A public leaderboard that is read constantly | Coach id, sorted by reputation | A Postgres `ORDER BY` on coaches is the first version. DynamoDB replaces it only if that read is actually hot. |

Idempotency, the version lock, standings, archives, and the office query stay in Postgres. Balance numbers stay in `Balance`. Tuning those without a deploy would be AWS AppConfig, not a database. A long possession log, if we keep one, goes to S3 with a key on `games`. The seed can already rebuild a game.

## API

All routes are under `/api`. Mutations require `Idempotency-Key`.

| Method | Path | When |
| --- | --- | --- |
| GET | `/api/health` | Slice 0. No auth. |
| POST | `/api/careers` | Create coach, team, roster, schedule. |
| GET | `/api/careers/current` | The caller's career, or an empty state. |
| GET | `/api/careers/:id` | Office payload. 404 if the `sub` does not own it. |
| GET | `/api/careers/:id/roster` | Team roster, including each player's chart position and string. |
| GET | `/api/careers/:id/standings` | Season standings. |
| GET | `/api/careers/:id/schedule` | Every game, played or not. Includes each team's conference and rank. |
| GET | `/api/careers/:id/leaders` | Season leaders. `stat` selects the order. Each row is the full counting line. |
| GET | `/api/careers/:id/recruiting` | Recruiting board, ordered by interest. |
| GET | `/api/careers/:id/rotation-matrix` | Regulation segments, overtime lineup, and garbage lineup. |
| PUT | `/api/careers/:id/rotation-matrix` | Rotation save. Each segment is five players. Minutes are derived from the regulation checks. |
| PUT | `/api/careers/:id/rotation` | Still exists. Rejected unless the minutes sum to 200. The product editor is the depth chart. |
| PUT | `/api/careers/:id/game-plan` | Plan for the next game. |
| POST | `/api/careers/:id/sim` | Advance the clock. Body is `version` and a span: `DAY`, `WEEK`, `MONTH`, `YEAR`, or `NEXT_GAME`. |
| POST | `/api/careers/:id/recruiting` | One recruiting or portal action. |

The five spans are the clock. The client cannot simulate an old game a second time. Next game stops before tip-off.

The office payload is a view the service assembles from a few queries. It includes the season's opening date and the current day. The client writes back `id` and `version`.

## Build order

Each slice ends when its test is true. Later slices sit on the same tables.

### 0 — Foundation

CDK stack: Cognito, App Runner, Aurora PostgreSQL Serverless at 0 ACU, private S3, CloudFront, budget alarm. React shell with sign-in. `GET /api/health` behind the distribution.

Done when a deployed URL loads, a signed-in browser can call health, and the bucket blocks public access.

### 1 — Exhibition

Domain types, seeded RNG, possession engine, Lakes Conference generator, create-career, get-career, one exhibition through sim.

Done when a refresh shows the same box score, and the JUnit seed test matches that score.

### 2 — Season

Full event list, possession engine for every game including the slate, standings, sim across a year. The eight opponents live in the schools file and are not on the new-career list. Every team is stocked at career start.

Done when a conference season can be finished from the UI and the win total matches the stored games.

### 3 — Coaching levers

Rotation and game plan feed the possession engine.

Done when a test over a fixed seed range shows the three-point plan producing more threes than the rim plan for the same roster, and minutes over the stamina line lowering that player's output.

### 4 — Recruiting and the portal

Board, Monday points, commits, departures, portal week, development. Second season.

Done when a 14th scholarship is rejected, and a second season opens with a roster that those actions produced.

### 5 — The country

About 120 teams across enough conferences to fill a 64-team bracket, a simple poll, conference tournaments, the national bracket, job offers.

Done when a title game can be played and an offer from a higher-prestige team can be accepted into the same career.

### 6 — Presentation

Template headlines, career history, mobile layout, empty and error states on every screen.

Done when someone who did not write the game can finish a season from the office screen alone.

### Tests that stay on every slice

- One seed always yields the same box score.
- Across seeds 1–200, a team 15 rating points better wins at least 150 neutral-site games.
- Two sims with one idempotency key create one game.
- A different `sub` gets 404 for a career it does not own.
- Minutes that do not sum to 200 are rejected.

Sim tests are plain JUnit. Handler tests use Testcontainers with Postgres. Local play uses Docker Postgres.

### Deploy path

GitHub Actions with OIDC, no long-lived AWS keys.

- Pull request: Java tests, web typecheck, `cdk synth`.
- Main branch: deploy `dev`, run Flyway, sync the web build, invalidate `index.html`.
- Prod: a workflow dispatch.

Until that pipeline exists, a deploy script from a developer machine does the same deploy.

## Security and cost

- The bucket is private. CloudFront uses Origin Access Control.
- The app and the API share a host, so the browser does not need a wide-open CORS policy.
- Bean validation checks every command body.
- The App Runner instance role can connect to this cluster and read this one secret.
- A coach clicks. The service does not stream.
- Logs are JSON with `careerId`, command name, and duration. A CloudWatch alarm fires on service errors.
- Aurora pauses at 0 ACU. The standing compute cost is the one App Runner instance. Storage and the hours the cluster is awake are the database bill.

## Left for a later version

These fit the same architecture when the season loop is already fun:

- Redshirts.
- Individual defensive matchups.
- A coaching staff beyond the single focus choice.
- Full possession logs in S3, keyed from the game row. The seed already makes a rebuild possible.
- A paced live watch of a game. That is the first feature that wants a DynamoDB connection table.
- A shared recruiting world, where DynamoDB holds the commit lock and Postgres keeps the signing.
- A real domain name.
- A visual overhaul of the screens. The current style is a placeholder. It comes after the main game components, and it is separate from slice 6.
- Template headlines with more variety, still deterministic.

## First implementation step

Write `com.program.sim` first: `Balance`, the RNG, the Lakes Conference generator, and the possession engine, with the seed test and the rating-gap test. Wrap it in `CareerService` and the Flyway schema. Play an exhibition in the browser against local Postgres. Then deploy the CDK stack.

The AWS account is required for slice 0's deployed URL. It is not required to see a box score.
