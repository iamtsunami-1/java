package academy.tochkavhoda.competition.dto.request;

import java.util.List;

public final class AccountRequests {
    private AccountRequests() {}

    public record Participant(String firstName, String lastName, String company,
                              String login, String password) {}

    public record Expert(String firstName, String lastName, List<String> directions,
                         String login, String password) {}

    public record Login(String login, String password) {}
}
