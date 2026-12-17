package academy.tochkavhoda.competition.model;

import java.util.Set;

public record Account(String login, String firstName, String lastName, String company,
                      Set<String> directions, Password password) {
    public boolean isExpert() {
        return company == null;
    }

    public record Password(String salt, String hash) {}
}
