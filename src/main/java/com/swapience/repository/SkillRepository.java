package com.swapience.repository;

import com.swapience.entity.Skill;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Stores the shared skill catalogue in {@code skills.csv}. */
public class SkillRepository extends CsvRepository<Skill> {

    /**
     * Creates the store.
     *
     * @param directory the folder holding the data files
     */
    public SkillRepository(final String directory) {
        super(directory, "skills.csv");
    }

    /*
     * The column each field sits in, in the order header() writes them. Named so
     * that a reader can see which field is being read, and so that inserting a
     * column does not mean shifting numbers by hand across the class.
     */

    /** Column holding the skill id. */
    private static final int SKILL_ID = 0;

    /** Column holding the title. */
    private static final int TITLE = 1;

    /** Column holding the category. */
    private static final int CATEGORY = 2;

    /** Column holding the level. */
    private static final int LEVEL = 3;
    @Override
    protected long idOf(final Skill item) {
        return item.getSkillId();
    }

    @Override
    protected String header() {
        return "skill_id,title,category,level";
    }

    @Override
    protected List<String> toRow(final Skill item) {
        return List.of(String.valueOf(item.getSkillId()), item.getTitle(),
                item.getCategory(), item.getLevel());
    }

    @Override
    protected Skill fromRow(final List<String> row) {
        return new Skill(Integer.parseInt(row.get(SKILL_ID)), row.get(TITLE),
                row.get(CATEGORY), row.get(LEVEL));
    }

    /**
     * Finds a skill by name, ignoring case.
     *
     * @param title the name to look for
     * @return the skill, or empty when the catalogue does not hold it
     */
    public Optional<Skill> findByTitle(final String title) {
        if (title == null) {
            return Optional.empty();
        }
        final String wanted = title.trim().toLowerCase(Locale.ROOT);
        return findAll().stream()
                .filter(s -> s.getTitle().toLowerCase(Locale.ROOT).equals(wanted))
                .findFirst();
    }
}
