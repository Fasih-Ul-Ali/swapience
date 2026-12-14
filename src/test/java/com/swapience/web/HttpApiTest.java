package com.swapience.web;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.swapience.TestFixture;
import com.swapience.entity.Admin;
import com.swapience.entity.Booking;
import com.swapience.entity.Student;
import com.swapience.util.PasswordHasher;
import java.util.HashMap;
import java.util.Map;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests the web API against the same platform the Swing screens drive.
 *
 * <p>The point of these is not that JSON comes back. It is that the browser cannot get
 * round a single rule by going through HTTP instead of through a window: a short wallet
 * is still refused, a taken slot is still refused, a student still cannot reach the
 * administration screen, and the money still only moves on confirmation. If the web layer
 * had quietly reimplemented any of that, these tests would pass while the two front ends
 * disagreed with each other, so each one checks the controller's own message or the
 * wallet figures rather than just the status code.</p>
 *
 * <p>No socket is opened. {@link HttpApi} is deliberately free of HTTP so that it can be
 * driven directly, which is what makes this a unit test rather than an integration one.</p>
 */
public class HttpApiTest {

    /** Amounts are compared to the paisa. */
    private static final double EXACT = 0.005d;

    /** A platform with an approved tutor, a listing and a learner holding PKR 2000. */
    private TestFixture fixture;

    /** The API under test. */
    private HttpApi api;

    /** The learner's id, as a signed in browser would carry it. */
    private int learnerId;

    /** The tutor's id. */
    private int tutorId;

    @Before
    public void setUp() throws Exception {
        fixture = TestFixture.ready();
        api = new HttpApi(fixture.facade());
        learnerId = fixture.learner().getUserId();
        tutorId = fixture.tutor().getUserId();
    }

    private static Map<String, String> fields(final String... pairs) {
        final Map<String, String> map = new HashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
        return map;
    }

    private ApiResult get(final String path, final int userId) {
        return api.handle("GET", path, fields(), fields(), userId);
    }

    private ApiResult post(final String path, final int userId, final String... form) {
        return api.handle("POST", path, fields(), fields(form), userId);
    }

    private ApiResult book(final String... form) {
        return post("/api/bookings", learnerId, form);
    }

    // ------------------------------------------------------------- signing in

    @Test
    public void anUnknownEndpoint_isNotFound() {
        assertEquals(404, get("/api/nonsense", 0).getStatus());
    }

    @Test
    public void login_withTheRightPassword_returnsTheStudent() {
        final ApiResult result = post("/api/login", 0,
                "email", "242102@students.au.edu.pk", "password", TestFixture.PASSWORD);
        assertTrue(result.isOk());
        assertTrue(result.getBody().contains("Bilal Ahmed"));
    }

    @Test
    public void login_withTheWrongPassword_isRefusedWithTheControllersMessage() {
        final ApiResult result = post("/api/login", 0,
                "email", "242102@students.au.edu.pk", "password", "wrongpass");
        assertEquals(400, result.getStatus());
        assertTrue(result.getBody().contains("do not match a verified account"));
    }

    @Test
    public void register_withAnotherDomain_isRefused() {
        final ApiResult result = post("/api/register", 0, "name", "Outsider",
                "email", "someone@gmail.com", "password", "password1",
                "semester", "5", "department", "Design");
        assertEquals(400, result.getStatus());
        assertTrue("the domain rule should be the reason: " + result.getBody(),
                result.getBody().contains("students.au.edu.pk"));
    }

    @Test
    public void register_withAMissingField_saysWhichOne() {
        final ApiResult result = post("/api/register", 0, "name", "", "email",
                "242199@students.au.edu.pk", "password", "password1");
        assertEquals(400, result.getStatus());
        assertTrue(result.getBody().contains("name"));
    }

    @Test
    public void me_withNoSession_asksForASignIn() {
        assertEquals(401, get("/api/me", 0).getStatus());
    }

    @Test
    public void sessionProbeAnswersNoRatherThanRefusingWhenSignedOut() {
        final ApiResult result = get("/api/session", 0);
        assertEquals(200, result.getStatus());
        assertTrue(result.getBody().contains("\"signedIn\":false"));
    }

    @Test
    public void sessionProbeNamesTheSignedInStudent() {
        final ApiResult result = get("/api/session", learnerId);
        assertEquals(200, result.getStatus());
        assertTrue(result.getBody().contains("\"signedIn\":true"));
        assertTrue(result.getBody().contains("\"userId\":" + learnerId));
    }

    @Test
    public void me_withASession_returnsTheWalletFigures() {
        final ApiResult result = get("/api/me", learnerId);
        assertTrue(result.isOk());
        assertTrue(result.getBody().contains("\"balance\":2000"));
    }

    // ------------------------------------------------------------- browsing

    @Test
    public void listings_areVisibleWithoutSigningIn() {
        final ApiResult result = get("/api/listings", 0);
        assertTrue(result.isOk());
        assertTrue(result.getBody().contains("UI and UX with Figma"));
    }

    @Test
    public void listings_carryTheTutorAndTheSkill() {
        final String body = get("/api/listings", 0).getBody();
        assertTrue(body.contains("Ayesha Khan"));
        assertTrue(body.contains("Figma basics"));
    }

    @Test
    public void listings_filteredByAPriceBelowThem_findNothing() {
        final ApiResult result = api.handle("GET", "/api/listings",
                fields("maxPrice", "100"), fields(), 0);
        assertTrue(result.isOk());
        assertTrue("a PKR 300 listing should not pass a 100 filter: " + result.getBody(),
                result.getBody().contains("\"listings\":[]"));
    }

    @Test
    public void listings_filteredByARatingTheTutorHasNotEarned_findNothing() {
        final ApiResult result = api.handle("GET", "/api/listings",
                fields("minRating", "4.5"), fields(), 0);
        assertTrue(result.getBody().contains("\"listings\":[]"));
    }

    // ------------------------------------------------------------- booking

    @Test
    public void booking_holdsThePriceAndConfirms() {
        final ApiResult result = book("listingId",
                String.valueOf(fixture.listing().getListingId()),
                "scheduledAt", "2027-03-01T16:00");
        assertTrue(result.getBody(), result.isOk());
        assertTrue(result.getBody().contains("\"status\":\"CONFIRMED\""));
        assertEquals(1700.0d, fixture.learner().getWallet().getBalance(), EXACT);
        assertEquals(300.0d, fixture.learner().getWallet().getHeldAmount(), EXACT);
    }

    @Test
    public void booking_doesNotPayTheTutorYet() {
        book("listingId", String.valueOf(fixture.listing().getListingId()),
                "scheduledAt", "2027-03-01T16:00");
        assertEquals(0.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void booking_withoutSigningIn_asksForASignIn() {
        assertEquals(401, post("/api/bookings", 0, "listingId", "1").getStatus());
    }

    @Test
    public void booking_aListingThatDoesNotExist_isNotFound() {
        assertEquals(404, book("listingId", "9999").getStatus());
    }

    @Test
    public void booking_anOverlappingSlot_isRefusedByTheSameRuleAsTheDesktop() {
        final String id = String.valueOf(fixture.listing().getListingId());
        book("listingId", id, "scheduledAt", "2027-03-01T16:00");
        final ApiResult clash = book("listingId", id, "scheduledAt", "2027-03-01T16:30");
        assertEquals(400, clash.getStatus());
        assertTrue(clash.getBody(), clash.getBody().contains("already booked"));
    }

    @Test
    public void booking_withTooLittleMoney_isRefusedWithBothFigures() throws Exception {
        final Student poor = fixture.register("Chand Bibi", "242109@students.au.edu.pk");
        final ApiResult result = post("/api/bookings", poor.getUserId(), "listingId",
                String.valueOf(fixture.listing().getListingId()),
                "scheduledAt", "2027-03-01T16:00");
        assertEquals(400, result.getStatus());
        assertTrue(result.getBody(), result.getBody().contains("PKR 0.00")
                && result.getBody().contains("PKR 300.00"));
    }

    @Test
    public void booking_withASkillOffered_movesNoMoney() {
        final ApiResult result = book("listingId",
                String.valueOf(fixture.listing().getListingId()),
                "scheduledAt", "2027-03-02T16:00", "swapSkill", "Arduino basics");
        assertTrue(result.getBody(), result.isOk());
        assertTrue(result.getBody().contains("\"method\":\"SWAP\""));
        assertEquals(2000.0d, fixture.learner().getWallet().getBalance(), EXACT);
        assertEquals(0.0d, fixture.learner().getWallet().getHeldAmount(), EXACT);
    }

    @Test
    public void booking_withNoTimeGiven_picksOneRatherThanRefusing() {
        assertTrue(book("listingId", String.valueOf(fixture.listing().getListingId()))
                .isOk());
    }

    @Test
    public void myBookings_listsOnlyMine() throws Exception {
        book("listingId", String.valueOf(fixture.listing().getListingId()),
                "scheduledAt", "2027-03-01T16:00");
        final Student other = fixture.register("Danish Iqbal", "242108@students.au.edu.pk");
        assertTrue(get("/api/bookings", other.getUserId()).getBody()
                .contains("\"bookings\":[]"));
    }

    // ------------------------------------------------------------- settlement

    @Test
    public void theTutorMarkingItDelivered_doesNotPayThem() {
        final int id = bookOne();
        final ApiResult result = post("/api/booking-action", tutorId,
                "bookingId", String.valueOf(id), "action", "deliver");
        assertTrue(result.getBody(), result.isOk());
        assertTrue(result.getBody().contains("AWAITING_CONFIRMATION"));
        assertEquals(0.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void theLearnerConfirming_paysTheTutorLessTheFee() {
        final int id = bookOne();
        post("/api/booking-action", tutorId, "bookingId", String.valueOf(id),
                "action", "deliver");
        final ApiResult result = post("/api/booking-action", learnerId,
                "bookingId", String.valueOf(id), "action", "confirm");
        assertTrue(result.getBody(), result.isOk());
        assertEquals(255.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void confirmingBeforeDelivery_isRefusedByTheStateMachine() {
        final ApiResult result = post("/api/booking-action", learnerId,
                "bookingId", String.valueOf(bookOne()), "action", "confirm");
        assertEquals(400, result.getStatus());
        assertEquals(0.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    @Test
    public void anActionTheBookingDoesNotTake_isRefused() {
        assertEquals(400, post("/api/booking-action", learnerId,
                "bookingId", String.valueOf(bookOne()), "action", "explode").getStatus());
    }

    @Test
    public void aDispute_leavesTheMoneyHeldForAnAdministrator() {
        final int id = bookOne();
        post("/api/booking-action", tutorId, "bookingId", String.valueOf(id),
                "action", "deliver");
        final ApiResult result = post("/api/booking-action", learnerId,
                "bookingId", String.valueOf(id), "action", "dispute",
                "reason", "The tutor never joined the call.");
        assertTrue(result.getBody(), result.isOk());
        assertEquals(300.0d, fixture.learner().getWallet().getHeldAmount(), EXACT);
        assertEquals(0.0d, fixture.tutor().getWallet().getBalance(), EXACT);
    }

    // ------------------------------------------------------------- money

    @Test
    public void theWallet_keepsEveryRupeeAccountedFor() {
        bookOne();
        final String body = get("/api/wallet", learnerId).getBody();
        assertTrue(body, body.contains("\"balance\":1700"));
        assertTrue(body, body.contains("\"held\":300"));
        assertTrue("balance plus held must still be what was put in: " + body,
                body.contains("\"total\":2000"));
    }

    @Test
    public void topUp_raisesTheSpendableBalance() {
        assertTrue(post("/api/wallet/topup", learnerId, "amount", "500").isOk());
        assertEquals(2500.0d, fixture.learner().getWallet().getBalance(), EXACT);
    }

    @Test
    public void topUp_ofNothing_isRefused() {
        assertEquals(400, post("/api/wallet/topup", learnerId, "amount", "0").getStatus());
    }

    @Test
    public void theWallet_withoutSigningIn_asksForASignIn() {
        assertEquals(401, get("/api/wallet", 0).getStatus());
    }

    // ------------------------------------------------------------- teaching

    @Test
    public void aStudentWhoDoesNotTeach_hasNoProfile() {
        assertTrue(get("/api/teach", learnerId).getBody().contains("\"hasProfile\":false"));
    }

    @Test
    public void becomingATutor_leavesTheProfileWaitingForApproval() {
        assertTrue(post("/api/teach/become", learnerId).isOk());
        assertTrue(get("/api/teach", learnerId).getBody().contains("PENDING"));
    }

    @Test
    public void anApprovedTutor_seesTheirCeiling() {
        final String body = get("/api/teach", tutorId).getBody();
        assertTrue(body, body.contains("\"ceiling\":300"));
    }

    @Test
    public void publishing_aboveTheCeiling_isRefused() {
        final ApiResult result = post("/api/teach/publish", tutorId,
                "title", "Advanced Figma", "skill", "Figma advanced",
                "minutes", "60", "price", "900", "acceptsSwap", "false");
        assertEquals(400, result.getStatus());
        assertTrue(result.getBody(), result.getBody().contains("rating allows"));
    }

    @Test
    public void publishing_belowTheFloor_isRefused() {
        assertEquals(400, post("/api/teach/publish", tutorId, "title", "Cheap",
                "skill", "Something", "minutes", "60", "price", "50",
                "acceptsSwap", "false").getStatus());
    }

    @Test
    public void publishing_withinTheCeiling_succeeds() {
        final ApiResult result = post("/api/teach/publish", tutorId,
                "title", "Prototyping basics", "skill", "Prototyping",
                "minutes", "45", "price", "280", "acceptsSwap", "true");
        assertTrue(result.getBody(), result.isOk());
        assertTrue(result.getBody().contains("Prototyping basics"));
    }

    @Test
    public void publishing_withoutATutorProfile_isRefused() {
        assertEquals(400, post("/api/teach/publish", learnerId, "title", "Nope",
                "skill", "Nope", "minutes", "60", "price", "300").getStatus());
    }

    // ------------------------------------------------------------- administration

    @Test
    public void aStudent_cannotOpenAdministration() {
        final ApiResult result = get("/api/admin", learnerId);
        assertEquals(400, result.getStatus());
        assertTrue(result.getBody().contains("administrator"));
    }

    @Test
    public void aSeniorAdministrator_seesTheQueue() {
        final ApiResult result = get("/api/admin", seniorAdmin());
        assertTrue(result.getBody(), result.isOk());
        assertTrue(result.getBody().contains("\"level\":\"SENIOR\""));
    }

    @Test
    public void aSeniorAdministrator_canSettleADispute() {
        final int id = bookOne();
        post("/api/booking-action", tutorId, "bookingId", String.valueOf(id),
                "action", "deliver");
        post("/api/booking-action", learnerId, "bookingId", String.valueOf(id),
                "action", "dispute", "reason", "It never happened.");
        final ApiResult result = post("/api/admin/dispute", seniorAdmin(),
                "bookingId", String.valueOf(id), "tutorAtFault", "true");
        assertTrue(result.getBody(), result.isOk());
        assertEquals("the learner should have their money back", 2000.0d,
                fixture.learner().getWallet().getBalance(), EXACT);
    }

    @Test
    public void aModerator_cannotSettleADispute() {
        final int id = bookOne();
        post("/api/booking-action", tutorId, "bookingId", String.valueOf(id),
                "action", "deliver");
        post("/api/booking-action", learnerId, "bookingId", String.valueOf(id),
                "action", "dispute", "reason", "It never happened.");
        final ApiResult result = post("/api/admin/dispute", moderator(),
                "bookingId", String.valueOf(id), "tutorAtFault", "true");
        assertEquals(400, result.getStatus());
        assertTrue(result.getBody(), result.getBody().contains("senior"));
        assertEquals("the money must stay held", 300.0d,
                fixture.learner().getWallet().getHeldAmount(), EXACT);
    }

    @Test
    public void anAdministrator_canApproveAWaitingProfile() {
        post("/api/teach/become", learnerId);
        final ApiResult result = post("/api/admin/profile", seniorAdmin(),
                "profileId", String.valueOf(fixture.learner().getTutorProfile().getProfileId()),
                "approve", "true");
        assertTrue(result.getBody(), result.isOk());
        assertEquals("APPROVED", fixture.learner().getTutorProfile().getStatus());
    }

    @Test
    public void aStudent_cannotApproveAProfile() {
        post("/api/teach/become", learnerId);
        assertEquals(400, post("/api/admin/profile", learnerId, "profileId",
                String.valueOf(fixture.learner().getTutorProfile().getProfileId()),
                "approve", "true").getStatus());
        assertFalse("APPROVED".equals(fixture.learner().getTutorProfile().getStatus()));
    }

    // ------------------------------------------------------------- the rest

    @Test
    public void notifications_reachTheStudentWhoWasTold() {
        bookOne();
        final ApiResult result = get("/api/notifications", learnerId);
        assertTrue(result.isOk());
        assertTrue(result.getBody(), result.getBody().contains("booked"));
    }

    @Test
    public void notifications_withoutSigningIn_askForASignIn() {
        assertEquals(401, get("/api/notifications", 0).getStatus());
    }

    @Test
    public void aReview_raisesTheTutorsAverage() {
        final int id = bookOne();
        post("/api/booking-action", tutorId, "bookingId", String.valueOf(id),
                "action", "deliver");
        post("/api/booking-action", learnerId, "bookingId", String.valueOf(id),
                "action", "confirm");
        final ApiResult result = post("/api/review", learnerId,
                "bookingId", String.valueOf(id), "rating", "5", "comment", "Clear.");
        assertTrue(result.getBody(), result.isOk());
        assertEquals(5.0d, fixture.profile().getAverageRating(), EXACT);
    }

    @Test
    public void aReviewOutsideTheRange_isRefused() {
        final int id = bookOne();
        assertEquals(400, post("/api/review", learnerId, "bookingId",
                String.valueOf(id), "rating", "9").getStatus());
    }

    // ------------------------------------------------------------- helpers

    private int bookOne() {
        final ApiResult result = book("listingId",
                String.valueOf(fixture.listing().getListingId()),
                "scheduledAt", "2027-03-01T16:00");
        final String body = result.getBody();
        final int start = body.indexOf("\"bookingId\":") + 12;
        return Integer.parseInt(body.substring(start, body.indexOf(',', start)));
    }

    private int seniorAdmin() {
        return admin(Admin.LEVEL_SENIOR, "office@students.au.edu.pk");
    }

    private int moderator() {
        return admin(Admin.LEVEL_MODERATOR, "helper@students.au.edu.pk");
    }

    private int admin(final String level, final String email) {
        final Admin admin = new Admin((int) fixture.facade().store().userIds().next(),
                "Platform Office", email, PasswordHasher.hash(TestFixture.PASSWORD), 0, level);
        admin.setVerified(true);
        fixture.facade().store().users().save(admin);
        return admin.getUserId();
    }

    @Test
    public void aBookingActionWithoutSigningIn_asksForASignIn() {
        assertEquals(401, post("/api/booking-action", 0, "bookingId", "1",
                "action", "confirm").getStatus());
    }

    @Test
    public void aBookingThatDoesNotExist_isNotFound() {
        assertEquals(404, post("/api/booking-action", learnerId, "bookingId", "9999",
                "action", "confirm").getStatus());
    }

    @Test
    public void cancellingWellBeforeTheSession_returnsTheMoney() {
        final Booking booking = fixture.facade().store().bookings()
                .findById(bookOne()).orElseThrow(AssertionError::new);
        final ApiResult result = post("/api/booking-action", learnerId,
                "bookingId", String.valueOf(booking.getBookingId()),
                "action", "cancel", "reason", "A paper clashed.");
        assertTrue(result.getBody(), result.isOk());
        assertEquals(2000.0d, fixture.learner().getWallet().getBalance(), EXACT);
    }
}
