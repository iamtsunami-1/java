package academy.tochkavhoda.competition;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static academy.tochkavhoda.competition.ContestClient.*;
import static org.junit.jupiter.api.Assertions.*;

class TestApplications {
    private final ContestClient client = new ContestClient("300", "3");

    @Test
    void batchIsSavedOnlyWhenEveryApplicationIsValid() {
        String owner = client.participant("studio", "Парус");
        var first = draft("Станция", "50.20", "Робототехника");
        var second = draft("Учебник", "90.00", "Математика");

        error(client.server.submitApplications(owner, json(Map.of("applications",
                List.of(first, draft("Отчёт", "7.001", "Математика"))))));
        error(client.server.submitApplications(owner, "{\"applications\":[null]}"));
        assertTrue(ok(client.server.getMyApplications(owner)).getAsJsonArray("applications").isEmpty());

        var ids = ok(client.server.submitApplications(owner, json(Map.of("applications", List.of(first, second)))))
                .getAsJsonArray("applicationIds");
        var proposals = ok(client.server.getMyApplications(owner)).getAsJsonArray("applications");
        assertEquals(2, ids.size());
        assertEquals(ids.get(1), proposals.get(1).getAsJsonObject().get("applicationId"));
        assertEquals("Учебник", proposals.get(1).getAsJsonObject().get("title").getAsString());
        var filtered = ok(client.server.getParticipants(owner, "{\"directions\":[\"Математика\"]}"));
        assertEquals(1, filtered.getAsJsonArray("participants").size());
        assertTrue(ok(client.server.getParticipants(owner, "{\"directions\":[\"Физика\"]}"))
                .getAsJsonArray("participants").isEmpty());
    }

    @Test
    void expertsSeeOnlyTheirDirectionsAndCanChangeOrRemoveTheirOwnRating() {
        String owner = client.participant("studio", "Парус");
        String expert = client.expert("reviewer", "Иван", "Петров", "Робототехника", "Математика");
        String otherExpert = client.expert("second_expert", "Антон", "Белов", "робототехника");
        String robot = client.submit(owner, "Станция", "40", " РОБОТОТЕХНИКА ");
        client.submit(owner, "Учебник", "40", "математика");
        String plant = client.submit(owner, "Оранжерея", "60", "биология");

        assertEquals(2, ok(client.server.listApplications(expert, null)).getAsJsonArray("applications").size());
        var list = ok(client.server.listApplications(expert, "{\"directions\":[\"робототехника\"]}"))
                .getAsJsonArray("applications");
        assertEquals(1, list.size());
        assertEquals(robot, list.get(0).getAsJsonObject().get("applicationId").getAsString());
        error(client.server.listApplications(expert, "{\"directions\":[\"биология\"]}"));
        error(client.server.rateApplication(expert, score(plant, 5)));
        error(client.server.rateApplication(owner, score(robot, 5)));
        error(client.server.rateApplication(expert, score(robot, 6)));
        error(client.server.rateApplication(expert, score(robot, "5")));

        client.rate(expert, robot, 3);
        client.rate(expert, robot, 5);
        var ratings = ok(client.server.getMyRatings(expert)).getAsJsonArray("ratings");
        assertEquals(1, ratings.size());
        assertEquals(5, ratings.get(0).getAsJsonObject().get("score").getAsInt());
        error(client.server.removeRating(otherExpert, ref(robot)));
        ok(client.server.removeRating(expert, ref(robot)));
        assertTrue(ok(client.server.getMyRatings(expert)).getAsJsonArray("ratings").isEmpty());
    }

    @Test
    void cancellationAndParticipantDeletionAlsoRemoveApplicationRatings() {
        String owner = client.participant("studio", "Парус");
        String other = client.participant("other", "Маяк");
        String expert = client.expert("reviewer", "Иван", "Петров", "робототехника");
        String first = client.submit(owner, "Станция", "40", "робототехника");
        String second = client.submit(owner, "Манипулятор", "50", "робототехника");
        client.rate(expert, first, 5);
        client.rate(expert, second, 4);

        error(client.server.cancelApplication(other, ref(first)));
        ok(client.server.cancelApplication(owner, ref(first)));
        assertEquals(1, ok(client.server.getMyRatings(expert)).getAsJsonArray("ratings").size());
        ok(client.server.deleteAccount(owner));
        assertTrue(ok(client.server.getMyRatings(expert)).getAsJsonArray("ratings").isEmpty());
        assertTrue(ok(client.server.listApplications(expert, null)).getAsJsonArray("applications").isEmpty());
    }

    @Test
    void invalidAmountsAndEmptyBatchesLeaveTheListEmpty() {
        String owner = client.participant("studio", "Парус");
        for (String amount : List.of("0", "-1", "0.009", "1000000000000000")) {
            error(client.server.submitApplication(owner, json(draft("Смета", amount, "физика"))));
        }
        assertEquals("Добавьте хотя бы одну заявку", error(client.server.submitApplications(
                owner, "{\"applications\":[]}")));
        assertTrue(ok(client.server.getMyApplications(owner)).getAsJsonArray("applications").isEmpty());
        client.submit(owner, "Смета", "0.01", "физика");
    }

    @Test
    void invalidRatingsDoNotReplaceAnExistingScore() {
        String owner = client.participant("studio", "Парус");
        String expert = client.expert("expert", "Лев", "Фомин", "оптика");
        String id = client.submit(owner, "Лазер", "30", "оптика");
        client.rate(expert, id, 1);
        for (Object invalid : List.of(0, 6, 1.5, "2", true)) {
            error(client.server.rateApplication(expert, score(id, invalid)));
        }
        error(client.server.rateApplication(expert, ref(id)));
        var ratings = ok(client.server.getMyRatings(expert)).getAsJsonArray("ratings");
        assertEquals(1, ratings.size());
        assertEquals(1, ratings.get(0).getAsJsonObject().get("score").getAsInt());
        ok(client.server.removeRating(expert, ref(id)));
        assertEquals("У эксперта нет оценки этой заявки", error(client.server.removeRating(expert, ref(id))));
    }

    @Test
    void permissionsAndApplicationIdsAreCheckedBeforeChanges() {
        String owner = client.participant("studio", "Парус");
        String expert = client.expert("expert", "Яна", "Светлова", "история");
        String request = json(draft("Атлас", "5", "история"));
        assertEquals("Операция доступна только участнику", error(client.server.submitApplication(expert, request)));
        assertEquals("Операция доступна только эксперту", error(client.server.listApplications(owner, "{}")));
        assertEquals("Некорректный идентификатор заявки", error(client.server.cancelApplication(owner, ref("abc"))));
        String id = client.submit(owner, "Атлас", "5", "история");
        ok(client.server.cancelApplication(owner, ref(id)));
        assertEquals("Заявка не найдена", error(client.server.rateApplication(expert, score(id, 5))));
        assertEquals("Заявка не найдена", error(client.server.cancelApplication(owner, ref(id))));
    }

    @Test
    void multiDirectionSearchReturnsEachMatchingApplicationOnce() {
        String owner = client.participant("studio", "Парус");
        String expert = client.expert("expert", "Лев", "Фомин", "физика", "химия", "история");
        client.submit(owner, "Раствор", "20", "физика", "химия");
        client.submit(owner, "Двигатель", "30", "физика");
        client.submit(owner, "Дневник", "40", "история");
        String filter = json(Map.of("directions", List.of("ХИМИЯ", "физика", "химия")));
        var applications = ok(client.server.listApplications(expert, filter)).getAsJsonArray("applications");
        assertEquals(2, applications.size());
        assertEquals("Раствор", applications.get(0).getAsJsonObject().get("title").getAsString());
        assertEquals("Двигатель", applications.get(1).getAsJsonObject().get("title").getAsString());
    }

    private static String score(String id, Object score) {
        return json(Map.of("applicationId", id, "score", score));
    }
}
