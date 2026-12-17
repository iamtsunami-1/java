package academy.tochkavhoda.competition.dao;

import academy.tochkavhoda.competition.model.Proposal;
import academy.tochkavhoda.competition.model.Rating;

import java.util.List;
import java.util.UUID;

public interface GrantDao {
    void addApplications(List<Proposal> proposals);
    Proposal findApplication(UUID id);
    List<Proposal> applications();
    void removeApplication(UUID id);
    void saveRating(Rating rating);
    boolean removeRating(UUID id, String login);
    void removeRatings(String login);
    List<Rating> ratings();
}
