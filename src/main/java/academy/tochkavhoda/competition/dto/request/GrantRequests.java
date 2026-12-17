package academy.tochkavhoda.competition.dto.request;

import java.math.BigDecimal;
import java.util.List;

public final class GrantRequests {
    private GrantRequests() {}

    public record Application(String title, String description, List<String> directions,
                              BigDecimal amount) {}

    public record Batch(List<Application> applications) {}

    public record ApplicationRef(String applicationId) {}

    public record Score(String applicationId, Integer score) {}

    public record DirectionFilter(List<String> directions) {}
}
