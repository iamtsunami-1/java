package academy.tochkavhoda.competition.service;

import academy.tochkavhoda.competition.dao.AccountDao;
import academy.tochkavhoda.competition.dao.GrantDao;
import academy.tochkavhoda.competition.daoimpl.MemoryAccountDao;
import academy.tochkavhoda.competition.daoimpl.MemoryGrantDao;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ContestServices(AccountService accounts, GrantService grants) {
    public static ContestServices inMemory(Instant closesAt, BigDecimal fund, BigDecimal threshold, Clock clock) {
        Objects.requireNonNull(closesAt, "Укажите время завершения");
        Objects.requireNonNull(clock, "Укажите источник времени");
        if (threshold == null || threshold.signum() < 0 || threshold.compareTo(BigDecimal.valueOf(5)) > 0) {
            throw new IllegalArgumentException("Порог должен быть от 0 до 5");
        }
        BigDecimal budget;
        try {
            budget = Inputs.amount(fund);
        } catch (RequestException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
        UUID contestId = UUID.randomUUID();
        AccountDao accounts = new MemoryAccountDao(contestId);
        GrantDao grants = new MemoryGrantDao(contestId);
        Sessions sessions = new Sessions(accounts);
        return new ContestServices(new AccountService(accounts, grants, sessions),
                new GrantService(grants, sessions, closesAt, budget, threshold, clock));
    }
}
