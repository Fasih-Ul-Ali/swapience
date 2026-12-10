package com.swapience.control;

import com.swapience.entity.ProfileData;
import com.swapience.entity.Student;
import com.swapience.entity.User;
import com.swapience.entity.Wallet;
import com.swapience.exception.InvalidEmailDomainException;
import com.swapience.exception.SwapienceException;
import com.swapience.pattern.observer.ModelEvent;
import com.swapience.pattern.observer.ModelEventType;
import com.swapience.pattern.observer.Observable;
import com.swapience.repository.DataStore;
import com.swapience.util.PasswordHasher;
import com.swapience.util.Validation;
import java.time.LocalDate;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Opens accounts and signs students in, requirements FR1, FR2 and FR3.
 *
 * <p>Holds the rule that only an Air University address may hold an account, and gives
 * every new student a wallet, because a student with no wallet could not book anything.</p>
 */
public class AuthController extends Observable {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(AuthController.class.getName());

    /** Every store. */
    private final DataStore store;

    /** Used to welcome a new student, requirement FR17. */
    private final NotificationService notifications;

    /** The user currently signed in, or null. */
    private Optional<User> signedIn = Optional.empty();

    /**
     * Creates the controller.
     *
     * @param store         every store
     * @param notifications the notification service
     */
    public AuthController(final DataStore store, final NotificationService notifications) {
        this.store = Validation.requireNotNull(store, "Store");
        this.notifications = Validation.requireNotNull(notifications, "Notifications");
    }

    /**
     * Opens an account and gives it a wallet, requirement FR1.
     *
     * <p><b>Preconditions.</b> The name and password are not empty, the address ends with
     * the university domain, and no account already uses that address.</p>
     *
     * <p><b>Postconditions.</b> A student exists with that address, holds an empty wallet,
     * is not yet verified, and the password itself appears nowhere in the stored data. If
     * any precondition fails nothing is created, so a refused registration leaves no half
     * built account behind.</p>
     *
     * @param data the details typed on the registration screen
     * @return true when the account was opened
     * @throws InvalidEmailDomainException when the address is outside the university
     * @throws SwapienceException          when the address is already in use
     */
    public boolean register(final ProfileData data) throws SwapienceException {
        Validation.requireNotNull(data, "Registration details");
        final String address = Validation.requireUniversityEmail(data.getEmail());
        if (store.users().findByEmail(address).isPresent()) {
            throw new SwapienceException("An account already uses " + address + ".");
        }
        if (data.getPassword().length == 0) {
            throw new SwapienceException("Choose a password.");
        }

        final int userId = (int) store.userIds().next();
        final Wallet wallet = new Wallet((int) store.walletIds().next());
        final Student student = new Student(userId, data.getFullName(), address,
                PasswordHasher.hash(data.getPassword()), data.getSemester(),
                rollNumberFrom(address), data.getDepartment(), LocalDate.now(), wallet);
        store.users().save(student);

        assert store.users().findByEmail(address).isPresent()
                : "A registration was accepted but not stored.";
        assert !student.isVerified() : "A new account must start unverified.";
        LOG.log(Level.INFO, "Opened an account for {0}.", address);
        notifications.send(student, "Welcome to Swapience. Verify your email to start booking.");
        fireEvent(new ModelEvent(ModelEventType.SESSION_CHANGED, student, "Account created."));
        return true;
    }

    /**
     * Signs a user in, requirement FR3.
     *
     * @param email the university address
     * @param pwd   the password typed on the login screen
     * @return the user who signed in
     * @throws SwapienceException when the details do not match a verified account
     */
    public User authenticate(final String email, final String pwd) throws SwapienceException {
        final Optional<User> found = store.users().findByEmail(email);
        if (found.isEmpty() || !found.get().login(email, pwd)) {
            // The same message either way, so the screen does not reveal which addresses
            // have accounts.
            LOG.log(Level.WARNING, "A sign in was refused for {0}.", email);
            throw new SwapienceException(
                    "That email and password do not match a verified account.");
        }
        final User user = found.get();
        signedIn = Optional.of(user);
        LOG.log(Level.INFO, "{0} signed in.", user.getEmail());
        fireEvent(new ModelEvent(ModelEventType.SESSION_CHANGED, user, "Signed in."));
        return user;
    }

    /**
     * Marks an address as verified, standing in for opening the emailed link, FR2.
     *
     * @param email the address on the link
     * @return true when an account was verified by this call
     */
    public boolean verifyStudentEmail(final String email) {
        final Optional<User> found = store.users().findByEmail(email);
        if (found.isEmpty() || found.get().isVerified()) {
            return false;
        }
        found.get().setVerified(true);
        store.users().save(found.get());
        LOG.log(Level.INFO, "{0} is now verified.", found.get().getEmail());
        notifications.send(found.get(), "Your email is verified. You can book a session now.");
        fireEvent(new ModelEvent(ModelEventType.SESSION_CHANGED, found.get(), "Email verified."));
        return true;
    }

    /** Signs the current user out. */
    public void logout() {
        signedIn.ifPresent(user -> {
            user.logout();
            LOG.log(Level.INFO, "{0} signed out.", user.getEmail());
        });
        signedIn = Optional.empty();
        fireEvent(new ModelEvent(ModelEventType.SESSION_CHANGED, null, "Signed out."));
    }

    /**
     * Returns the user currently signed in.
     *
     * @return the user, or empty when nobody is signed in
     */
    public Optional<User> currentUser() {
        return signedIn;
    }

    private String rollNumberFrom(final String address) {
        final String local = address.substring(0, address.indexOf('@'));
        return local.isEmpty() ? address : local;
    }
}
