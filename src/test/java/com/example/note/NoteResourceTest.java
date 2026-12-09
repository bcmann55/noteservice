package com.example.note;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class NoteResourceTest {

    private static RequestSpecification as(String team, String user) {
        return given().auth().oauth2(TestTokens.forTeam(team, user)).contentType(ContentType.JSON);
    }

    private static int createNote(String team, String title) {
        return as(team, "alice")
                .body("{\"title\":\"" + title + "\",\"content\":\"body\"}")
                .post("/notes")
                .then().statusCode(201)
                .extract().path("id");
    }

    @Test
    void fullCrudAsTeamA() {
        int id = as("team-a", "alice")
                .body("{\"title\":\"First\",\"content\":\"Hello\"}")
                .post("/notes")
                .then().statusCode(201)
                .body("id", notNullValue())
                .body("title", equalTo("First"))
                .body("createdBy", equalTo("alice"))
                .extract().path("id");

        as("team-a", "alice").get("/notes/" + id)
                .then().statusCode(200).body("content", equalTo("Hello"));

        as("team-a", "alice").get("/notes")
                .then().statusCode(200).body("id", hasItem(id));

        as("team-a", "bob")
                .body("{\"title\":\"Updated\",\"content\":\"Changed\"}")
                .put("/notes/" + id)
                .then().statusCode(200)
                .body("title", equalTo("Updated"))
                .body("content", equalTo("Changed"));

        as("team-a", "alice").delete("/notes/" + id).then().statusCode(204);
        as("team-a", "alice").get("/notes/" + id).then().statusCode(404);
    }

    @Test
    void teamBCannotAccessTeamANotes() {
        int id = createNote("team-a", "Secret");

        as("team-b", "carol").get("/notes/" + id).then().statusCode(404);
        as("team-b", "carol")
                .body("{\"title\":\"Hacked\"}")
                .put("/notes/" + id)
                .then().statusCode(404);
        as("team-b", "carol").delete("/notes/" + id).then().statusCode(404);
        as("team-b", "carol").get("/notes").then().statusCode(200).body("id", not(hasItem(id)));

        as("team-a", "alice").get("/notes/" + id)
                .then().statusCode(200).body("title", equalTo("Secret"));
    }

    @Test
    void emptyListForTeamWithoutNotes() {
        as("team-empty", "dave").get("/notes").then().statusCode(200).body("$", empty());
    }

    @Test
    void teamIsTakenFromTokenNotBody() {
        int id = as("team-a", "alice")
                .body("{\"title\":\"Mine\",\"teamId\":\"team-b\"}")
                .post("/notes")
                .then().statusCode(201).extract().path("id");

        as("team-b", "carol").get("/notes/" + id).then().statusCode(404);
    }

    @Test
    void missingTokenIsUnauthorized() {
        given().get("/notes").then().statusCode(401);
        given().contentType(ContentType.JSON).body("{\"title\":\"x\"}").post("/notes").then().statusCode(401);
    }

    @Test
    void invalidTokenIsUnauthorized() {
        given().auth().oauth2("not-a-jwt").get("/notes").then().statusCode(401);
    }

    @Test
    void tokenWithoutTeamIsForbidden() {
        given().auth().oauth2(TestTokens.withoutTeam("eve")).get("/notes").then().statusCode(403);
    }

    @Test
    void expiredTokenIsUnauthorized() {
        Instant now = Instant.now();
        String token = TestTokens.issuedAndExpiring(now.minusSeconds(600), now.minusSeconds(300));
        given().auth().oauth2(token).get("/notes").then().statusCode(401);
    }

    @Test
    void tokenOlderThanMaxAgeIsUnauthorized() {
        Instant now = Instant.now();
        String token = TestTokens.issuedAndExpiring(now.minusSeconds(7200), now.plusSeconds(3600));
        given().auth().oauth2(token).get("/notes").then().statusCode(401);
    }

    @Test
    void wrongIssuerIsUnauthorized() {
        given().auth().oauth2(TestTokens.withIssuer("https://evil.example.com")).get("/notes").then().statusCode(401);
    }

    @Test
    void wrongOrMissingAudienceIsUnauthorized() {
        given().auth().oauth2(TestTokens.withAudience("other-service")).get("/notes").then().statusCode(401);
        given().auth().oauth2(TestTokens.withAudience(null)).get("/notes").then().statusCode(401);
    }

    @Test
    void missingUserGroupIsForbidden() {
        given().auth().oauth2(TestTokens.withoutGroups()).get("/notes").then().statusCode(403);
        given().auth().oauth2(TestTokens.withGroups("guest")).get("/notes").then().statusCode(403);
    }

    @Test
    void malformedTeamClaimIsForbidden() {
        for (String team : new String[] {"team a", "a/b", "x' OR '1'='1", "t".repeat(65), "<script>"}) {
            as(team, "mallory").get("/notes").then().statusCode(403);
        }
    }

    @Test
    void oversizedBodyIsRejected() {
        as("team-a", "alice")
                .body("{\"title\":\"big\",\"content\":\"" + "x".repeat(70 * 1024) + "\"}")
                .post("/notes").then().statusCode(413);
    }

    @Test
    void malformedJsonIsBadRequestWithoutDetails() {
        as("team-a", "alice").body("{not json").post("/notes")
                .then().statusCode(400)
                .body(not(org.hamcrest.Matchers.containsString("Exception")));
    }

    @Test
    void invalidPayloadIsBadRequest() {
        as("team-a", "alice").body("{\"content\":\"no title\"}").post("/notes").then().statusCode(400);
        as("team-a", "alice").body("{\"title\":\"  \"}").post("/notes").then().statusCode(400);
        as("team-a", "alice")
                .body("{\"title\":\"" + "x".repeat(201) + "\"}")
                .post("/notes").then().statusCode(400);

        int id = createNote("team-a", "Valid");
        as("team-a", "alice").body("{\"title\":\"\"}").put("/notes/" + id).then().statusCode(400);
    }
}
