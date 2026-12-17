package academy.tochkavhoda.competition.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

public final class GrantResponses {
    private GrantResponses() {}

    public record ApplicationId(String applicationId) {}

    public record Submitted(List<String> applicationIds) {}

    public record Application(String applicationId, String title, String description,
                              Set<String> directions, BigDecimal amount) {}

    public record Applications(List<Application> applications) {}

    public record RatedApplication(Application application, int score) {}

    public record Ratings(List<RatedApplication> ratings) {}

    public record Award(String applicationId, BigDecimal amount, BigDecimal average) {}

    public record Results(String closesAt, BigDecimal fund, BigDecimal threshold,
                          BigDecimal remaining, List<Award> awards) {}
}
