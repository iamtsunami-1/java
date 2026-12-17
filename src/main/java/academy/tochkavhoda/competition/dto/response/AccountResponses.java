package academy.tochkavhoda.competition.dto.response;

import java.util.List;

public final class AccountResponses {
    private AccountResponses() {}

    public record Token(String token) {}

    public record Participant(String firstName, String lastName, String company) {}

    public record Participants(List<Participant> participants) {}

    public record Error(String error) {}

    public record Empty() {}
}
