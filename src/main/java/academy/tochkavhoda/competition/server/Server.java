package academy.tochkavhoda.competition.server;

import academy.tochkavhoda.competition.service.AccountService;
import academy.tochkavhoda.competition.service.ContestServices;
import academy.tochkavhoda.competition.service.GrantService;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;

public final class Server {
    private final AccountService accounts;
    private final GrantService grants;

    public Server(Instant closesAt, BigDecimal fund, BigDecimal threshold) {
        this(closesAt, fund, threshold, Clock.systemUTC());
    }

    public Server(Instant closesAt, BigDecimal fund, BigDecimal threshold, Clock clock) {
        var services = ContestServices.inMemory(closesAt, fund, threshold, clock);
        accounts = services.accounts();
        grants = services.grants();
    }

    public synchronized ServerResponse registerParticipant(String json) {
        return accounts.registerParticipant(json);
    }

    public synchronized ServerResponse registerExpert(String json) {
        return accounts.registerExpert(json);
    }

    public synchronized ServerResponse login(String json) {
        return accounts.login(json);
    }

    public synchronized ServerResponse logout(String token) {
        return accounts.logout(token);
    }

    public synchronized ServerResponse deleteAccount(String token) {
        grants.closeIfDue();
        return accounts.deleteAccount(token);
    }

    public synchronized ServerResponse getParticipants(String token, String json) {
        return accounts.getParticipants(token, json);
    }

    public synchronized ServerResponse submitApplication(String token, String json) {
        return grants.submitApplication(token, json);
    }

    public synchronized ServerResponse submitApplications(String token, String json) {
        return grants.submitApplications(token, json);
    }

    public synchronized ServerResponse cancelApplication(String token, String json) {
        return grants.cancelApplication(token, json);
    }

    public synchronized ServerResponse getMyApplications(String token) {
        return grants.getMyApplications(token);
    }

    public synchronized ServerResponse listApplications(String token, String json) {
        return grants.listApplications(token, json);
    }

    public synchronized ServerResponse rateApplication(String token, String json) {
        return grants.rateApplication(token, json);
    }

    public synchronized ServerResponse removeRating(String token, String json) {
        return grants.removeRating(token, json);
    }

    public synchronized ServerResponse getMyRatings(String token) {
        return grants.getMyRatings(token);
    }

    public synchronized ServerResponse getResults(String token) {
        return grants.getResults(token);
    }
}
