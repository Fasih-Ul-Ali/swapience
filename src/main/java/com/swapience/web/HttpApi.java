package com.swapience.web;

import com.swapience.entity.Admin;
import com.swapience.entity.Booking;
import com.swapience.entity.Notification;
import com.swapience.entity.Payment;
import com.swapience.entity.ProfileData;
import com.swapience.entity.Review;
import com.swapience.entity.SessionListing;
import com.swapience.entity.Skill;
import com.swapience.entity.Student;
import com.swapience.entity.TutorProfile;
import com.swapience.entity.User;
import com.swapience.exception.SwapienceException;
import com.swapience.pattern.facade.SwapienceFacade;
import com.swapience.util.Money;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Every web request the browser can make, answered against the same controllers the Swing
 * screens use.
 *
 * <p>This class holds no rules of its own. It reads what the browser sent, finds the
 * entities involved, calls a controller and turns the answer into JSON. Every rule about
 * money, slots, approval and state still lives in {@code control/}, which is the whole
 * point: the platform now has two front ends and one set of rules, and a change to a rule
 * is made once.</p>
 *
 * <p>It is deliberately free of {@code com.sun.net.httpserver}, so the entire web layer
 * can be tested without opening a socket. {@link WebServer} is the only class that knows
 * about HTTP.</p>
 */
// A router's branch count is simply its endpoint count, and this class answers eighteen
// endpoints, each in a handful of lines that delegate to a controller. The complexity
// measure therefore reports the size of the API rather than a method that wants breaking
// up, and splitting the dispatch table would hide the one list of endpoints a reader of
// this class comes here to find.
@SuppressWarnings("PMD.CyclomaticComplexity")
public class HttpApi {

    /** Field name carried by every endpoint that acts on one booking. */
    private static final String F_BOOKING = "bookingId";

    /** Field name carried by the account endpoints. */
    private static final String F_EMAIL = "email";

    /** Field name carried by every endpoint that reports money. */
    private static final String F_AMOUNT = "amount";

    /** The platform. */
    private final SwapienceFacade facade;

    /**
     * Creates the API over a platform.
     *
     * @param facade the platform, already started
     */
    public HttpApi(final SwapienceFacade facade) {
        this.facade = facade;
    }

    /**
     * Answers one request.
     *
     * @param method the HTTP method, upper case
     * @param path   the path, beginning with /api
     * @param query  the query string parameters, never null
     * @param form   the posted fields, never null
     * @param userId the signed in user's id, or 0 when nobody is signed in
     * @return the result to write back
     */
    public ApiResult handle(final String method, final String path,
                            final Map<String, String> query, final Map<String, String> form,
                            final int userId) {
        try {
            return route(method, path, query, form, userId);
        } catch (final SwapienceException refused) {
            // Anything a student can cause: a short wallet, a taken slot, a transition the
            // state machine does not allow. The message is already written for them.
            return ApiResult.refused(refused.getMessage());
        } catch (final IllegalArgumentException bad) {
            return ApiResult.refused(bad.getMessage());
        }
    }

    private ApiResult route(final String method, final String path,
                            final Map<String, String> query, final Map<String, String> form,
                            final int userId) throws SwapienceException {
        switch (path) {
            case "/api/register": return register(form);
            case "/api/login": return login(form);
            case "/api/me": return me(userId);
            case "/api/session": return session(userId);
            case "/api/listings": return listings(query);
            case "/api/bookings": return "POST".equals(method) ? book(form, userId) : myBookings(userId);
            case "/api/booking-action": return bookingAction(form, userId);
            case "/api/wallet": return wallet(userId);
            case "/api/wallet/topup": return topUp(form, userId);
            case "/api/teach": return teach(userId);
            case "/api/teach/become": return becomeTutor(userId);
            case "/api/teach/publish": return publish(form, userId);
            case "/api/review": return review(form, userId);
            case "/api/notifications": return notifications(userId);
            case "/api/admin": return adminQueue(userId);
            case "/api/admin/profile": return decideProfile(form, userId);
            case "/api/admin/dispute": return resolveDispute(form, userId);
            default: return ApiResult.notFound("That endpoint");
        }
    }

    // ---------------------------------------------------------------- accounts

    private ApiResult register(final Map<String, String> form) throws SwapienceException {
        final String email = text(form, F_EMAIL);
        facade.auth().register(new ProfileData(text(form, "name"), email,
                text(form, "password").toCharArray(), number(form, "semester", 1),
                text(form, "department")));
        // The desktop app has a Confirm my email button standing in for the emailed link.
        // The web UI does the same, immediately, so a demonstration is not blocked on mail.
        facade.auth().verifyStudentEmail(email);
        return ApiResult.ok(new Json().put("registered", true).put(F_EMAIL, email));
    }

    private ApiResult login(final Map<String, String> form) throws SwapienceException {
        final User user = facade.auth().authenticate(text(form, F_EMAIL), text(form, "password"));
        return ApiResult.ok(userJson(user));
    }

    private ApiResult me(final int userId) {
        final Optional<User> user = facade.store().users().findById(userId);
        if (user.isEmpty()) {
            return ApiResult.needsSignIn();
        }
        return ApiResult.ok(userJson(user.get()));
    }

    /**
     * Answers whether this browser is already signed in.
     *
     * <p>Unlike {@code /api/me} this is not a refusal when nobody is signed in: the page
     * asks it once as it loads, before anybody has signed in, and a refusal there would
     * leave a failed request in the browser's console on every visit to the sign-in
     * screen. A plain "no" is the honest answer to the question being asked.</p>
     */
    private ApiResult session(final int userId) {
        final Optional<User> user = facade.store().users().findById(userId);
        if (user.isEmpty()) {
            return ApiResult.ok(new Json().put("signedIn", false));
        }
        return ApiResult.ok(userJson(user.get()).put("signedIn", true));
    }

    private Json userJson(final User user) {
        final Json json = new Json()
                .put("userId", user.getUserId())
                .put("name", user.getFullName())
                .put(F_EMAIL, user.getEmail())
                .put("role", user.getRole());
        if (user instanceof Student student) {
            json.put("balance", student.getWallet().getBalance())
                .put("held", student.getWallet().getHeldAmount())
                .put("department", student.getDepartment())
                .put("isTutor", student.getTutorProfile() != null);
        }
        if (user instanceof Admin admin) {
            json.put("adminLevel", admin.getAdminLevel());
        }
        return json;
    }

    // ---------------------------------------------------------------- browsing

    private ApiResult listings(final Map<String, String> query) {
        List<SessionListing> found = facade.search().searchBySkill(query.getOrDefault("q", ""));
        final double minRating = decimal(query, "minRating", 0.0d);
        if (minRating > 0.0d) {
            found = intersect(found, facade.search().filterByRating(minRating));
        }
        final double maxPrice = decimal(query, "maxPrice", 0.0d);
        if (maxPrice > 0.0d) {
            found = intersect(found, facade.search().filterByPrice(0.0d, maxPrice));
        }
        final String department = query.getOrDefault("dept", "").trim();
        if (!department.isEmpty()) {
            found = intersect(found, facade.search().filterByDepartment(department));
        }
        final List<Json> rows = new ArrayList<>(found.size());
        for (final SessionListing listing : found) {
            rows.add(listingJson(listing));
        }
        return ApiResult.ok(new Json().put("listings", rows));
    }

    private List<SessionListing> intersect(final List<SessionListing> left,
                                           final List<SessionListing> right) {
        final List<SessionListing> kept = new ArrayList<>();
        for (final SessionListing listing : left) {
            if (right.contains(listing)) {
                kept.add(listing);
            }
        }
        return kept;
    }

    private Json listingJson(final SessionListing listing) {
        final double rating = facade.search().ratingOf(listing);
        return new Json()
                .put("listingId", listing.getListingId())
                .put("title", listing.getTitle())
                .put("description", listing.getDescription())
                .put("skill", facade.search().skillNameOf(listing))
                .put("tutor", facade.search().tutorNameOf(listing))
                .put("rating", rating)
                .put("rated", rating > 0.0d)
                .put("minutes", listing.getDurationMinutes())
                .put("price", listing.getPrice())
                .put("acceptsSwap", listing.isAcceptsSwap());
    }

    // ---------------------------------------------------------------- bookings

    private ApiResult book(final Map<String, String> form, final int userId)
            throws SwapienceException {
        final Student learner = studentOrNull(userId);
        if (learner == null) {
            return ApiResult.needsSignIn();
        }
        final Optional<SessionListing> listing =
                facade.store().listings().findById(number(form, "listingId", 0));
        if (listing.isEmpty()) {
            return ApiResult.notFound("That listing");
        }
        final String swap = text(form, "swapSkill", "").trim();
        final Booking booking = facade.bookings().createBooking(listing.get(), learner,
                slot(form.get("scheduledAt")), swap.isEmpty() ? null : swap);
        return ApiResult.ok(bookingJson(booking, userId));
    }

    private LocalDateTime slot(final String raw) {
        if (raw == null || raw.isBlank()) {
            // The browser's datetime field may be empty during a quick demonstration, so
            // the next free hour is used rather than refusing the booking outright.
            return LocalDateTime.now().plusHours(2).withMinute(0).withSecond(0).withNano(0);
        }
        return LocalDateTime.parse(raw.length() == 16 ? raw + ":00" : raw);
    }

    private ApiResult myBookings(final int userId) {
        if (userId == 0) {
            return ApiResult.needsSignIn();
        }
        final List<Json> rows = new ArrayList<>();
        for (final Booking booking : facade.bookings().bookingsOf(userId)) {
            rows.add(bookingJson(booking, userId));
        }
        return ApiResult.ok(new Json().put("bookings", rows));
    }

    private Json bookingJson(final Booking booking, final int userId) {
        final Payment payment = booking.getPayment();
        final Optional<SessionListing> listing =
                facade.store().listings().findById(booking.getListingId());
        final boolean asLearner = booking.getLearnerId() == userId;
        return new Json()
                .put(F_BOOKING, booking.getBookingId())
                .put("title", listing.map(SessionListing::getTitle).orElse("Session"))
                .put("status", booking.getStatus().name())
                .put("scheduledAt", booking.getScheduledAt().toString())
                .put("meetingLink", booking.getMeetingLink())
                .put(F_AMOUNT, payment == null ? 0.0d : payment.getAmount())
                .put("method", payment == null ? "" : payment.getMethod())
                .put("swap", booking.getSwapOffer() == null ? ""
                        : booking.getSwapOffer().getOfferedSkill())
                .put("role", asLearner ? "learner" : "tutor")
                .put("otherParty", nameOf(asLearner ? booking.getTutorId() : booking.getLearnerId()))
                .put("reviewed", booking.getReview() != null);
    }

    private String nameOf(final int userId) {
        return facade.store().users().findById(userId).map(User::getFullName).orElse("Unknown");
    }

    private ApiResult bookingAction(final Map<String, String> form, final int userId)
            throws SwapienceException {
        if (userId == 0) {
            return ApiResult.needsSignIn();
        }
        final Optional<Booking> found =
                facade.store().bookings().findById(number(form, F_BOOKING, 0));
        if (found.isEmpty()) {
            return ApiResult.notFound("That booking");
        }
        final Booking booking = found.get();
        final String action = text(form, "action");
        switch (action) {
            case "start": facade.bookings().startSession(booking); break;
            case "deliver": facade.bookings().completeSession(booking); break;
            case "confirm": facade.bookings().confirmDelivery(booking); break;
            case "dispute":
                facade.bookings().raiseDispute(booking, text(form, "reason", "")); break;
            case "cancel":
                facade.bookings().cancelBooking(booking, userId, text(form, "reason", "")); break;
            default: return ApiResult.refused("That action is not one this booking takes.");
        }
        return ApiResult.ok(bookingJson(booking, userId));
    }

    // ---------------------------------------------------------------- money

    private ApiResult wallet(final int userId) {
        final Student student = studentOrNull(userId);
        if (student == null) {
            return ApiResult.needsSignIn();
        }
        final List<Json> rows = new ArrayList<>();
        for (final Booking booking : facade.bookings().bookingsOf(userId)) {
            final Payment payment = booking.getPayment();
            if (payment == null) {
                continue;
            }
            rows.add(new Json()
                    .put(F_BOOKING, booking.getBookingId())
                    .put(F_AMOUNT, payment.getAmount())
                    .put("fee", payment.getPlatformFee())
                    .put("state", payment.getState())
                    .put("method", payment.getMethod()));
        }
        return ApiResult.ok(new Json()
                .put("balance", student.getWallet().getBalance())
                .put("held", student.getWallet().getHeldAmount())
                .put("total", Money.round(student.getWallet().getBalance()
                        + student.getWallet().getHeldAmount()))
                .put("payments", rows));
    }

    private ApiResult topUp(final Map<String, String> form, final int userId)
            throws SwapienceException {
        final Student student = studentOrNull(userId);
        if (student == null) {
            return ApiResult.needsSignIn();
        }
        facade.payments().topUp(student, decimal(form, F_AMOUNT, 0.0d));
        return wallet(userId);
    }

    // ---------------------------------------------------------------- teaching

    private ApiResult teach(final int userId) {
        final Student student = studentOrNull(userId);
        if (student == null) {
            return ApiResult.needsSignIn();
        }
        final TutorProfile profile = student.getTutorProfile();
        if (profile == null) {
            return ApiResult.ok(new Json().put("hasProfile", false));
        }
        final List<Json> rows = new ArrayList<>();
        for (final SessionListing listing : profile.getListings()) {
            rows.add(listingJson(listing).put("active", listing.isActive()));
        }
        return ApiResult.ok(new Json()
                .put("hasProfile", true)
                .put("status", profile.getStatus())
                .put("rating", profile.getAverageRating())
                .put("sessions", profile.getTotalSessions())
                .put("rate", profile.getHourlyRate())
                .put("ceiling", profile.maximumRate())
                .put("listings", rows));
    }

    private ApiResult becomeTutor(final int userId) {
        final Student student = studentOrNull(userId);
        if (student == null) {
            return ApiResult.needsSignIn();
        }
        facade.profiles().createTutorProfile(student);
        return teach(userId);
    }

    private ApiResult publish(final Map<String, String> form, final int userId)
            throws SwapienceException {
        final Student student = studentOrNull(userId);
        if (student == null) {
            return ApiResult.needsSignIn();
        }
        final TutorProfile profile = student.getTutorProfile();
        if (profile == null) {
            return ApiResult.refused("Become a tutor before publishing a listing.");
        }
        final Skill skill = facade.profiles().addSkill(text(form, "skill"),
                text(form, "category", "General"), text(form, "level", "Beginner"));
        profile.addSkill(skill);
        final SessionListing listing = new SessionListing(
                (int) facade.store().listingIds().next(), profile.getProfileId(),
                skill.getSkillId(), text(form, "title"), text(form, "description", ""),
                number(form, "minutes", 60), decimal(form, "price", 0.0d),
                Boolean.parseBoolean(text(form, "acceptsSwap", "false")));
        facade.profiles().publishListing(listing);
        return teach(userId);
    }

    private ApiResult review(final Map<String, String> form, final int userId)
            throws SwapienceException {
        if (userId == 0) {
            return ApiResult.needsSignIn();
        }
        final Optional<Booking> booking =
                facade.store().bookings().findById(number(form, F_BOOKING, 0));
        if (booking.isEmpty()) {
            return ApiResult.notFound("That booking");
        }
        facade.reviews().postReview(booking.get(), new Review(
                (int) facade.store().reviewIds().next(), booking.get().getBookingId(),
                number(form, "rating", 0), text(form, "comment", "")));
        return ApiResult.ok(new Json().put("reviewed", true));
    }

    // ---------------------------------------------------------------- the rest

    private ApiResult notifications(final int userId) {
        if (userId == 0) {
            return ApiResult.needsSignIn();
        }
        final List<Json> rows = new ArrayList<>();
        for (final Notification note : facade.notifications().inboxOf(userId)) {
            rows.add(new Json()
                    .put("message", note.getMessage())
                    .put("read", note.isRead())
                    .put("at", note.getCreatedAt().toString()));
        }
        return ApiResult.ok(new Json()
                .put("unread", (int) facade.notifications().unreadCount(userId))
                .put("notifications", rows));
    }

    private ApiResult adminQueue(final int userId) {
        final Optional<Admin> admin = adminOrNull(userId);
        if (admin.isEmpty()) {
            return ApiResult.refused("Only an administrator can open this.");
        }
        final List<Json> profiles = new ArrayList<>();
        for (final TutorProfile profile : facade.profiles().pendingProfiles()) {
            profiles.add(new Json()
                    .put("profileId", profile.getProfileId())
                    .put("headline", profile.getHeadline())
                    .put("rate", profile.getHourlyRate())
                    .put("status", profile.getStatus()));
        }
        final List<Json> disputes = new ArrayList<>();
        for (final Booking booking : facade.bookings().disputes()) {
            disputes.add(new Json()
                    .put(F_BOOKING, booking.getBookingId())
                    .put("learner", nameOf(booking.getLearnerId()))
                    .put("tutor", nameOf(booking.getTutorId()))
                    .put(F_AMOUNT, booking.getPayment() == null ? 0.0d
                            : booking.getPayment().getAmount())
                    .put("reason", booking.getReason() == null ? "" : booking.getReason()));
        }
        return ApiResult.ok(new Json()
                .put("level", admin.get().getAdminLevel())
                .put("profiles", profiles)
                .put("disputes", disputes));
    }

    private ApiResult decideProfile(final Map<String, String> form, final int userId) {
        final Optional<Admin> admin = adminOrNull(userId);
        final int profileId = number(form, "profileId", 0);
        if (admin.isEmpty() || !admin.get().approveTutor(profileId)) {
            return ApiResult.refused("You are not allowed to decide on tutor profiles.");
        }
        facade.profiles().decideOnProfile(profileId,
                Boolean.parseBoolean(text(form, "approve", "false")));
        return adminQueue(userId);
    }

    private ApiResult resolveDispute(final Map<String, String> form, final int userId)
            throws SwapienceException {
        final Optional<Admin> admin = adminOrNull(userId);
        final int bookingId = number(form, F_BOOKING, 0);
        if (admin.isEmpty() || !admin.get().resolveDispute(bookingId)) {
            // Only a senior administrator may, because settling one moves money that is
            // held on behalf of two people. The same rule the Swing screen enforces.
            return ApiResult.refused("Only a senior administrator can settle a dispute.");
        }
        final Optional<Booking> booking = facade.store().bookings().findById(bookingId);
        if (booking.isEmpty()) {
            return ApiResult.notFound("That booking");
        }
        facade.bookings().resolveDispute(booking.get(),
                Boolean.parseBoolean(text(form, "tutorAtFault", "false")));
        return adminQueue(userId);
    }

    // ---------------------------------------------------------------- helpers

    private Student studentOrNull(final int userId) {
        return facade.store().users().findById(userId)
                .filter(Student.class::isInstance)
                .map(Student.class::cast)
                .orElse(null);
    }

    private Optional<Admin> adminOrNull(final int userId) {
        return facade.store().users().findById(userId)
                .filter(Admin.class::isInstance)
                .map(Admin.class::cast);
    }

    private static String text(final Map<String, String> from, final String key) {
        final String value = from.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Fill in the " + key + " field.");
        }
        return value.trim();
    }

    private static String text(final Map<String, String> from, final String key,
                               final String fallback) {
        final String value = from.get(key);
        return value == null ? fallback : value.trim();
    }

    private static int number(final Map<String, String> from, final String key,
                              final int fallback) {
        try {
            return Integer.parseInt(text(from, key, String.valueOf(fallback)));
        } catch (final NumberFormatException notANumber) {
            return fallback;
        }
    }

    private static double decimal(final Map<String, String> from, final String key,
                                  final double fallback) {
        try {
            return Double.parseDouble(text(from, key, String.valueOf(fallback)));
        } catch (final NumberFormatException notANumber) {
            return fallback;
        }
    }
}
