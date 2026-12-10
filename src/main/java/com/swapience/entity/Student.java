package com.swapience.entity;

import com.swapience.util.Validation;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A student account, which can act as a learner and, through a tutor profile, as a tutor.
 *
 * <p>Tutor and learner are deliberately not subclasses. The same student is a tutor in
 * one booking and a learner in another, and an object cannot change its class while it
 * runs, so teaching is a {@link TutorProfile} the student may own rather than a type.</p>
 */
public class Student extends User {

    /** The role string this kind of account answers with. */
    public static final String ROLE = "STUDENT";

    /** University roll number, for example 242189. */
    private final String studentId;

    /** The department the student belongs to. */
    private String department;

    /** When the account was opened. */
    private final LocalDate joinDate;

    /** The wallet, created with the account and deleted with it. */
    private final Wallet wallet;

    /** The tutor profile, if the student has chosen to teach. */
    private TutorProfile tutorProfile;

    /** Bookings where this student is the learner. */
    private final List<Booking> bookings = new ArrayList<>();

    /**
     * Creates a student.
     *
     * @param userId       positive identifier
     * @param fullName     the name shown to other students
     * @param email        university address
     * @param passwordHash the stored form of the password
     * @param semester     the semester the student is in
     * @param studentId    the roll number
     * @param department   the department
     * @param joinDate     when the account was opened
     * @param wallet       the wallet that belongs to this account
     */
    public Student(final int userId, final String fullName, final String email,
                   final String passwordHash, final int semester, final String studentId,
                   final String department, final LocalDate joinDate, final Wallet wallet) {
        super(userId, fullName, email, passwordHash, semester);
        this.studentId = Validation.requireText(studentId, "Student id");
        this.department = department == null ? "" : department.trim();
        this.joinDate = Validation.requireNotNull(joinDate, "Join date");
        this.wallet = Validation.requireNotNull(wallet, "Wallet");
    }

    @Override
    public String getRole() {
        return ROLE;
    }

    /**
     * Turns this account into a tutor profile, requirement FR4.
     *
     * <p>Calling it twice returns the profile that already exists, so a student cannot end
     * up with two profiles and two different ratings.</p>
     *
     * @return the tutor profile, never null
     */
    public TutorProfile becomeTutor() {
        if (tutorProfile == null) {
            tutorProfile = new TutorProfile(getUserId(), getFullName() + " teaches", "",
                    TutorProfile.STARTING_RATE);
        }
        return tutorProfile;
    }

    /**
     * Returns the bookings where this student is the learner, newest first.
     *
     * @return the bookings, which cannot be changed through this list
     */
    public List<Booking> viewBookings() {
        final List<Booking> copy = new ArrayList<>(bookings);
        copy.sort((first, second) -> second.getCreatedAt().compareTo(first.getCreatedAt()));
        return Collections.unmodifiableList(copy);
    }

    /**
     * Records a booking this student made as the learner.
     *
     * @param booking the booking, not null
     */
    public void addBooking(final Booking booking) {
        bookings.add(Validation.requireNotNull(booking, "Booking"));
    }

    /**
     * Returns the roll number.
     *
     * @return the student id
     */
    public String getStudentId() {
        return studentId;
    }

    /**
     * Returns the department.
     *
     * @return the department, never null
     */
    public String getDepartment() {
        return department;
    }

    /**
     * Changes the department.
     *
     * @param department the new department
     */
    public void setDepartment(final String department) {
        this.department = department == null ? "" : department.trim();
    }

    /**
     * Returns when the account was opened.
     *
     * @return the join date
     */
    public LocalDate getJoinDate() {
        return joinDate;
    }

    /**
     * Returns the wallet that belongs to this account.
     *
     * @return the wallet, never null
     */
    public Wallet getWallet() {
        return wallet;
    }

    /**
     * Returns the tutor profile, which is null until the student chooses to teach.
     *
     * @return the tutor profile or null
     */
    public TutorProfile getTutorProfile() {
        return tutorProfile;
    }

    /**
     * Attaches a tutor profile loaded from file.
     *
     * @param tutorProfile the profile
     */
    public void setTutorProfile(final TutorProfile tutorProfile) {
        this.tutorProfile = tutorProfile;
    }
}
