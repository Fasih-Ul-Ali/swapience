package com.swapience.entity;

import com.swapience.util.Validation;
import java.util.Objects;

/**
 * Something a student can teach, drawn from a catalogue shared across the platform.
 *
 * <p>Aggregated rather than composed by {@link TutorProfile}: the skill Java still exists
 * after a tutor deletes their profile, which is why the diagram uses a hollow diamond.</p>
 */
public class Skill {

    /** Identifier, unique across skills. */
    private final int skillId;

    /** The name learners search for. */
    private final String title;

    /** The group the skill belongs to, for example Programming. */
    private final String category;

    /** How advanced the teaching is, for example Beginner. */
    private final String level;

    /**
     * Creates a skill.
     *
     * @param skillId  positive identifier
     * @param title    the name learners search for
     * @param category the group the skill belongs to
     * @param level    how advanced the teaching is
     */
    public Skill(final int skillId, final String title, final String category, final String level) {
        if (skillId <= 0) {
            throw new IllegalArgumentException(
                    "Skill id must be positive but was " + skillId + ".");
        }
        this.skillId = skillId;
        this.title = Validation.requireText(title, "Skill title");
        this.category = Validation.requireText(category, "Category");
        this.level = level == null ? "Any" : level.trim();
    }

    /**
     * Returns the name learners search for.
     *
     * @return the title
     */
    public String getTitle() {
        return title;
    }

    /**
     * Returns the identifier.
     *
     * @return the skill id
     */
    public int getSkillId() {
        return skillId;
    }

    /**
     * Returns the group the skill belongs to.
     *
     * @return the category
     */
    public String getCategory() {
        return category;
    }

    /**
     * Returns how advanced the teaching is.
     *
     * @return the level
     */
    public String getLevel() {
        return level;
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Skill)) {
            return false;
        }
        return skillId == ((Skill) other).skillId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(skillId);
    }

    @Override
    public String toString() {
        return title;
    }
}
