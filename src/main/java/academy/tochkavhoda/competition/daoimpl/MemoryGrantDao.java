package academy.tochkavhoda.competition.daoimpl;

import academy.tochkavhoda.competition.dao.GrantDao;
import academy.tochkavhoda.competition.database.Database;
import academy.tochkavhoda.competition.model.Proposal;
import academy.tochkavhoda.competition.model.Rating;

import java.util.List;
import java.util.UUID;

public final class MemoryGrantDao implements GrantDao {
    private final Database database = Database.getInstance();
    private final UUID contestId;

    public MemoryGrantDao(UUID contestId) {
        this.contestId = contestId;
    }

    @Override
    public void addApplications(List<Proposal> proposals) {
        database.addApplications(contestId, proposals);
    }

    @Override
    public Proposal findApplication(UUID id) {
        return database.findApplication(contestId, id);
    }

    @Override
    public List<Proposal> applications() {
        return database.applications(contestId);
    }

    @Override
    public void removeApplication(UUID id) {
        database.removeApplication(contestId, id);
    }

    @Override
    public void saveRating(Rating rating) {
        database.saveRating(contestId, rating);
    }

    @Override
    public boolean removeRating(UUID id, String login) {
        return database.removeRating(contestId, id, login);
    }

    @Override
    public void removeRatings(String login) {
        database.removeRatings(contestId, login);
    }

    @Override
    public List<Rating> ratings() {
        return database.ratings(contestId);
    }
}
