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

- `JWT_PUBLIC_KEY_LOCATION` (default `publicKey.pem` on the classpath): public key used to verify tokens.
- `JWT_ISSUER` (default `https://notes.example.com/issuer`): expected token issuer.
- Data is stored in `./data/notes` (H2 file mode). Tests use in-memory H2.

The keys in `src/test/resources` are for tests only and must never be used in production. Tokens are issued by an
external system.

## Commands

```shell script
./mvnw quarkus:dev   # dev mode (Windows: .\mvnw.cmd quarkus:dev)
./mvnw test          # run tests
./mvnw package       # build target/quarkus-app/quarkus-run.jar
java -jar target/quarkus-app/quarkus-run.jar
```

Dev UI is available in dev mode at <http://localhost:8080/q/dev/>. Note that dev mode recreates the schema on start.
