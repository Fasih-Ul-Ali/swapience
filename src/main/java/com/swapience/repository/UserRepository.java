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
        final int id = Integer.parseInt(row.get(0));
        final String role = row.get(1).toUpperCase(Locale.ROOT);
        final User user;
        if (Admin.ROLE.equals(role)) {
            user = new Admin(id, row.get(2), row.get(3), row.get(4),
                    Integer.parseInt(row.get(5)), row.get(13));
        } else {
            final Wallet wallet = new Wallet(Integer.parseInt(row.get(10)),
                    Double.parseDouble(row.get(11)), Double.parseDouble(row.get(12)));
            user = new Student(id, row.get(2), row.get(3), row.get(4),
                    Integer.parseInt(row.get(5)), row.get(7), row.get(8),
                    LocalDate.parse(row.get(9)), wallet);
        }
        user.setVerified(Boolean.parseBoolean(row.get(6)));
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
