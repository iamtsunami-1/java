package academy.tochkavhoda.competition.service;

import academy.tochkavhoda.competition.dao.AccountDao;
import academy.tochkavhoda.competition.model.Account;

final class Sessions {
    private final AccountDao accounts;

    Sessions(AccountDao accounts) {
        this.accounts = accounts;
    }

    Account require(String token) {
        Account account = accounts.findByToken(token);
        if (account == null) {
            throw new RequestException(ErrorCode.INVALID_SESSION);
        }
        return account;
    }

    Account expert(String token) {
        Account account = require(token);
        if (!account.isExpert()) {
            throw new RequestException(ErrorCode.EXPERT_REQUIRED);
        }
        return account;
    }

    Account participant(String token) {
        Account account = require(token);
        if (account.isExpert()) {
            throw new RequestException(ErrorCode.PARTICIPANT_REQUIRED);
        }
        return account;
    }
}
