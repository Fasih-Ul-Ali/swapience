package com.swapience.pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.swapience.TestFixture;
import com.swapience.entity.Admin;
import com.swapience.entity.Student;
import com.swapience.pattern.adapter.DemoPaymentGateway;
import com.swapience.pattern.facade.SwapienceFacade;
import com.swapience.pattern.observer.ModelEvent;
import com.swapience.pattern.observer.ModelEventType;
import com.swapience.pattern.singleton.AppConfig;
import com.swapience.repository.DataStore;
import com.swapience.util.PasswordHasher;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests the facade, the one door the Swing panels knock on.
 *
 * <p>The point of the facade is that a panel never has to assemble controllers, stores
 * and a gateway for itself. These tests check that it hands out the same set of wired
 * controllers every time, that starting and stopping it moves the files, and that an
 * event raised deep in a controller reaches a listener registered at the door.</p>
 */
public class SwapienceFacadeTest {

    /** A platform with an approved tutor, a listing and a funded learner. */
    private TestFixture fixture;

    @Before
    public void setUp() throws Exception {
        fixture = TestFixture.ready();
    }

    @Test
    public void theFacade_handsOutEveryController() {
        final SwapienceFacade facade = fixture.facade();
        assertTrue(facade.auth() != null);
        assertTrue(facade.profiles() != null);
        assertTrue(facade.search() != null);
        assertTrue(facade.payments() != null);
        assertTrue(facade.bookings() != null);
        assertTrue(facade.reviews() != null);
        assertTrue(facade.notifications() != null);
        assertTrue(facade.worker() != null);
        assertTrue(facade.store() != null);
    }

    @Test
    public void theFacade_handsOutTheSameControllerEachTime() {
        assertEquals(fixture.facade().bookings(), fixture.facade().bookings());
        assertEquals(fixture.facade().payments(), fixture.facade().payments());
    }

    @Test
    public void currentUser_isEmptyUntilSomebodySignsIn() throws Exception {
        assertFalse(fixture.facade().currentUser().isPresent());
        fixture.facade().auth().authenticate("242101@students.au.edu.pk", TestFixture.PASSWORD);
        assertTrue(fixture.facade().currentUser().isPresent());
    }

    @Test
    public void currentStudent_givesTheSignedInStudent() throws Exception {
        fixture.facade().auth().authenticate("242102@students.au.edu.pk", TestFixture.PASSWORD);
        assertTrue(fixture.facade().currentStudent().isPresent());
        assertEquals("Bilal Ahmed", fixture.facade().currentStudent().get().getFullName());
    }

    @Test
    public void currentStudent_isEmptyWhenAnAdministratorIsSignedIn() throws Exception {
        final Admin admin = new Admin((int) fixture.facade().store().userIds().next(),
                "Platform Office", "office@students.au.edu.pk",
                PasswordHasher.hash(TestFixture.PASSWORD), 0, Admin.LEVEL_SENIOR);
        admin.setVerified(true);
        fixture.facade().store().users().save(admin);
        fixture.facade().auth().authenticate("office@students.au.edu.pk", TestFixture.PASSWORD);
        assertTrue("an administrator is a user", fixture.facade().currentUser().isPresent());
        assertFalse("but not a student with a wallet",
                fixture.facade().currentStudent().isPresent());
    }

    @Test
    public void aListenerAtTheDoor_hearsAnEventRaisedInsideAController() throws Exception {
        final List<ModelEventType> heard = new ArrayList<>();
        fixture.facade().addListener(event -> heard.add(event.getType()));
        fixture.facade().bookings().createBooking(fixture.listing(), fixture.learner(),
                LocalDateTime.now().plusDays(3), null);
        assertTrue("a new booking should have reached the listener",
                heard.contains(ModelEventType.BOOKING_CHANGED));
    }

    @Test
    public void aListenerAtTheDoor_hearsEventsFromEveryController() throws Exception {
        final List<ModelEventType> heard = new ArrayList<>();
        fixture.facade().addListener(event -> heard.add(event.getType()));
        fixture.facade().payments().topUp(fixture.learner(), 100.0d);
        fixture.facade().auth().authenticate("242101@students.au.edu.pk", TestFixture.PASSWORD);
        assertTrue("the wallet change should have been announced",
                heard.contains(ModelEventType.BALANCE_CHANGED));
        assertTrue("the sign in should have been announced",
                heard.contains(ModelEventType.SESSION_CHANGED));
    }

    @Test
    public void stop_writesTheFilesAndStartReadsThemBack() throws Exception {
        fixture.facade().stop();
        assertTrue("stopping should have written the users file",
                Files.exists(fixture.directory().resolve("users.csv")));

        final SwapienceFacade reopened = new SwapienceFacade(
                new DataStore(fixture.directory().toString()), new DemoPaymentGateway(),
                AppConfig.getInstance());
        reopened.start();
        assertEquals(2, reopened.store().users().count());
        reopened.stop();
    }

    @Test
    public void stop_canBeCalledTwiceWithoutComplaint() throws Exception {
        fixture.facade().stop();
        fixture.facade().stop();
    }

    @Test
    public void anEvent_describesItselfForTheLog() {
        final Student learner = fixture.learner();
        final String described = new ModelEvent(ModelEventType.BALANCE_CHANGED, learner,
                "A balance moved.").toString();
        assertTrue("the event should name what happened: " + described,
                described.contains("BALANCE_CHANGED"));
    }
}
