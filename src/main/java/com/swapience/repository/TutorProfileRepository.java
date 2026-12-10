package com.swapience.repository;

import com.swapience.entity.TutorProfile;
import java.util.List;

/** Stores the teaching side of student accounts in {@code tutor_profiles.csv}. */
public class TutorProfileRepository extends CsvRepository<TutorProfile> {

    /**
     * Creates the store.
     *
     * @param directory the folder holding the data files
     */
    public TutorProfileRepository(final String directory) {
        super(directory, "tutor_profiles.csv");
    }

    @Override
    protected long idOf(final TutorProfile item) {
        return item.getProfileId();
    }

    @Override
    protected String header() {
        return "profile_id,headline,bio,hourly_rate,average_rating,total_sessions,status,skill_ids";
    }

    @Override
    protected List<String> toRow(final TutorProfile item) {
        final StringBuilder skills = new StringBuilder();
        item.getSkills().forEach(s -> skills.append(skills.length() == 0 ? "" : " ")
                .append(s.getSkillId()));
        return List.of(
                String.valueOf(item.getProfileId()), item.getHeadline(), item.getBio(),
                String.valueOf(item.getHourlyRate()), String.valueOf(item.getAverageRating()),
                String.valueOf(item.getTotalSessions()), item.getStatus(), skills.toString());
    }

    @Override
    protected TutorProfile fromRow(final List<String> row) {
        final TutorProfile profile = new TutorProfile(Integer.parseInt(row.get(0)), row.get(1),
                row.get(2), Double.parseDouble(row.get(3)));
        profile.setAverageRating(Double.parseDouble(row.get(4)));
        profile.setTotalSessions(Integer.parseInt(row.get(5)));
        profile.setStatus(row.get(6));
        return profile;
    }

    /**
     * Returns the skill identifiers stored against a profile, so the loader can reattach
     * the shared skill objects after both files are read.
     *
     * @param row the row as read from the file
     * @return the skill identifiers
     */
    public static List<Integer> skillIdsIn(final List<String> row) {
        if (row.size() < 8 || row.get(7).isBlank()) {
            return List.of();
        }
        return java.util.Arrays.stream(row.get(7).trim().split("\\s+"))
                .map(Integer::valueOf)
                .toList();
    }
}
