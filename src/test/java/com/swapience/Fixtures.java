package com.swapience;

import com.swapience.entity.Admin;
import com.swapience.entity.Booking;
import com.swapience.entity.Student;
import com.swapience.entity.Wallet;
import com.swapience.util.PasswordHasher;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Builds entities for the tests that exercise one entity on its own.
 *
 * <p>The entity constructors take every field the approved design gives them, which is
 * right for the application but noisy in a test that only cares about two of those
 * fields. These builders fill the rest with sensible values so each test reads as the one
 * rule it is checking.</p>
 */
public final class Fixtures {

    /** The password every built account uses. */
    public static final String PASSWORD = "password1";

    private Fixtures() {
    }

    /**
     * Builds a verified student with an empty wallet.
     *
     * @param userId the id
     * @param name   the student's name
     * @param roll   the roll number, used for the address too
     * @return the student
     */
    public static Student student(final int userId, final String name, final String roll) {
        final Student student = new Student(userId, name, roll + "@students.au.edu.pk",
                PasswordHasher.hash(PASSWORD), 5, roll, "Creative Technologies",
                LocalDate.of(2026, 1, 15), new Wallet(userId));
        student.setVerified(true);
        return student;
    }

    /**
     * Builds a verified admin at the given level.
     *
     * @param userId the id
     * @param level  {@code SENIOR} or {@code MODERATOR}
     * @return the admin
     */
    public static Admin admin(final int userId, final String level) {
        final Admin admin = new Admin(userId, "Platform Office",
                "office" + userId + "@students.au.edu.pk", PasswordHasher.hash(PASSWORD),
                0, level);
        admin.setVerified(true);
        return admin;
    }

    /**
     * Builds a pending booking created at the moment this is called.
     *
     * @param bookingId   the id
     * @param listingId   the listing booked
     * @param learnerId   the learner
     * @param tutorId     the tutor
     * @param scheduledAt when the session is to run
     * @param minutes     how long it runs for
     * @return the booking
     */
    public static Booking booking(final int bookingId, final int listingId, final int learnerId,
                                  final int tutorId, final LocalDateTime scheduledAt,
                                  final int minutes) {
        return new Booking(bookingId, listingId, learnerId, tutorId, scheduledAt, minutes,
                LocalDateTime.now());
    }
}
