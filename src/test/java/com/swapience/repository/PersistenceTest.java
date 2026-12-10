package com.swapience.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.swapience.TestFixture;
import com.swapience.entity.Booking;
import com.swapience.entity.BookingStatus;
import com.swapience.entity.Review;
import com.swapience.entity.Student;
import com.swapience.entity.TutorProfile;
import com.swapience.entity.User;
import com.swapience.pattern.adapter.DemoPaymentGateway;
import com.swapience.pattern.facade.SwapienceFacade;
import com.swapience.pattern.singleton.AppConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests that the platform can be closed and opened again without losing anything.
 *
 * <p>The files are plain comma separated text, so these tests do what a marker or a
 * curious student would do: close the platform, open it again from the same folder, and
 * check that the object graph came back. Relationships are the part that is easy to get
 * wrong, because a file can only hold an id, so each test below checks that an object
 * reached through another object is there, not only that the row was read.</p>
 */
public class PersistenceTest {

    /** Amounts are compared to the paisa. */
    private static final double EXACT = 0.005d;

    /** A platform with an approved tutor, a listing and a funded learner. */
    private TestFixture fixture;

    @Before
    public void setUp() throws Exception {
        fixture = TestFixture.ready();
    }

    private SwapienceFacade reopen() throws IOException {
        fixture.facade().store().saveAll();
        final SwapienceFacade reopened = new SwapienceFacade(
                new DataStore(fixture.directory().toString()), new DemoPaymentGateway(),
                AppConfig.getInstance());
        reopened.store().loadAll();
        return reopened;
    }

    @Test
    public void savingWritesAFilePerKindOfRecord() throws Exception {
        fixture.facade().store().saveAll();
        final List<String> names = Files.list(fixture.directory())
                .map(path -> path.getFileName().toString()).sorted().toList();
        assertTrue("there should be a users file, found " + names,
                names.contains("users.csv"));
        assertTrue(names.contains("bookings.csv"));
        assertTrue(names.contains("listings.csv"));
        assertTrue("every file should end in .csv, found " + names,
                names.stream().allMatch(name -> name.endsWith(".csv")));
    }

    @Test
    public void usersComeBack() throws Exception {
        final Optional<User> found = reopen().store().users()
                .findByEmail("242101@students.au.edu.pk");
        assertTrue(found.isPresent());
        assertEquals("Ayesha Khan", found.get().getFullName());
    }

    @Test
    public void aStudentCanStillSignInAfterARestart() throws Exception {
        final SwapienceFacade reopened = reopen();
        final User user = reopened.auth().authenticate("242101@students.au.edu.pk",
                TestFixture.PASSWORD);
        assertEquals("Ayesha Khan", user.getFullName());
    }

    @Test
    public void balancesComeBack() throws Exception {
        final Student learner = (Student) reopen().store().users()
                .findByEmail("242102@students.au.edu.pk").orElseThrow(AssertionError::new);
        assertEquals(2000.0d, learner.getWallet().getBalance(), EXACT);
    }

    @Test
    public void heldMoneyComesBackAsHeldRatherThanAsSpendable() throws Exception {
        final Booking booking = fixture.facade().bookings().createBooking(fixture.listing(),
                fixture.learner(), LocalDateTime.now().plusDays(3), null);
        final Student learner = (Student) reopen().store().users()
                .findByEmail("242102@students.au.edu.pk").orElseThrow(AssertionError::new);
        assertEquals(1700.0d, learner.getWallet().getBalance(), EXACT);
        assertEquals(300.0d, learner.getWallet().getHeldAmount(), EXACT);
    }

    @Test
    public void aTutorProfileIsReattachedToItsStudent() throws Exception {
        final Student tutor = (Student) reopen().store().users()
                .findByEmail("242101@students.au.edu.pk").orElseThrow(AssertionError::new);
        final TutorProfile profile = tutor.getTutorProfile();
        assertTrue("the profile should be reattached to the student", profile != null);
        assertEquals(TutorProfile.STATUS_APPROVED, profile.getStatus());
    }

    @Test
    public void aListingIsReattachedToItsProfile() throws Exception {
        final SwapienceFacade reopened = reopen();
        final TutorProfile profile = reopened.store().profiles()
                .findById(fixture.profile().getProfileId()).orElseThrow(AssertionError::new);
        assertEquals(1, profile.getListings().size());
        assertEquals("UI and UX with Figma", profile.getListings().get(0).getTitle());
    }

    @Test
    public void aBookingKeepsItsPaymentAcrossARestart() throws Exception {
        final Booking booking = fixture.facade().bookings().createBooking(fixture.listing(),
                fixture.learner(), LocalDateTime.now().plusDays(3), null);
        final Booking reloaded = reopen().store().bookings()
                .findById(booking.getBookingId()).orElseThrow(AssertionError::new);
        assertTrue("the payment should be reattached", reloaded.getPayment() != null);
        assertEquals(300.0d, reloaded.getPayment().getAmount(), EXACT);
        assertEquals(BookingStatus.CONFIRMED, reloaded.getStatus());
    }

    @Test
    public void aBookingKeepsItsReviewAcrossARestart() throws Exception {
        final Booking booking = fixture.facade().bookings().createBooking(fixture.listing(),
                fixture.learner(), LocalDateTime.now().plusDays(3), null);
        fixture.facade().bookings().startSession(booking);
        fixture.facade().bookings().completeSession(booking);
        fixture.facade().bookings().confirmDelivery(booking);
        fixture.facade().reviews().postReview(booking, new Review(
                (int) fixture.facade().store().reviewIds().next(), booking.getBookingId(), 5,
                "Patient and clear."));

        final Booking reloaded = reopen().store().bookings()
                .findById(booking.getBookingId()).orElseThrow(AssertionError::new);
        assertTrue("the review should be reattached", reloaded.getReview() != null);
        assertEquals(5, reloaded.getReview().getRating());
    }

    @Test
    public void aSwapOfferComesBackAttachedToItsBooking() throws Exception {
        final Booking booking = fixture.facade().bookings().createBooking(fixture.listing(),
                fixture.learner(), LocalDateTime.now().plusDays(3), "Arduino basics");
        final Booking reloaded = reopen().store().bookings()
                .findById(booking.getBookingId()).orElseThrow(AssertionError::new);
        assertTrue("the offer should be reattached", reloaded.getSwapOffer() != null);
        assertEquals("Arduino basics", reloaded.getSwapOffer().getOfferedSkill());
    }

    @Test
    public void idsCarryOnFromWhereTheyLeftOffRatherThanStartingAgain() throws Exception {
        final Booking before = fixture.facade().bookings().createBooking(fixture.listing(),
                fixture.learner(), LocalDateTime.now().plusDays(3), null);
        final SwapienceFacade reopened = reopen();
        final Student learner = (Student) reopened.store().users()
                .findByEmail("242102@students.au.edu.pk").orElseThrow(AssertionError::new);
        final Booking after = reopened.bookings().createBooking(
                reopened.store().listings().findById(fixture.listing().getListingId())
                        .orElseThrow(AssertionError::new), learner,
                LocalDateTime.now().plusDays(8), null);
        assertTrue("a new booking must not reuse an id, " + before.getBookingId() + " and "
                + after.getBookingId(), after.getBookingId() > before.getBookingId());
    }

    @Test
    public void openingAFolderThatDoesNotExistYet_startsAnEmptyPlatform() throws Exception {
        final Path fresh = Files.createTempDirectory("swapience-fresh").resolve("nested");
        final DataStore store = new DataStore(fresh.toString());
        store.loadAll();
        assertEquals(0, store.users().count());
    }

    @Test
    public void aDamagedRowIsSkippedRatherThanStoppingTheLoad() throws Exception {
        fixture.facade().store().saveAll();
        final Path users = fixture.directory().resolve("users.csv");
        final List<String> rows = Files.readAllLines(users);
        rows.add("this,row,is,not,a,user");
        Files.write(users, rows);

        final DataStore store = new DataStore(fixture.directory().toString());
        store.loadAll();
        assertEquals("the two good rows should still load", 2, store.users().count());
    }

    @Test
    public void aFieldHoldingACommaSurvivesTheRoundTrip() throws Exception {
        fixture.listing().setDescription("Frames, components, and auto layout.");
        final var reloaded = reopen().store().listings()
                .findById(fixture.listing().getListingId()).orElseThrow(AssertionError::new);
        assertEquals("Frames, components, and auto layout.", reloaded.getDescription());
    }

    @Test
    public void savingTwice_leavesNoTemporaryFilesBehind() throws Exception {
        fixture.facade().store().saveAll();
        fixture.facade().store().saveAll();
        final List<String> leftovers = Files.list(fixture.directory())
                .map(path -> path.getFileName().toString())
                .filter(name -> name.endsWith(".tmp"))
                .toList();
        assertTrue("an atomic write should clean up after itself, found " + leftovers,
                leftovers.isEmpty());
    }
}
