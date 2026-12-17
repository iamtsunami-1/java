package academy.tochkavhoda.competition.service;

import academy.tochkavhoda.competition.dao.AccountDao;
import academy.tochkavhoda.competition.dao.GrantDao;
import academy.tochkavhoda.competition.dto.request.AccountRequests;
import academy.tochkavhoda.competition.dto.response.AccountResponses;
import academy.tochkavhoda.competition.model.Account;
import academy.tochkavhoda.competition.model.Proposal;
import academy.tochkavhoda.competition.server.ServerResponse;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class AccountService {
    private final AccountDao accounts;
    private final GrantDao grants;
    private final Sessions sessions;

    AccountService(AccountDao accounts, GrantDao grants, Sessions sessions) {
        this.accounts = accounts;
        this.grants = grants;
        this.sessions = sessions;
    }

    public ServerResponse registerParticipant(String json) {
        return JsonExchange.respond(() -> {
            var request = JsonExchange.read(json, AccountRequests.Participant.class);
            String company = Inputs.name(request.company(), "company", 200);
            return register(request.login(), request.password(), request.firstName(), request.lastName(), company,
                    Set.of());
        });
    }

    public ServerResponse registerExpert(String json) {
        return JsonExchange.respond(() -> {
            var request = JsonExchange.read(json, AccountRequests.Expert.class);
            return register(request.login(), request.password(), request.firstName(), request.lastName(), null,
                    Inputs.directions(request.directions()));
        });
    }

    private AccountResponses.Empty register(String login, String password, String firstName, String lastName,
                                            String company, Set<String> directions) {
        String normalizedLogin = Inputs.login(login);
        if (accounts.findAccount(normalizedLogin) != null) {
            throw new RequestException(ErrorCode.LOGIN_TAKEN);
        }
        String givenName = Inputs.name(firstName, "firstName", 100);
        String familyName = Inputs.name(lastName, "lastName", 100);
        checkRegistration(givenName, familyName, company);
        Account account = new Account(normalizedLogin, givenName, familyName, company,
                directions, PasswordHasher.create(Inputs.password(password)));
        accounts.addAccount(account);
        return new AccountResponses.Empty();
    }

    private void checkRegistration(String firstName, String lastName, String company) {
        for (Account existing : accounts.accounts()) {
            if (company != null && company.equalsIgnoreCase(existing.company())) {
                throw new RequestException(ErrorCode.COMPANY_REGISTERED);
            }
            if (company == null && existing.isExpert()
                    && firstName.equalsIgnoreCase(existing.firstName())
                    && lastName.equalsIgnoreCase(existing.lastName())) {
                throw new RequestException(ErrorCode.EXPERT_REGISTERED);
            }
        }
    }

    public ServerResponse login(String json) {
        return JsonExchange.respond(() -> {
            var request = JsonExchange.read(json, AccountRequests.Login.class);
            Account account = accounts.findAccount(Inputs.login(request.login()));
            String password = Inputs.password(request.password());
            if (account == null || !PasswordHasher.matches(password, account.password())) {
                throw new RequestException(ErrorCode.INVALID_CREDENTIALS);
            }
            String token = UUID.randomUUID().toString();
            accounts.addSession(token, account.login());
            return new AccountResponses.Token(token);
        });
    }

    public ServerResponse logout(String token) {
        return JsonExchange.respond(() -> {
            sessions.require(token);
            accounts.removeSession(token);
            return new AccountResponses.Empty();
        });
    }

    public ServerResponse deleteAccount(String token) {
        return JsonExchange.respond(() -> {
            Account account = sessions.require(token);
            if (account.isExpert()) {
                grants.removeRatings(account.login());
            } else {
                grants.applications().stream()
                        .filter(application -> application.ownerLogin().equals(account.login()))
                        .forEach(application -> grants.removeApplication(application.id()));
            }
            accounts.removeAccount(account.login());
            return new AccountResponses.Empty();
        });
    }

    public ServerResponse getParticipants(String token, String json) {
        return JsonExchange.respond(() -> {
            sessions.require(token);
            Set<String> directions = Inputs.directionFilter(json);
            Set<String> matchingOwners = directions.isEmpty() ? Set.of() : grants.applications().stream()
                    .filter(application -> !Collections.disjoint(directions, application.directions()))
                    .map(Proposal::ownerLogin)
                    .collect(Collectors.toSet());
            List<AccountResponses.Participant> participants = accounts.accounts().stream()
                    .filter(account -> !account.isExpert())
                    .filter(account -> directions.isEmpty() || matchingOwners.contains(account.login()))
                    .map(account -> new AccountResponses.Participant(
                            account.firstName(), account.lastName(), account.company()))
                    .toList();
            return new AccountResponses.Participants(participants);
        });
    }
}
