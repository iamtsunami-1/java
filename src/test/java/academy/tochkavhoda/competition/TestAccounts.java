package academy.tochkavhoda.competition;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static academy.tochkavhoda.competition.ContestClient.*;
import static org.junit.jupiter.api.Assertions.*;

class TestAccounts {
    private final ContestClient client = new ContestClient("300", "3");

    @Test
    void loginIsUniqueAcrossRolesAndCompanyCannotRegisterTwice() {
        String token = client.participant("Studio", "Парус");

        assertEquals("Фирма уже зарегистрирована", error(client.server.registerParticipant(json(Map.of(
                "firstName", "Анна", "lastName", "Соколова", "company", "  пАРУС  ",
                "login", "studio2", "password", PASSWORD)))));
        assertEquals("Логин уже занят", error(client.server.registerExpert(json(Map.of(
                "firstName", "Иван", "lastName", "Петров", "directions", new String[]{"робототехника"},
                "login", "STUDIO", "password", PASSWORD)))));

        var participants = ok(client.server.getParticipants(token, "{}")).getAsJsonArray("participants");
        assertEquals(1, participants.size());
        var participant = participants.get(0).getAsJsonObject();
        assertEquals("Парус", participant.get("company").getAsString());
        assertFalse(participant.has("password"));
        assertFalse(participant.has("login"));
    }

    @Test
    void logoutRevokesOneTokenAndAccountDeletionRevokesAllTokens() {
        String first = client.expert("reviewer", "Иван", "Петров", "информатика");
        ok(client.server.logout(first));
        error(client.server.getMyRatings(first));
        assertEquals("Неверный логин или пароль", error(client.server.login(json(Map.of(
                "login", "reviewer", "password", "wrong-pass")))));

        String second = client.login("reviewer");
        String third = client.login("reviewer");
        assertNotEquals(first, second);
        assertNotEquals(second, third);
        ok(client.server.deleteAccount(second));
        error(client.server.getMyRatings(third));
        error(client.server.login(json(Map.of("login", "reviewer", "password", PASSWORD))));
        assertNotEquals(third, client.expert("reviewer", "Иван", "Петров", "информатика"));
    }

    @Test
    void expertCannotVoteTwiceByChangingLoginOrDirections() {
        String owner = client.participant("studio", "Парус");
        String id = client.submit(owner, "Библиотека", "80", "математика");
        String expert = client.expert("expert1", "Иван", "Петров", "математика");
        client.rate(expert, id, 5);
        ok(client.server.logout(expert));

        assertEquals("Эксперт уже зарегистрирован", error(client.server.registerExpert(
                expertRequest("expert2", " Иван ", "ПЕТРОВ", "математика"))));
        assertEquals("Эксперт уже зарегистрирован", error(client.server.registerExpert(
                expertRequest("expert2", "иван", "Петров", "информатика"))));
        error(client.server.login(json(Map.of("login", "expert2", "password", PASSWORD))));

        String another = client.expert("expert2", "Олег", "Петров", "математика");
        client.rate(another, id, 2);
        client.now = CLOSE;
        var award = ok(client.server.getResults(owner)).getAsJsonArray("awards").get(0).getAsJsonObject();
        assertEquals(3.5, award.get("average").getAsDouble());
    }

    @Test
    void registrationIgnoresExtraSpacesAndEquivalentUnicodeSpellings() {
        client.expert("first", "Андрей", "Сан Петров", "история");
        assertEquals("Эксперт уже зарегистрирован", error(client.server.registerExpert(
                expertRequest("second", "Андреи\u0306", "Сан\u00a0  Петров", "история"))));
        client.expert("second", "Андрей", "Волков", "история");
        client.participant("firm", "Северная звезда");
        assertEquals("Фирма уже зарегистрирована", error(client.server.registerParticipant(json(Map.of(
                "firstName", "Яна", "lastName", "Орлова", "company", "СЕВЕРНАЯ   ЗВЕЗДА",
                "login", "new_firm", "password", PASSWORD)))));
    }

    @Test
    void simultaneousRegistrationsOnlyCreateOneExpert() throws Exception {
        var start = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var first = pool.submit(() -> {
                start.await();
                return client.server.registerExpert(expertRequest("one", "Иван", "Грачёв", "история"));
            });
            var second = pool.submit(() -> {
                start.await();
                return client.server.registerExpert(expertRequest("two", "Иван", "Грачёв", "физика"));
            });
            start.countDown();
            var responses = List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertEquals(List.of(200, 400), responses.stream().map(response -> response.getResponseCode())
                    .sorted().toList());
            var rejected = responses.stream().filter(response -> response.getResponseCode() == 400)
                    .findFirst().orElseThrow();
            assertEquals("Эксперт уже зарегистрирован", error(rejected));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void missingDirectionsAndBlankNamesReturnAnExplanation() {
        assertEquals("Укажите хотя бы одно направление", error(client.server.registerExpert(
                expertRequest("expert", "Алексей", "Игнатов"))));
        assertEquals("Поле firstName должно содержать от 1 до 100 символов", error(client.server.registerExpert(
                expertRequest("expert", "\u00a0", "Игнатов", "физика"))));
        assertEquals("Поле directions должно содержать от 1 до 100 символов", error(client.server.registerExpert(
                expertRequest("expert", "Алексей", "Игнатов", "физика", " "))));
        assertEquals("Сессия недействительна. Войдите в систему", error(client.server.getResults("invalid")));
        client.expert("expert", "Алексей", "Игнатов", "физика");
    }

    @Test
    void invalidRequestsReturnAJsonError() {
        error(client.server.login(null));
        error(client.server.login("[]"));
        error(client.server.login("{login:'studio'}"));
        error(client.server.login("{\"login\":123,\"password\":\"demo-pass-42\"}"));
        error(client.server.login("{\"login\":\"studio\",\"password\":\"demo-pass-42\"} {}"));
        error(client.server.registerParticipant(json(Map.of("firstName", " ", "lastName", "Соколова",
                "company", "Парус", "login", "studio", "password", PASSWORD))));
        error(client.server.registerParticipant(json(Map.of("firstName", "Анна", "lastName", "Соколова",
                "company", "Парус", "login", "studio", "password", "short"))));
        error(client.server.logout(null));
    }
}
