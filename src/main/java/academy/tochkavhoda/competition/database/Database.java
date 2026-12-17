package academy.tochkavhoda.competition.database;

import academy.tochkavhoda.competition.model.Account;
import academy.tochkavhoda.competition.model.Proposal;
import academy.tochkavhoda.competition.model.Rating;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public final class Database {
    private static final Database INSTANCE = new Database();

    // Оба DAO хранят один ключ конкурса. Когда сервер больше не используется, его данные можно освободить.
    private final Map<UUID, Tables> contests = new WeakHashMap<>();

    private Database() {}

    public static Database getInstance() {
        return INSTANCE;
    }

    private synchronized Tables tables(UUID contestId) {
        return contests.computeIfAbsent(contestId, key -> new Tables());
    }

    public void addAccount(UUID contestId, Account account) {
        tables(contestId).accounts.put(account.login(), account);
    }

    public Account findAccount(UUID contestId, String login) {
        return tables(contestId).accounts.get(login);
    }

    public List<Account> accounts(UUID contestId) {
        return List.copyOf(tables(contestId).accounts.values());
    }

    public void addSession(UUID contestId, String token, String login) {
        tables(contestId).sessions.put(token, login);
    }

    public Account findByToken(UUID contestId, String token) {
        Tables data = tables(contestId);
        return data.accounts.get(data.sessions.get(token));
    }

    public void removeSession(UUID contestId, String token) {
        tables(contestId).sessions.remove(token);
    }

    public void removeAccount(UUID contestId, String login) {
        Tables data = tables(contestId);
        data.accounts.remove(login);
        data.sessions.values().removeIf(login::equals);
    }

    public void addApplications(UUID contestId, List<Proposal> proposals) {
        Tables data = tables(contestId);
        for (Proposal proposal : proposals) {
            data.applications.put(proposal.id(), proposal);
        }
    }

    public Proposal findApplication(UUID contestId, UUID id) {
        return tables(contestId).applications.get(id);
    }

    public List<Proposal> applications(UUID contestId) {
        return List.copyOf(tables(contestId).applications.values());
    }

    public void removeApplication(UUID contestId, UUID id) {
        Tables data = tables(contestId);
        data.applications.remove(id);
        data.ratings.remove(id);
    }

    public void saveRating(UUID contestId, Rating rating) {
        tables(contestId).ratings.computeIfAbsent(rating.applicationId(), ignored -> new HashMap<>())
                .put(rating.expertLogin(), rating);
    }

    public boolean removeRating(UUID contestId, UUID id, String login) {
        Map<String, Rating> reviews = tables(contestId).ratings.get(id);
        return reviews != null && reviews.remove(login) != null;
    }

    public void removeRatings(UUID contestId, String login) {
        tables(contestId).ratings.values().forEach(reviews -> reviews.remove(login));
    }

    public List<Rating> ratings(UUID contestId) {
        List<Rating> result = new ArrayList<>();
        for (Map<String, Rating> reviews : tables(contestId).ratings.values()) {
            result.addAll(reviews.values());
        }
        return result;
    }

    private static final class Tables {
        private final Map<String, Account> accounts = new LinkedHashMap<>();
        private final Map<String, String> sessions = new HashMap<>();
        private final Map<UUID, Proposal> applications = new LinkedHashMap<>();
        private final Map<UUID, Map<String, Rating>> ratings = new HashMap<>();
    }
}
