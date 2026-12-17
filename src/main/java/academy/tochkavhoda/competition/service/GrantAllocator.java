package academy.tochkavhoda.competition.service;

import academy.tochkavhoda.competition.dto.response.GrantResponses;
import academy.tochkavhoda.competition.model.Proposal;
import academy.tochkavhoda.competition.model.Rating;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

final class GrantAllocator {
    private GrantAllocator() {}

    static GrantResponses.Results allocate(Instant closesAt, BigDecimal fund, BigDecimal threshold,
                                           List<Proposal> applications, List<Rating> ratings) {
        Map<UUID, Average> averages = new HashMap<>();
        for (Rating rating : ratings) {
            averages.merge(rating.applicationId(), new Average(rating.score(), 1), Average::add);
        }

        Map<Rank, List<Proposal>> ranking = new TreeMap<>();
        for (Proposal proposal : applications) {
            Average average = averages.get(proposal.id());
            if (average != null && average.above(threshold)) {
                Rank rank = new Rank(average, proposal.amount());
                ranking.computeIfAbsent(rank, ignored -> new ArrayList<>()).add(proposal);
            }
        }

        BigDecimal remaining = fund;
        List<GrantResponses.Award> awards = new ArrayList<>();
        for (var entry : ranking.entrySet()) {
            List<Proposal> tied = entry.getValue();
            Collections.shuffle(tied);
            for (Proposal proposal : tied) {
                if (proposal.amount().compareTo(remaining) <= 0) {
                    remaining = remaining.subtract(proposal.amount());
                    awards.add(new GrantResponses.Award(proposal.id().toString(), proposal.amount(),
                            entry.getKey().average().decimalValue()));
                }
            }
        }
        return new GrantResponses.Results(closesAt.toString(), fund, threshold, remaining, List.copyOf(awards));
    }

    private record Rank(Average average, BigDecimal amount) implements Comparable<Rank> {
        @Override
        public int compareTo(Rank other) {
            int byAverageDescending = other.average.compareTo(average);
            return byAverageDescending == 0 ? amount.compareTo(other.amount) : byAverageDescending;
        }
    }

    private record Average(long sum, long count) {
        Average add(Average other) {
            return new Average(sum + other.sum, count + other.count);
        }

        int compareTo(Average other) {
            // Сравниваем дроби без округления, включая средние с разным числом оценок.
            BigDecimal left = BigDecimal.valueOf(sum).multiply(BigDecimal.valueOf(other.count));
            BigDecimal right = BigDecimal.valueOf(other.sum).multiply(BigDecimal.valueOf(count));
            return left.compareTo(right);
        }

        boolean above(BigDecimal threshold) {
            return BigDecimal.valueOf(sum).compareTo(threshold.multiply(BigDecimal.valueOf(count))) > 0;
        }

        BigDecimal decimalValue() {
            return BigDecimal.valueOf(sum).divide(BigDecimal.valueOf(count), MathContext.DECIMAL128);
        }
    }
}
