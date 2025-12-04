package com.tricketteh.aqatestnordcodes;

import com.github.tomakehurst.wiremock.WireMockServer;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;

import java.io.IOException;
import java.time.Duration;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.*;

class AqaTestNordcodesApplicationTests {

    private WireMockServer wireMock;
    private Process appProcess;

    private static final String SECRET = "qazWSXedc";
    private static final int WIREMOCK_PORT = 8888;
    private static final String MOCK_BASE = "http://localhost:" + WIREMOCK_PORT + "/";
    private static final String SUT_BASE = "http://localhost:8080";
    private static final String ENDPOINT = SUT_BASE + "/endpoint";
    private static final String JAR_NAME = "internal-0.0.1-SNAPSHOT.jar";

    @BeforeAll
    void setup() throws Exception {
        wireMock = new WireMockServer(WIREMOCK_PORT);
        wireMock.start();
        configureFor("localhost", WIREMOCK_PORT);

        ProcessBuilder pb = new ProcessBuilder(
                "java", "-jar",
                "-Dsecret=" + SECRET,
                "-Dmock=" + MOCK_BASE,
                JAR_NAME
        );
        pb.redirectErrorStream(true);
        appProcess = pb.start();

        TestUtils.streamToStdout(appProcess.getInputStream(), "APP");

        boolean ready = TestUtils.waitForHttp(SUT_BASE, Duration.ofSeconds(30));
        if (!ready) {
            if (appProcess.isAlive()) appProcess.destroy();
            fail("SUT did not start within timeout");
        }

        RestAssured.useRelaxedHTTPSValidation();
    }

    @AfterAll
    void teardown() {
        if (appProcess != null && appProcess.isAlive()) appProcess.destroy();
        if (wireMock != null && wireMock.isRunning()) wireMock.stop();
    }

    @BeforeEach
    void beforeEach() {
        wireMock.resetAll();
    }

    @Test
    void loginSuccessStoresToken() {
        String token = TestUtils.genValidToken();

        stubFor(post(urlEqualTo("/auth"))
                .withRequestBody(containing("token=" + token))
                .willReturn(aResponse().withStatus(200)));

        Response r = RestAssured.given()
                .header("X-Api-Key", SECRET)
                .contentType("application/x-www-form-urlencoded")
                .accept("application/json")
                .body("token=" + token + "&action=LOGIN")
                .post(ENDPOINT)
                .andReturn();

        assertEquals(200, r.statusCode());
        assertEquals("OK", r.jsonPath().getString("result"));
    }

    @Test
    void actionWithoutLoginReturnsError() {
        String token = TestUtils.genValidToken();

        stubFor(post(urlEqualTo("/doAction"))
                .withRequestBody(containing("token=" + token))
                .willReturn(aResponse().withStatus(200)));

        Response r = RestAssured.given()
                .header("X-Api-Key", SECRET)
                .contentType("application/x-www-form-urlencoded")
                .accept("application/json")
                .body("token=" + token + "&action=ACTION")
                .post(ENDPOINT)
                .andReturn();

        assertEquals(200, r.statusCode());
        assertEquals("ERROR", r.jsonPath().getString("result"));
    }

    @Test
    void actionAfterSuccessfulLogin() {
        String token = TestUtils.genValidToken();

        stubFor(post(urlEqualTo("/auth"))
                .withRequestBody(containing("token=" + token))
                .willReturn(aResponse().withStatus(200)));

        stubFor(post(urlEqualTo("/doAction"))
                .withRequestBody(containing("token=" + token))
                .willReturn(aResponse().withStatus(200)));

        Response login = RestAssured.given()
                .header("X-Api-Key", SECRET)
                .contentType("application/x-www-form-urlencoded")
                .accept("application/json")
                .body("token=" + token + "&action=LOGIN")
                .post(ENDPOINT)
                .andReturn();
        assertEquals("OK", login.jsonPath().getString("result"));

        Response action = RestAssured.given()
                .header("X-Api-Key", SECRET)
                .contentType("application/x-www-form-urlencoded")
                .accept("application/json")
                .body("token=" + token + "&action=ACTION")
                .post(ENDPOINT)
                .andReturn();
        assertEquals("OK", action.jsonPath().getString("result"));
    }

    @Test
    void logoutRemovesToken() {
        String token = TestUtils.genValidToken();

        stubFor(post(urlEqualTo("/auth"))
                .withRequestBody(containing("token=" + token))
                .willReturn(aResponse().withStatus(200)));

        stubFor(post(urlEqualTo("/doAction"))
                .withRequestBody(containing("token=" + token))
                .willReturn(aResponse().withStatus(200)));

        Response login = RestAssured.given()
                .header("X-Api-Key", SECRET)
                .contentType("application/x-www-form-urlencoded")
                .accept("application/json")
                .body("token=" + token + "&action=LOGIN")
                .post(ENDPOINT)
                .andReturn();
        assertEquals("OK", login.jsonPath().getString("result"));

        Response logout = RestAssured.given()
                .header("X-Api-Key", SECRET)
                .contentType("application/x-www-form-urlencoded")
                .accept("application/json")
                .body("token=" + token + "&action=LOGOUT")
                .post(ENDPOINT)
                .andReturn();
        assertEquals("OK", logout.jsonPath().getString("result"));

        Response action = RestAssured.given()
                .header("X-Api-Key", SECRET)
                .contentType("application/x-www-form-urlencoded")
                .accept("application/json")
                .body("token=" + token + "&action=ACTION")
                .post(ENDPOINT)
                .andReturn();
        assertEquals("ERROR", action.jsonPath().getString("result"));
    }

    @Test
    void invalidTokenFormatReturnsError() {
        String badToken = "short_token_123";

        Response r = RestAssured.given()
                .header("X-Api-Key", SECRET)
                .contentType("application/x-www-form-urlencoded")
                .accept("application/json")
                .body("token=" + badToken + "&action=LOGIN")
                .post(ENDPOINT)
                .andReturn();

        assertEquals(200, r.statusCode());
        assertEquals("ERROR", r.jsonPath().getString("result"));
    }

    @Test
    void missingApiKeyHandled() {
        String token = TestUtils.genValidToken();

        Response r = RestAssured.given()
                .contentType("application/x-www-form-urlencoded")
                .accept("application/json")
                .body("token=" + token + "&action=LOGIN")
                .post(ENDPOINT)
                .andReturn();

        boolean ok = (r.statusCode() == 401) ||
                (r.statusCode() == 200 && "ERROR".equals(r.jsonPath().getString("result")));

        assertTrue(ok, "Expected 401 or 200+ERROR but got status=" + r.statusCode() + " body=" + r.asString());
    }
}
