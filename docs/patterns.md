# Design patterns

## Pattern documentation table

The summary the brief asks for. The sections below give the full reasoning for each,
including what it costs, because a pattern that costs nothing is usually not doing
anything.

| Pattern | Category | Classes involved | Problem it solves |
|---|---|---|---|
| Singleton | Creational | `AppConfig` | Four controllers and the background worker all need the same figures: the 48 hour confirmation window, the 24 hour free cancellation window, the 15 minute payment timeout and the PKR 100 price floor. Written as literals they would be scattered and changing one would mean finding every copy |
| Factory | Creational | `PaymentFactory`, `Payment`, `SessionListing`, `SwapOffer` | A booking is paid for in rupees or by a skill swap, which produce payments that behave differently. The booking controller should not have to know which, and with the factory it treats both the same way with no branch on the kind |
| Adapter | Structural | `PaymentGateway`, `DemoPaymentGateway`, `JazzCashGateway`, `JazzCashMerchantApi`, `GatewayResult` | A live mobile wallet needs a merchant account, which needs a registered business the team does not have. The adapter lets the platform be written and tested now against a demonstration gateway and the real client dropped in later behind the same interface. This is requirement NFR7 |
| Facade | Structural | `SwapienceFacade` and the seven controllers | A Swing panel that wanted to book a session would otherwise have to assemble a booking controller, a payment controller, a store, a factory and a gateway, so every panel would know the whole wiring and a change to it would touch all eight |
| Observer | Behavioural | `Observable`, `ModelListener`, `ModelEvent`, `ModelEventType`, every controller, every panel | A booking confirmed on one screen changes the balance shown on another and adds a line to a third. Without this the booking controller would have to know which panels exist, which is the dependency running the wrong way |
| Strategy | Behavioural | `RefundPolicy`, `FullRefundPolicy`, `NoRefundPolicy`, `RefundPolicySelector` | How much of a cancelled booking is refunded has four different answers depending on who cancelled and how close to the session. Keeping them apart puts the rule in one place and lets the 24 hour boundary be tested without going near a booking controller |
| State | Behavioural | `BookingState` and its seven subclasses, `BookingStates`, `Booking`, `BookingStatus` | A booking has eight states and ten events can be fired at it. That is eighty combinations and the approved diagram draws thirteen. A switch would let a missing case pay a tutor for a session that never ran; with a refusing default a transition has to be written to exist |

---

## 1. Singleton, `pattern/singleton/AppConfig`

**The problem.** Every rule the platform enforces has a number attached: forty eight
hours to confirm a session, twenty four hours for a free cancellation, fifteen minutes
before an unpaid booking is dropped, one hundred rupees as the smallest session. Those
numbers are read from four controllers and the background worker. Written as literals they
would be scattered, and changing one would mean finding every copy.

**The shape.** One instance, created the first time it is asked for, reading
`config.properties` from the classpath. Where the file is absent, which is how the
application behaves on a machine that has only the jar, it falls back to the figures the
approved design states, so the behaviour is the same either way.

**What it costs.** A singleton is global state, which makes a test that wants a different
setting awkward. That is why the two values a test does want to vary, the data folder and
the gateway, are constructor arguments to `DataStore` and `SwapienceFacade` instead of
settings. The config holds only the figures no test needs to change.

---

## 2. Factory, `pattern/factory/PaymentFactory`

**The problem.** A booking is paid for in one of two ways: in rupees, or by the learner
teaching something back. Those produce payments that behave differently, a money payment
with an amount and a fee and a swap payment with neither. The controller that makes a
booking should not have to care which.

**The shape.** `createFor(listing, offer)` returns a money payment when there is no offer
and a swap payment when there is, each with its own id from the shared generator.

**What it costs.** One indirection for a two way decision, which is close to the minimum
a factory is worth. It pays for itself in `PaymentController.holdPayment`, which asks for
a payment and then treats both kinds the same: a swap payment simply has an amount of
zero, so the wallet is never touched and the fee is never taken, without a single branch
on the kind.

**Where the policy lives.** The factory builds what it is asked for.
`BookingController` is what refuses a swap offer on a listing that does not accept one,
before the factory is ever reached. `PaymentFactoryTest` records that split, so a reader
who sees a swap payment on a money only listing in isolation does not suspect the factory.

---

## 3. Adapter, `pattern/adapter`

**The problem.** A live mobile wallet gateway needs a merchant account, which needs a
registered business. A student team does not have one. The platform still has to be
written, tested and demonstrated, and it has to be possible to put the real gateway in
later without rewriting the controller that takes money.

**The shape.** `PaymentGateway` is the shape the platform wants: capture and refund an
amount in rupees, get back a result object that says whether it worked and what to tell
the student. `DemoPaymentGateway` implements it directly. `JazzCashGateway` implements the
same interface over `JazzCashMerchantApi`, which works in paisa as a plain number,
identifies a payer by mobile number, and reports outcomes as integer codes. The adapter
converts rupees to paisa, and turns each code into the one result type the controller
understands, including the code that means the merchant account has not been activated
yet, which becomes a message pointing the student at the demonstration wallet.

**What it costs.** A layer that does nothing on the demonstration path.
`PaymentGatewayTest` drives both gateways through the interface, so the cost is visible
and so is the benefit: when the merchant account arrives, one line in `SwapienceFacade`
changes.

This also answers non functional requirement 7, which asks that the payment provider be
replaceable.

---

## 4. Facade, `pattern/facade/SwapienceFacade`

**The problem.** A Swing panel wants to do one thing, such as book a session. Doing it
needs a booking controller, which needs a payment controller, which needs a store, a
factory and a gateway. If each panel assembled that for itself, every panel would know
the whole wiring, and a change to it would touch all eight.

**The shape.** One class builds the object graph once and hands out the controllers.
`createDefault()` builds the production arrangement; the constructor takes a store and a
gateway, which is what lets a test point the whole platform at a temporary folder and a
demonstration gateway in one line. `start()` and `stop()` move the files and the worker.
Listeners registered on the facade are forwarded to every controller, so a panel
subscribes once.

**What it costs.** A class that mostly delegates, and a single point that knows about
everything. It is worth it because the alternative is eight panels that each do. The
facade holds no rules of its own: every rule is in a controller, which is what keeps it
from growing into the place where logic hides.

---

## 5. Observer, `pattern/observer`

**The problem.** A booking confirmed on the booking screen changes the wallet balance
shown on the payment screen and adds a line to the notification list. Without something
like this, the booking controller would have to know which panels exist, which is the
wrong way round: a controller should not depend on an interface.

**The shape.** `Observable` is the base class every controller extends. A controller fires
a `ModelEvent` carrying what changed and a sentence a panel can show; the panels register
and refresh. The listener list is a `CopyOnWriteArrayList`, because the background worker
fires events from its own thread while the interface thread may be adding a panel. A
listener that throws is logged and the loop carries on, because one broken panel must not
stop the others refreshing, and must not roll back a model change that has already
happened. `ObserverTest` covers that case directly.

**What it costs.** Indirection: reading the code you cannot see from the controller which
panel will react. The trade is accepted because the dependency runs the right way, and
because it is what would let a server replace the panels without the controllers changing.

---

## 6. Strategy, `pattern/strategy`

**The problem.** How much of a cancelled booking is refunded depends on the situation:
everything if the learner cancels more than twenty four hours before, nothing if they
cancel later, everything whatever the time if the tutor was at fault, and nothing on a
session that was delivered. Four answers to one question.

**The shape.** `RefundPolicy` has one method, the amount to refund.
`FullRefundPolicy` and `NoRefundPolicy` implement it, and `RefundPolicySelector` decides
which applies, reading the window from `AppConfig` rather than from a literal. Each policy
can also describe itself in words, which is what the cancellation message shows the
student.

**What it costs.** Two small classes and a selector where a method with an `if` would
work. The gain is that `BookingController.cancelBooking` asks for a policy and applies it,
so the rule is in one place and `RefundPolicyTest` can test the twenty four hour boundary
from both sides without going near a booking controller.

---

## 7. State, `pattern/state`

**The problem.** This is the pattern the platform most needs. A booking passes through
eight states and ten events can be fired at it. That is eighty combinations, and the
approved state transition diagram draws an arrow for thirteen. The other sixty seven must
be refused. Written as a switch, a missing case means a booking slipping sideways: a
learner confirming delivery of a session that never started would pay a tutor for nothing,
and a tutor marking a cancelled booking complete would be paid twice.

**The shape.** `BookingState` is an abstract class with one method per event, each
throwing `IllegalBookingStateException` by default. Each state overrides exactly the
events the diagram allows from it, and `BookingStates.of(status)` maps a status to its
state. `ClosedState` covers completed, cancelled and refunded, which accept nothing, so
three empty classes are not needed.

The point is the default. A state that does not override an event refuses it, so a
transition has to be written to exist. `BookingStateTest` holds the thirteen arrows as a
table and walks all eighty combinations against it, so a transition added later without
an arrow being added to the table fails the build, and an arrow deleted by accident fails
it too.

**What it costs.** Eight classes where a switch would be one method. For a lifecycle with
money attached to its transitions, that is the right trade.

---

## What is deliberately not used

**No builder.** The entity with the most constructor arguments is `Student`, with nine. A
builder would make the construction sites longer rather than shorter, and the tests get
what they need from one small object mother in `src/test/java/com/swapience/Fixtures.java`
instead.

**No decorator on the gateway.** Logging and retries around a payment would be the usual
reason, and the single gateway this platform talks to does neither, so a decorator would
be a layer with nothing in it.

**No repository interface per entity.** `Repository<T>` is one interface and
`CsvRepository<T>` one implementation. A second storage backend would be the reason to
split them, and there is only the one.
