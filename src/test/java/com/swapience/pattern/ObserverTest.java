package com.swapience.pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.swapience.pattern.observer.ModelEvent;
import com.swapience.pattern.observer.ModelEventType;
import com.swapience.pattern.observer.ModelListener;
import com.swapience.pattern.observer.Observable;
import java.util.ArrayList;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for the observer pattern that keeps the Swing panels in step with the model.
 *
 * <p>A listener that throws must not stop the others from hearing the event, because one
 * broken panel should not take the rest of the window down with it, and must not roll
 * back a model change that has already happened. That is the case the last test covers,
 * and it is the reason the loop in {@code Observable} catches rather than propagates.</p>
 */
public class ObserverTest {

    /** A subject a test can fire events from, since {@code fireEvent} is protected. */
    private static final class TestSubject extends Observable {

        void announce(final ModelEvent event) {
            fireEvent(event);
        }
    }

    /** The subject under test. */
    private TestSubject subject;

    /** What a well behaved listener heard. */
    private List<ModelEventType> heard;

    @Before
    public void setUp() {
        subject = new TestSubject();
        heard = new ArrayList<>();
    }

    private ModelEvent bookingChanged() {
        return new ModelEvent(ModelEventType.BOOKING_CHANGED, Integer.valueOf(1),
                "A booking moved.");
    }

    @Test
    public void aListener_hearsAnEventItWasRegisteredFor() {
        subject.addListener(event -> heard.add(event.getType()));
        subject.announce(bookingChanged());
        assertEquals(1, heard.size());
        assertEquals(ModelEventType.BOOKING_CHANGED, heard.get(0));
    }

    @Test
    public void everyListener_hearsTheSameEvent() {
        subject.addListener(event -> heard.add(event.getType()));
        subject.addListener(event -> heard.add(event.getType()));
        subject.announce(new ModelEvent(ModelEventType.BALANCE_CHANGED, Integer.valueOf(1),
                "A balance moved."));
        assertEquals(2, heard.size());
    }

    @Test
    public void aRemovedListener_hearsNothingFurther() {
        final ModelListener listener = event -> heard.add(event.getType());
        subject.addListener(listener);
        subject.removeListener(listener);
        subject.announce(bookingChanged());
        assertTrue(heard.isEmpty());
    }

    @Test
    public void addingTheSameListenerTwice_doesNotDeliverTwice() {
        final ModelListener listener = event -> heard.add(event.getType());
        subject.addListener(listener);
        subject.addListener(listener);
        assertEquals(1, subject.listenerCount());
        subject.announce(bookingChanged());
        assertEquals(1, heard.size());
    }

    @Test
    public void removingAListenerThatWasNeverAdded_isHarmless() {
        subject.removeListener(event -> heard.add(event.getType()));
        assertEquals(0, subject.listenerCount());
    }

    @Test
    public void aNullListener_isRefusedRatherThanStored() {
        assertThrows(IllegalArgumentException.class, () -> subject.addListener(null));
        assertEquals(0, subject.listenerCount());
    }

    @Test
    public void aListenerThatThrows_doesNotStopTheOthersFromHearingIt() {
        subject.addListener(event -> {
            throw new IllegalStateException("This panel is in a bad way.");
        });
        subject.addListener(event -> heard.add(event.getType()));
        subject.announce(bookingChanged());
        assertEquals("the second listener should still have been told", 1, heard.size());
    }

    @Test
    public void anEvent_carriesWhatChangedAndWhy() {
        final ModelEvent event = bookingChanged();
        assertEquals(Integer.valueOf(1), event.getSubject());
        assertEquals("A booking moved.", event.getMessage());
    }

    @Test
    public void aListenerAddedDuringDelivery_doesNotBreakTheLoop() {
        subject.addListener(event -> {
            heard.add(event.getType());
            subject.addListener(later -> heard.add(later.getType()));
        });
        subject.announce(bookingChanged());
        assertEquals("the listener list is copy on write, so the new one waits for the"
                + " next event", 1, heard.size());
        subject.announce(bookingChanged());
        assertEquals(3, heard.size());
    }
}
