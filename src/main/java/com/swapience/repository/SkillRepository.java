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
        return new Skill(Integer.parseInt(row.get(0)), row.get(1), row.get(2), row.get(3));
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
