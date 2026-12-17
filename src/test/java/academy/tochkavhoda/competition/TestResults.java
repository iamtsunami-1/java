package academy.tochkavhoda.competition;

import com.google.gson.JsonElement;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.StreamSupport;

import static academy.tochkavhoda.competition.ContestClient.*;
import static org.junit.jupiter.api.Assertions.*;

class TestResults {
    @Test
    void higherAverageWinsThenLowerAmountAndOversizedApplicationsAreSkipped() {
        var client = new ContestClient("120.00", "3.5");
        String owner = client.participant("studio", "Парус");
        String first = client.expert("reviewer1", "Иван", "Петров", "математика");
        String second = client.expert("reviewer2", "Олег", "Волков", "математика");
        String oversized = client.submit(owner, "Полигон", "150.00", "математика");
        String expensive = client.submit(owner, "Учебник", "65.00", "математика");
        String cheap = client.submit(owner, "Архив", "30.50", "математика");
        String stronger = client.submit(owner, "Практикум", "20.25", "математика");
        String atThreshold = client.submit(owner, "Атлас", "2.00", "математика");
        client.submit(owner, "Черновик", "1.00", "математика");

        client.rate(first, oversized, 5);
        client.rate(first, expensive, 4);
        client.rate(first, cheap, 5);
        client.rate(second, cheap, 3);
        client.rate(first, stronger, 4);
        client.rate(second, stronger, 5);
        client.rate(first, atThreshold, 3);
        client.rate(second, atThreshold, 4);

        assertEquals("Конкурс ещё не завершён", error(client.server.getResults(owner)));
        client.now = CLOSE;
        var result = ok(client.server.getResults(owner));
        var winners = result.getAsJsonArray("awards");
        assertEquals(List.of(stronger, cheap, expensive), StreamSupport.stream(winners.spliterator(), false)
                .map(JsonElement::getAsJsonObject).map(winner -> winner.get("applicationId").getAsString()).toList());
        assertEquals(new BigDecimal("4.25"), result.get("remaining").getAsBigDecimal());
        assertEquals(new BigDecimal("4.5"), winners.get(0).getAsJsonObject().get("average").getAsBigDecimal());
    }

    @Test
    void contestClosesAtTheDeadlineAndLaterDeletionsDoNotRewriteTheResults() {
        var client = new ContestClient("10", "3");
        String owner = client.participant("studio", "Парус");
        String departingExpert = client.expert("reviewer1", "Иван", "Петров", "математика");
        String otherExpert = client.expert("reviewer2", "Олег", "Волков", "математика");
        String proposal = client.submit(owner, "Архив", "10.00", "математика");
        client.now = CLOSE.minusNanos(1);
        client.rate(departingExpert, proposal, 5);
        client.rate(otherExpert, proposal, 4);

        client.now = CLOSE;
        ok(client.server.deleteAccount(departingExpert));
        var result = ok(client.server.getResults(owner));
        assertEquals(new BigDecimal("4.5"), result.getAsJsonArray("awards")
                .get(0).getAsJsonObject().get("average").getAsBigDecimal());
        assertEquals("Конкурс завершён", error(client.server.submitApplication(owner,
                json(draft("Поздняя заявка", "1", "математика")))));
        assertEquals("Конкурс завершён", error(client.server.rateApplication(otherExpert,
                json(Map.of("applicationId", proposal, "score", 5)))));
        assertEquals("Конкурс завершён", error(client.server.removeRating(otherExpert, ref(proposal))));

        ok(client.server.cancelApplication(owner, ref(proposal)));
        assertTrue(ok(client.server.getMyRatings(otherExpert)).getAsJsonArray("ratings").isEmpty());
        assertEquals(result, ok(client.server.getResults(otherExpert)));
    }

    @Test
    void equalApplicationsGetOneDrawAndRepeatedReadsReturnTheSameWinner() {
        var client = new ContestClient("10", "3");
        String owner = client.participant("studio", "Парус");
        String expert = client.expert("reviewer", "Иван", "Петров", "математика");
        String first = client.submit(owner, "Архив", "10", "математика");
        String second = client.submit(owner, "Атлас", "10", "математика");
        client.rate(expert, first, 5);
        client.rate(expert, second, 5);

        client.now = CLOSE;
        var result = ok(client.server.getResults(expert));
        var awards = result.getAsJsonArray("awards");
        assertEquals(1, awards.size());
        assertTrue(Set.of(first, second).contains(awards.get(0).getAsJsonObject().get("applicationId").getAsString()));
        assertEquals(new BigDecimal("0.00"), result.get("remaining").getAsBigDecimal());
        assertEquals(result, ok(client.server.getResults(owner)));
    }

    @Test
    void deletingExpertBeforeCloseWithdrawsAllOfTheirRatings() {
        var client = new ContestClient("100", "3");
        String owner = client.participant("studio", "Парус");
        String expert = client.expert("reviewer", "Иван", "Петров", "математика");
        String proposal = client.submit(owner, "Атлас", "10", "математика");
        client.rate(expert, proposal, 5);
        ok(client.server.deleteAccount(expert));

        client.now = CLOSE;
        var result = ok(client.server.getResults(owner));
        assertTrue(result.getAsJsonArray("awards").isEmpty());
        assertEquals(new BigDecimal("100.00"), result.get("remaining").getAsBigDecimal());
    }

    @Test
    void remainingBudgetCanGoToALowerRankedApplication() {
        var client = new ContestClient("100.00", "2");
        String owner = client.participant("studio", "Парус");
        String expert = client.expert("reviewer", "Иван", "Петров", "география");
        String first = client.submit(owner, "Маршрут", "70.01", "география");
        String skipped = client.submit(owner, "Экспедиция", "30.00", "география");
        String last = client.submit(owner, "Карта", "29.99", "география");
        client.rate(expert, first, 5);
        client.rate(expert, skipped, 4);
        client.rate(expert, last, 3);

        client.now = CLOSE;
        var result = ok(client.server.getResults(owner));
        var awards = result.getAsJsonArray("awards");
        assertEquals(2, awards.size());
        assertEquals(first, awards.get(0).getAsJsonObject().get("applicationId").getAsString());
        assertEquals(last, awards.get(1).getAsJsonObject().get("applicationId").getAsString());
        assertEquals(new BigDecimal("0.00"), result.get("remaining").getAsBigDecimal());
    }

    @Test
    void averageIsComparedToThresholdBeforeRounding() {
        var client = new ContestClient("90", "3.3333333333333333333333333333333333");
        String owner = client.participant("studio", "Парус");
        String id = client.submit(owner, "Лаборатория", "90", "физика");
        client.rate(client.expert("first", "Максим", "Зотов", "физика"), id, 3);
        client.rate(client.expert("second", "Алина", "Громова", "физика"), id, 3);
        client.rate(client.expert("third", "Лидия", "Ильина", "физика"), id, 4);

        client.now = CLOSE;
        var awards = ok(client.server.getResults(owner)).getAsJsonArray("awards");
        assertEquals(1, awards.size());
        assertEquals(id, awards.get(0).getAsJsonObject().get("applicationId").getAsString());
    }

    @Test
    void batchAtDeadlineIsRejectedEvenBeforeTheFirstResultsRequest() {
        var client = new ContestClient("50", "5");
        String owner = client.participant("studio", "Парус");
        String expert = client.expert("reviewer", "Иван", "Петров", "история");
        String id = client.submit(owner, "Атлас", "20", "история");
        client.rate(expert, id, 5);
        client.now = CLOSE;

        String batch = json(Map.of("applications", List.of(
                draft("Архив", "10", "история"), draft("Летопись", "15", "история"))));
        assertEquals("Конкурс завершён", error(client.server.submitApplications(owner, batch)));
        assertEquals(1, ok(client.server.getMyApplications(owner)).getAsJsonArray("applications").size());
        var result = ok(client.server.getResults(owner));
        assertTrue(result.getAsJsonArray("awards").isEmpty());
        assertEquals(new BigDecimal("50.00"), result.get("remaining").getAsBigDecimal());
    }

    @Test
    void eachContestHasItsOwnSessionsApplicationsAndResults() {
        var spring = new ContestClient("100", "2");
        String springOwner = spring.participant("studio", "Парус");
        String springExpert = spring.expert("expert", "Олег", "Петров", "история");
        String id = spring.submit(springOwner, "Атлас", "25", "история");
        spring.rate(springExpert, id, 4);

        var autumn = new ContestClient("70", "3");
        String autumnOwner = autumn.participant("studio", "Парус");
        String autumnExpert = autumn.expert("expert", "Олег", "Петров", "история");
        error(autumn.server.getMyApplications(springOwner));
        error(spring.server.getMyRatings(autumnExpert));
        assertTrue(ok(autumn.server.getMyApplications(autumnOwner)).getAsJsonArray("applications").isEmpty());
        assertEquals("Заявка не найдена", error(autumn.server.rateApplication(autumnExpert,
                json(Map.of("applicationId", id, "score", 1)))));

        spring.now = CLOSE;
        assertEquals(new BigDecimal("75.00"), ok(spring.server.getResults(springOwner))
                .get("remaining").getAsBigDecimal());
        assertEquals("Конкурс ещё не завершён", error(autumn.server.getResults(autumnOwner)));
        autumn.now = CLOSE;
        assertTrue(ok(autumn.server.getResults(autumnOwner)).getAsJsonArray("awards").isEmpty());
    }

    @Test
    void invalidFundOrThresholdIsRejectedAtCreation() {
        assertThrows(IllegalArgumentException.class, () -> new ContestClient("0", "3"));
        assertThrows(IllegalArgumentException.class, () -> new ContestClient("15.001", "3"));
        assertThrows(IllegalArgumentException.class, () -> new ContestClient("100", "-0.01"));
        assertThrows(IllegalArgumentException.class, () -> new ContestClient("100", "5.01"));
    }
}
