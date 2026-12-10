package com.swapience.repository;

import com.swapience.entity.Admin;
import com.swapience.entity.Student;
import com.swapience.entity.User;
import com.swapience.entity.Wallet;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Stores students and administrators in {@code users.csv}.
 *
 * <p>Both subclasses live in one file with a role column, which is how the inheritance in
 * the class diagram is written down flat. The column decides which class is rebuilt.</p>
 */
public class UserRepository extends CsvRepository<User> {

    /**
     * Creates the store.
     *
     * @param directory the folder holding the data files
     */
    public UserRepository(final String directory) {
        super(directory, "users.csv");
    }

    /*
     * The column each field sits in, in the order header() writes them. Named rather than
     * written as numbers at the point of use, because reading row.get(8) tells a reader
     * nothing, and a column inserted in the middle of the file would otherwise mean
     * finding and shifting every index by hand.
     */

    /** Column holding the user id. */
    private static final int ID = 0;

    /** Column holding STUDENT or ADMIN. */
    private static final int ROLE = 1;

    /** Column holding the name. */
    private static final int FULL_NAME = 2;

    /** Column holding the university address. */
    private static final int EMAIL = 3;

    /** Column holding the salted hash of the password. */
    private static final int PASSWORD_HASH = 4;

    /** Column holding the semester. */
    private static final int SEMESTER = 5;

    /** Column holding whether the address has been confirmed. */
    private static final int IS_VERIFIED = 6;

    /** Column holding the roll number. */
    private static final int STUDENT_ID = 7;

    /** Column holding the department. */
    private static final int DEPARTMENT = 8;

    /** Column holding the date the account was opened. */
    private static final int JOIN_DATE = 9;

    /** Column holding the wallet id. */
    private static final int WALLET_ID = 10;

    /** Column holding the spendable balance. */
    private static final int BALANCE = 11;

    /** Column holding the amount held against open bookings. */
    private static final int HELD_AMOUNT = 12;

    /** Column holding the administrator level, empty for a student. */
    private static final int ADMIN_LEVEL = 13;

    @Override
    protected long idOf(final User item) {
        return item.getUserId();
    }

    @Override
    protected String header() {
        return "user_id,role,full_name,email,password_hash,semester,is_verified,"
                + "student_id,department,join_date,wallet_id,balance,held_amount,admin_level";
    }

    @Override
    protected List<String> toRow(final User item) {
        if (item instanceof Student) {
            final Student s = (Student) item;
            return List.of(
                    String.valueOf(s.getUserId()), Student.ROLE, s.getFullName(), s.getEmail(),
                    s.getPasswordHash(), String.valueOf(s.getSemester()),
                    String.valueOf(s.isVerified()), s.getStudentId(), s.getDepartment(),
                    s.getJoinDate().toString(), String.valueOf(s.getWallet().getWalletId()),
                    String.valueOf(s.getWallet().getBalance()),
                    String.valueOf(s.getWallet().getHeldAmount()), "");
        }
        final Admin a = (Admin) item;
        return List.of(
                String.valueOf(a.getUserId()), Admin.ROLE, a.getFullName(), a.getEmail(),
                a.getPasswordHash(), String.valueOf(a.getSemester()),
                String.valueOf(a.isVerified()), "", "", "", "", "", "", a.getAdminLevel());
    }

    @Override
    protected User fromRow(final List<String> row) {
        final int id = Integer.parseInt(row.get(ID));
        final String role = row.get(ROLE).toUpperCase(Locale.ROOT);
        final User user;
        if (Admin.ROLE.equals(role)) {
            user = new Admin(id, row.get(FULL_NAME), row.get(EMAIL), row.get(PASSWORD_HASH),
                    Integer.parseInt(row.get(SEMESTER)), row.get(ADMIN_LEVEL));
        } else {
            final Wallet wallet = new Wallet(Integer.parseInt(row.get(WALLET_ID)),
                    Double.parseDouble(row.get(BALANCE)),
                    Double.parseDouble(row.get(HELD_AMOUNT)));
            user = new Student(id, row.get(FULL_NAME), row.get(EMAIL), row.get(PASSWORD_HASH),
                    Integer.parseInt(row.get(SEMESTER)), row.get(STUDENT_ID),
                    row.get(DEPARTMENT), LocalDate.parse(row.get(JOIN_DATE)), wallet);
        }
        user.setVerified(Boolean.parseBoolean(row.get(IS_VERIFIED)));
        return user;
    }

    /**
     * Finds a user by university address, requirement FR3.
     *
     * @param email the address, in any case
     * @return the user, or empty when no account uses that address
     */
    public Optional<User> findByEmail(final String email) {
        if (email == null) {
            return Optional.empty();
        }
        final String wanted = email.trim().toLowerCase(Locale.ROOT);
        return findAll().stream().filter(u -> u.getEmail().equals(wanted)).findFirst();
    }

    /**
     * Returns every student account.
     *
     * @return the students
     */
    public List<Student> findStudents() {
        return findAll().stream()
                .filter(Student.class::isInstance)
                .map(Student.class::cast)
                .toList();
    }
}
