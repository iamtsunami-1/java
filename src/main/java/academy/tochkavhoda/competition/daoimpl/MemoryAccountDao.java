package academy.tochkavhoda.competition.daoimpl;

import academy.tochkavhoda.competition.dao.AccountDao;
import academy.tochkavhoda.competition.database.Database;
import academy.tochkavhoda.competition.model.Account;

import java.util.List;
import java.util.UUID;

public final class MemoryAccountDao implements AccountDao {
    private final Database database = Database.getInstance();
    private final UUID contestId;

    public MemoryAccountDao(UUID contestId) {
        this.contestId = contestId;
    }

    @Override
    public void addAccount(Account account) {
        database.addAccount(contestId, account);
    }

    @Override
    public Account findAccount(String login) {
        return database.findAccount(contestId, login);
    }

    @Override
    public List<Account> accounts() {
        return database.accounts(contestId);
    }

    @Override
    public void addSession(String token, String login) {
        database.addSession(contestId, token, login);
    }

    @Override
    public Account findByToken(String token) {
        return database.findByToken(contestId, token);
    }

    @Override
    public void removeSession(String token) {
        database.removeSession(contestId, token);
    }

    @Override
    public void removeAccount(String login) {
        database.removeAccount(contestId, login);
    }
}
