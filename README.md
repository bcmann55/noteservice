# Team Notes Service

A Quarkus REST service for team notes, stored in H2. Each team can only see and modify its own notes.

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
- Data is stored in `./data/notes` (H2 file mode). Tests use in-memory H2.

The keys in `src/test/resources` are for tests only. The demo key pair (`src/main/resources/dev-public-key.pem` and
`dev-keys/dev-private-key.pem`) lets you try the service without your own keys. **It is public in this repository, so
anyone can mint tokens with it. Never use it in production**: generate your own key pair, keep the private key with your
token issuer, and point `JWT_PUBLIC_KEY_LOCATION` at your public key.

## Setting up TeamA and TeamB

The service has no user registration. A team is simply the value of the `team` claim in the JWT. Any token signed with
the demo private key, with issuer `https://notes.example.com/issuer`, group `user` and a `team` claim is accepted.
Use the helper `tools/GenerateToken.java` (JDK 21 only, no dependencies) to create tokens for each team:

```shell script
# usage: java tools/GenerateToken.java <team> <user> [privateKeyPath] [hoursValid, default 24]
java tools/GenerateToken.java TeamA alice
java tools/GenerateToken.java TeamB bob
```

Run the service first (`./mvnw quarkus:dev`), then store the tokens in variables.

PowerShell (Windows):

```powershell
$A = java tools/GenerateToken.java TeamA alice
$B = java tools/GenerateToken.java TeamB bob
```

Bash:

```shell script
A=$(java tools/GenerateToken.java TeamA alice)
B=$(java tools/GenerateToken.java TeamB bob)
```

To add another team, generate a token with a new team name; nothing else needs configuring. Teams are fully isolated
from each other.

## Calling the API with curl

Examples use Bash variables (`$A`, `$B`). In PowerShell use `curl.exe` (not the `curl` alias) and the same variables.

```shell script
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

```shell script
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

## Commands

```shell script
./mvnw quarkus:dev   # dev mode (Windows: .\mvnw.cmd quarkus:dev)
./mvnw test          # run tests
./mvnw package       # build target/quarkus-app/quarkus-run.jar
java -jar target/quarkus-app/quarkus-run.jar
```

Dev UI is available in dev mode at <http://localhost:8080/q/dev/>. Note that dev mode recreates the schema on start.
