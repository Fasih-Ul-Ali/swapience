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

    /*
     * The column each field sits in, in the order header() writes them. Named so
     * that a reader can see which field is being read, and so that inserting a
     * column does not mean shifting numbers by hand across the class.
     */

    /** Column holding the profile id. */
    private static final int PROFILE_ID = 0;

    /** Column holding the headline. */
    private static final int HEADLINE = 1;

    /** Column holding the bio. */
    private static final int BIO = 2;

    /** Column holding the hourly rate. */
    private static final int HOURLY_RATE = 3;

    /** Column holding the average rating. */
    private static final int AVERAGE_RATING = 4;

    /** Column holding the total sessions. */
    private static final int TOTAL_SESSIONS = 5;

    /** Column holding the status. */
    private static final int STATUS = 6;

    /**
     * Column holding the skill ids, separated by spaces rather than commas, because a
     * comma is what separates one field from the next in the file itself.
     */
    private static final int SKILL_IDS = 7;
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
        final TutorProfile profile = new TutorProfile(
                Integer.parseInt(row.get(PROFILE_ID)), row.get(HEADLINE),
                row.get(BIO), Double.parseDouble(row.get(HOURLY_RATE)));
        profile.setAverageRating(Double.parseDouble(row.get(AVERAGE_RATING)));
        profile.setTotalSessions(Integer.parseInt(row.get(TOTAL_SESSIONS)));
        profile.setStatus(row.get(STATUS));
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
        if (row.size() <= SKILL_IDS || row.get(SKILL_IDS).isBlank()) {
            return List.of();
        }
        return java.util.Arrays.stream(row.get(SKILL_IDS).trim().split("\\s+"))
                .map(Integer::valueOf)
                .toList();
    }
}
