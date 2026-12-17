package academy.tochkavhoda.competition.model;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

public record Proposal(UUID id, String ownerLogin, String title, String description,
                       Set<String> directions, BigDecimal amount) {}
