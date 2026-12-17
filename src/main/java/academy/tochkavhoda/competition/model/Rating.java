package academy.tochkavhoda.competition.model;

import java.util.UUID;

public record Rating(UUID applicationId, String expertLogin, int score) {}
