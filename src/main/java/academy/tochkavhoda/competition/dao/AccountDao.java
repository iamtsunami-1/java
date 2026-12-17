package academy.tochkavhoda.competition.dao;

import academy.tochkavhoda.competition.model.Account;

import java.util.List;

public interface AccountDao {
    void addAccount(Account account);
    Account findAccount(String login);
    List<Account> accounts();
    void addSession(String token, String login);
    Account findByToken(String token);
    void removeSession(String token);
    void removeAccount(String login);
}
