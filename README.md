# Team Notes Service

A Quarkus REST service for team notes, stored in H2. Each team can only see and modify its own notes.

## Design\Architecture
### The design choices I made that took the most time.
It was what security I would use. I decide to use `Authorization: Bearer <JWT>` because it has a high security level. I don't think it is as high as OIDC or mTLS but I think it works really good here for apps or services that will call this note taking service.
Next was the database. I decided to use H2 because it is a lightweight database that is easy to use and it is also embedded so it is easy to deploy. I also decided to use H2 because it is a good choice for a small service like this. But I would not use H2 for something commercial or that was in production. I would want something like oracle or postgresql for that.

### Things I would want to change or add if I had more time.
I would go back and add integration tests. I would also change the package structure. Right now everything is in one package and that would be a mess when there is more classes. I would also add more error handling and logging.

<!-- Add design and architecture comments here. -->

## Quick start

### 1. Prerequisites

- **Git** (to clone the project).
- **JDK 21** (check with `java -version`). Maven is *not* needed; the project includes the Maven wrapper
  (`mvnw` / `mvnw.cmd`).
- **curl** (included in Windows 10/11, macOS and most Linux distributions).

### 2. Get the code

The same commands work in Bash, PowerShell and Windows Command Prompt (cmd):

```shell
git clone https://github.com/bcmann55/noteservice.git
cd noteservice
```

### 3. Run the tests (optional)

| Shell                    | Command               |
|--------------------------|-----------------------|
| Bash (Linux/macOS/Git Bash) | `./mvnw test`      |
| PowerShell               | `.\mvnw.cmd test`     |
| Windows Command Prompt   | `mvnw.cmd test`       |

On Linux/macOS, if you get "permission denied", run `chmod +x mvnw` first.

### 4. Start the service

You can start it in dev mode (live reload, handy for development) or as a packaged jar.

#### Option A: dev mode

| Shell                    | Command                      |
|--------------------------|------------------------------|
| Bash                     | `./mvnw quarkus:dev`         |
| PowerShell               | `.\mvnw.cmd quarkus:dev`     |
| Windows Command Prompt   | `mvnw.cmd quarkus:dev`       |

Dev UI: <http://localhost:8080/q/dev/>. Dev mode recreates the database schema on every start, so notes are not kept
between runs. Press `q` or `Ctrl+C` to stop.

#### Option B: build and run the jar

Build (once, and again after code changes):

| Shell                    | Command                  |
|--------------------------|--------------------------|
| Bash                     | `./mvnw package`         |
| PowerShell               | `.\mvnw.cmd package`     |
| Windows Command Prompt   | `mvnw.cmd package`       |

Then run (identical in all three shells, from the project root):

```shell
java -jar target/quarkus-app/quarkus-run.jar
```

(In PowerShell and cmd you can also write `target\quarkus-app\quarkus-run.jar`.) The whole `target/quarkus-app`
directory is needed, not just the jar. The service listens on <http://localhost:8080>. Notes are stored in
`./data/notes` relative to the directory you start it from, and are kept between runs. Press `Ctrl+C` to stop.

To use another port: `java -Dquarkus.http.port=9090 -jar target/quarkus-app/quarkus-run.jar`.

### 5. Try it (about one minute)

With the service running, open a **second** terminal in the project root. Create a token for TeamA and call the API.

**Bash**

```shell
A=$(java tools/GenerateToken.java TeamA alice)
B=$(java tools/GenerateToken.java TeamB bob)

curl -i -X POST http://localhost:8080/notes \
  -H "Authorization: Bearer $A" -H "Content-Type: application/json" \
  -d '{"title":"Hello","content":"From team A"}'
curl http://localhost:8080/notes -H "Authorization: Bearer $A"   # TeamA sees its note
curl http://localhost:8080/notes -H "Authorization: Bearer $B"   # TeamB sees []
```

**PowerShell** (use `curl.exe`, not the `curl` alias; put the JSON in a file to avoid quoting problems)

```powershell
$A = java tools/GenerateToken.java TeamA alice
$B = java tools/GenerateToken.java TeamB bob

Set-Content note.json '{"title":"Hello","content":"From team A"}'
curl.exe -i -X POST http://localhost:8080/notes -H "Authorization: Bearer $A" -H "Content-Type: application/json" --data-binary "@note.json"
curl.exe http://localhost:8080/notes -H "Authorization: Bearer $A"
curl.exe http://localhost:8080/notes -H "Authorization: Bearer $B"
```

**Windows Command Prompt (cmd)** (variables use `%A%`; JSON quotes are escaped with a backslash)

```bat
for /f "delims=" %i in ('java tools/GenerateToken.java TeamA alice') do set A=%i
for /f "delims=" %i in ('java tools/GenerateToken.java TeamB bob') do set B=%i

curl -i -X POST http://localhost:8080/notes -H "Authorization: Bearer %A%" -H "Content-Type: application/json" -d "{\"title\":\"Hello\",\"content\":\"From team A\"}"
curl http://localhost:8080/notes -H "Authorization: Bearer %A%"
curl http://localhost:8080/notes -H "Authorization: Bearer %B%"
```

In a `.bat` file, double the percent signs in the `for` line (`%%i`). Tokens are valid for 1 hour.

### Troubleshooting

- **`java` not found / wrong version:** install JDK 21 and make sure `java -version` reports 21.
- **Port 8080 already in use:** stop the other process or use `-Dquarkus.http.port=9090` (jar) /
  `-Dquarkus.http.port=9090` as a Maven argument in dev mode.
- **`401`:** token missing, expired, signed with another key, or wrong issuer. **`403`:** token has no `team` claim.
- **`400` on create in PowerShell/cmd:** a quoting problem, see the shell-specific examples above.
- **Database locked:** only one instance can use `./data/notes` at a time; stop the other instance.

## API

All endpoints require `Authorization: Bearer <JWT>`. The token must be signed with the key configured below, have the
`user` group, and carry a `team` claim. The team is never read from the request body or path.

| Method | Path          | Description                    |
|--------|---------------|--------------------------------|
| POST   | `/notes`      | Create a note (`title` required, max 200; `content` max 10000) |
| GET    | `/notes`      | List the team's notes          |
| GET    | `/notes/{id}` | Get a note                     |
| PUT    | `/notes/{id}` | Update a note                  |
| DELETE | `/notes/{id}` | Delete a note                  |

- Missing/invalid token: `401`. Token without `team` claim: `403`.
- A note belonging to another team: `404`. Invalid payload: `400`.

## Configuration

- `JWT_PUBLIC_KEY_LOCATION` (default `dev-public-key.pem` on the classpath): public key used to verify tokens.
- `JWT_ISSUER` (default `https://notes.example.com/issuer`): expected token issuer.
- `JWT_AUDIENCE` (default `notes-service`): required `aud` claim.
- `JWT_MAX_TOKEN_AGE_SECONDS` (default `3600`): tokens issued longer ago than this are rejected.
- Request bodies over 64 KB are rejected (413). The `team` claim must match `[A-Za-z0-9_-]{1,64}`, otherwise 403.
- Create, update, delete and denied accesses are written to the `audit` log category (never token contents).
- Data is stored in `./data/notes` (H2 file mode). Tests use in-memory H2.

The keys in `src/test/resources` are for tests only. The demo key pair (`src/main/resources/dev-public-key.pem` and
`dev-keys/dev-private-key.pem`) lets you try the service without your own keys. **It is public in this repository, so
anyone can mint tokens with it. Never use it in production**: generate your own key pair, keep the private key with your
token issuer, and point `JWT_PUBLIC_KEY_LOCATION` at your public key.

## Setting up TeamA and TeamB

The service has no user registration. A team is simply the value of the `team` claim in the JWT. Any token signed with
the demo private key, with issuer `https://notes.example.com/issuer`, group `user` and a `team` claim is accepted.
Use the helper `tools/GenerateToken.java` (JDK 21 only, no dependencies) to create tokens for each team:

```shell
# usage: java tools/GenerateToken.java <team> <user> [privateKeyPath] [hoursValid, default 1]
java tools/GenerateToken.java TeamA alice
java tools/GenerateToken.java TeamB bob
```

Store the tokens in variables as shown in the quick start above (Bash, PowerShell or cmd). To add another team,
generate a token with a new team name; nothing else needs configuring. Teams are fully isolated from each other.

## Calling the API with curl

Examples use Bash variables (`$A`, `$B`). In PowerShell use `curl.exe` (not the `curl` alias); in cmd use `%A%` / `%B%`
and escape JSON quotes as `\"`.

```shell
# Create a note as TeamA (201, returns the note with its id)
curl -i -X POST http://localhost:8080/notes \
  -H "Authorization: Bearer $A" -H "Content-Type: application/json" \
  -d '{"title":"Hello","content":"From team A"}'

# List TeamA's notes
curl http://localhost:8080/notes -H "Authorization: Bearer $A"

# Get, update and delete note 1
curl http://localhost:8080/notes/1 -H "Authorization: Bearer $A"
curl -X PUT http://localhost:8080/notes/1 \
  -H "Authorization: Bearer $A" -H "Content-Type: application/json" \
  -d '{"title":"Hello (edited)","content":"Updated"}'
curl -i -X DELETE http://localhost:8080/notes/1 -H "Authorization: Bearer $A"   # 204
```

Team isolation (create a note as TeamA first):

```shell
curl http://localhost:8080/notes -H "Authorization: Bearer $B"            # [] - TeamB sees nothing
curl -i http://localhost:8080/notes/1 -H "Authorization: Bearer $B"       # 404 - not TeamB's note
curl -i http://localhost:8080/notes                                        # 401 - no token
```

**PowerShell quoting:** Windows PowerShell strips the double quotes from inline JSON, which gives a `400`. Put the body
in a file and send it with `--data-binary`:

```powershell
Set-Content note.json '{"title":"Hello","content":"From team A"}'
curl.exe -i -X POST http://localhost:8080/notes -H "Authorization: Bearer $A" -H "Content-Type: application/json" --data-binary "@note.json"
curl.exe http://localhost:8080/notes -H "Authorization: Bearer $A"
```

## Security: remaining recommendations (not yet implemented)

Already done: required `aud` and maximum token age, `team` claim format check, request size limit, generic error
responses, audit logging and extra security tests. The items below are still open. Numbers match the original
recommendation list.

### High priority

1. **Fail closed without a real key.** The default key is the demo `dev-public-key.pem`, whose private key is public
   on GitHub. Make the prod profile require `JWT_PUBLIC_KEY_LOCATION` and refuse to start without it; keep the demo
   key in `%dev` only.
2. **Remove the private key from git.** Delete `dev-keys/dev-private-key.pem`, add it to `.gitignore` and generate a
   local key pair on demand. The old key stays in git history, so treat it as compromised.
3. **Enforce TLS and set a database password.** Redirect HTTP to HTTPS in prod (or use a reverse proxy) and take the
   H2 password from an environment variable instead of the empty `sa` password.
4. **Finish ignoring local files.** Add `note.json` and `dev-keys/` to `.gitignore` and untrack the staged
   `target/` jar (`git rm --cached target/note-taking-service-dev.jar`).

### Medium priority

8. **Security headers and CORS.** Add `X-Content-Type-Options: nosniff`, `Cache-Control: no-store` and HSTS. Set an
   explicit CORS origin list, or leave CORS off.
9. **Lock down dev tooling.** Make sure Dev UI and the H2 console are not exposed in the packaged build, and bind to
   localhost unless a reverse proxy sits in front.

### Lower priority

13. **Dependency and secret scanning.** Add Dependabot or OWASP dependency-check, plus secret scanning.
14. **Database constraints.** Add a not-null constraint on `team_id` and an index on `(team_id, id)`. PostgreSQL with
    Flyway would be a later step.
15. **JWKS key rotation.** Verify tokens from a JWKS URL (needs an external identity provider).
16. **Non-root container.** Add a Dockerfile that runs as a non-root user.
17. **Rate limiting.** Only body size is limited today; request-rate limits need a reverse proxy or a filter.

## Command reference

```shell
./mvnw quarkus:dev   # dev mode (PowerShell: .\mvnw.cmd ...; cmd: mvnw.cmd ...)
./mvnw test          # run tests
./mvnw package       # build target/quarkus-app/quarkus-run.jar
java -jar target/quarkus-app/quarkus-run.jar
```
