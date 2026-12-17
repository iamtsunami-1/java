package academy.tochkavhoda.competition;

import academy.tochkavhoda.competition.server.Server;
import academy.tochkavhoda.competition.server.ServerResponse;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

final class ContestClient {
    static final Instant CLOSE = Instant.parse("2030-12-10T12:00:00Z");
    static final String PASSWORD = "demo-pass-42";
    private static final Gson JSON = new Gson();

    final Server server;
    Instant now = CLOSE.minusSeconds(1);

    ContestClient(String fund, String threshold) {
        server = new Server(CLOSE, new BigDecimal(fund), new BigDecimal(threshold), new TestClock(ZoneOffset.UTC));
    }

    String participant(String login, String company) {
        ok(server.registerParticipant(json(Map.of("firstName", "Анна", "lastName", "Соколова",
                "company", company, "login", login, "password", PASSWORD))));
        return login(login);
    }

    String expert(String login, String firstName, String lastName, String... directions) {
        ok(server.registerExpert(expertRequest(login, firstName, lastName, directions)));
        return login(login);
    }

    static String expertRequest(String login, String firstName, String lastName, String... directions) {
        return json(Map.of("firstName", firstName, "lastName", lastName, "directions", List.of(directions),
                "login", login, "password", PASSWORD));
    }

    String login(String login) {
        return ok(server.login(json(Map.of("login", login, "password", PASSWORD))))
                .get("token").getAsString();
    }

    String submit(String participant, String title, String amount, String... directions) {
        return ok(server.submitApplication(participant, json(draft(title, amount, directions))))
                .get("applicationId").getAsString();
    }

    void rate(String expert, String id, int score) {
        ok(server.rateApplication(expert, json(Map.of("applicationId", id, "score", score))));
    }

    static Map<String, Object> draft(String title, String amount, String... directions) {
        return Map.of("title", title, "description", "Описание проекта",
                "directions", List.of(directions), "amount", new BigDecimal(amount));
    }

    static String ref(String id) {
        return json(Map.of("applicationId", id));
    }

    static String json(Object value) {
        return JSON.toJson(value);
    }

    static JsonObject ok(ServerResponse response) {
        assertEquals(200, response.getResponseCode(), response::getResponseData);
        return JsonParser.parseString(response.getResponseData()).getAsJsonObject();
    }

    static String error(ServerResponse response) {
        assertEquals(400, response.getResponseCode(), response::getResponseData);
        JsonObject body = JsonParser.parseString(response.getResponseData()).getAsJsonObject();
        assertEquals(1, body.size());
        String message = body.get("error").getAsString();
        assertFalse(message.isBlank());
        return message;
    }

    private final class TestClock extends Clock {
        private final ZoneId zone;

        private TestClock(ZoneId zone) {
            this.zone = zone;
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new TestClock(zone);
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
