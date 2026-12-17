package academy.tochkavhoda.competition.service;

import academy.tochkavhoda.competition.dao.GrantDao;
import academy.tochkavhoda.competition.dto.request.GrantRequests;
import academy.tochkavhoda.competition.dto.response.AccountResponses;
import academy.tochkavhoda.competition.dto.response.GrantResponses;
import academy.tochkavhoda.competition.model.Account;
import academy.tochkavhoda.competition.model.Proposal;
import academy.tochkavhoda.competition.model.Rating;
import academy.tochkavhoda.competition.server.ServerResponse;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class GrantService {
    private final GrantDao grants;
    private final Sessions sessions;
    private final Instant closesAt;
    private final BigDecimal fund;
    private final BigDecimal threshold;
    private final Clock clock;
    private GrantResponses.Results results;

    GrantService(GrantDao grants, Sessions sessions, Instant closesAt, BigDecimal fund,
                 BigDecimal threshold, Clock clock) {
        this.grants = grants;
        this.sessions = sessions;
        this.closesAt = closesAt;
        this.fund = fund;
        this.threshold = threshold;
        this.clock = clock;
    }

    public ServerResponse submitApplication(String token, String json) {
        return JsonExchange.respond(() -> {
            Account participant = sessions.participant(token);
            var request = JsonExchange.read(json, GrantRequests.Application.class);
            Proposal proposal = draft(participant, request);
            requireOpen();
            grants.addApplications(List.of(proposal));
            return new GrantResponses.ApplicationId(proposal.id().toString());
        });
    }

    public ServerResponse submitApplications(String token, String json) {
        return JsonExchange.respond(() -> {
            Account participant = sessions.participant(token);
            var batch = JsonExchange.read(json, GrantRequests.Batch.class).applications();
            if (batch == null || batch.isEmpty()) {
                throw new RequestException(ErrorCode.EMPTY_BATCH);
            }
            List<Proposal> proposals = new ArrayList<>();
            for (var request : batch) {
                proposals.add(draft(participant, request));
            }
            requireOpen();
            grants.addApplications(proposals);
            return new GrantResponses.Submitted(proposals.stream().map(proposal -> proposal.id().toString()).toList());
        });
    }

    private Proposal draft(Account participant, GrantRequests.Application request) {
        if (request == null) {
            throw new RequestException(ErrorCode.INVALID_APPLICATION);
        }
        return new Proposal(UUID.randomUUID(), participant.login(), Inputs.text(request.title(), "title", 200),
                Inputs.text(request.description(), "description", 5000),
                Inputs.directions(request.directions()), Inputs.amount(request.amount()));
    }

    public ServerResponse cancelApplication(String token, String json) {
        return JsonExchange.respond(() -> {
            Account participant = sessions.participant(token);
            Proposal proposal = application(JsonExchange.read(json, GrantRequests.ApplicationRef.class).applicationId());
            if (!proposal.ownerLogin().equals(participant.login())) {
                throw new RequestException(ErrorCode.NOT_OWNER);
            }
            closeIfDue();
            grants.removeApplication(proposal.id());
            return new AccountResponses.Empty();
        });
    }

    public ServerResponse getMyApplications(String token) {
        return JsonExchange.respond(() -> {
            Account participant = sessions.participant(token);
            List<GrantResponses.Application> applications = grants.applications().stream()
                    .filter(application -> application.ownerLogin().equals(participant.login()))
                    .map(GrantService::view)
                    .toList();
            return new GrantResponses.Applications(applications);
        });
    }

    public ServerResponse listApplications(String token, String json) {
        return JsonExchange.respond(() -> {
            Account expert = sessions.expert(token);
            Set<String> selected = Inputs.directionFilter(json);
            if (!expert.directions().containsAll(selected)) {
                throw new RequestException(ErrorCode.INVALID_FILTER);
            }
            Set<String> directions = selected.isEmpty() ? expert.directions() : selected;
            List<GrantResponses.Application> applications = grants.applications().stream()
                    .filter(application -> !Collections.disjoint(application.directions(), directions))
                    .map(GrantService::view)
                    .toList();
            return new GrantResponses.Applications(applications);
        });
    }

    public ServerResponse rateApplication(String token, String json) {
        return JsonExchange.respond(() -> {
            Account expert = sessions.expert(token);
            var request = JsonExchange.read(json, GrantRequests.Score.class);
            Integer score = request.score();
            if (score == null || score < 1 || score > 5) {
                throw new RequestException(ErrorCode.INVALID_SCORE);
            }
            Proposal proposal = application(request.applicationId());
            if (Collections.disjoint(expert.directions(), proposal.directions())) {
                throw new RequestException(ErrorCode.OUTSIDE_EXPERTISE);
            }
            requireOpen();
            grants.saveRating(new Rating(proposal.id(), expert.login(), score));
            return new AccountResponses.Empty();
        });
    }

    public ServerResponse removeRating(String token, String json) {
        return JsonExchange.respond(() -> {
            Account expert = sessions.expert(token);
            Proposal proposal = application(JsonExchange.read(json, GrantRequests.ApplicationRef.class).applicationId());
            requireOpen();
            if (!grants.removeRating(proposal.id(), expert.login())) {
                throw new RequestException(ErrorCode.RATING_NOT_FOUND);
            }
            return new AccountResponses.Empty();
        });
    }

    public ServerResponse getMyRatings(String token) {
        return JsonExchange.respond(() -> {
            Account expert = sessions.expert(token);
            Map<UUID, Integer> scores = grants.ratings().stream()
                    .filter(rating -> rating.expertLogin().equals(expert.login()))
                    .collect(Collectors.toMap(Rating::applicationId, Rating::score));
            List<GrantResponses.RatedApplication> ratings = grants.applications().stream()
                    .filter(application -> scores.containsKey(application.id()))
                    .map(application -> new GrantResponses.RatedApplication(view(application), scores.get(application.id())))
                    .toList();
            return new GrantResponses.Ratings(ratings);
        });
    }

    public ServerResponse getResults(String token) {
        return JsonExchange.respond(() -> {
            sessions.require(token);
            closeIfDue();
            if (results == null) {
                throw new RequestException(ErrorCode.CONTEST_RUNNING);
            }
            return results;
        });
    }

    public void closeIfDue() {
        if (results == null && !clock.instant().isBefore(closesAt)) {
            results = GrantAllocator.allocate(closesAt, fund, threshold, grants.applications(), grants.ratings());
        }
    }

    private void requireOpen() {
        closeIfDue();
        if (results != null) {
            throw new RequestException(ErrorCode.CONTEST_CLOSED);
        }
    }

    private Proposal application(String id) {
        Proposal proposal = grants.findApplication(Inputs.applicationId(id));
        if (proposal == null) {
            throw new RequestException(ErrorCode.APPLICATION_NOT_FOUND);
        }
        return proposal;
    }

    private static GrantResponses.Application view(Proposal proposal) {
        return new GrantResponses.Application(proposal.id().toString(), proposal.title(),
                proposal.description(), proposal.directions(), proposal.amount());
    }
}
