# Test plan

371 JUnit 4 tests across 29 classes, all passing. 90.1 percent line coverage of the core
logic, against the 70 percent the assignment asks for.

```bash
mvn test                              # runs them
mvn verify                            # runs them and the quality gates
open docs/coverage/index.html         # the JaCoCo report
```

The tests live in `src/test/java`, mirroring the main package structure, and use assertions
turned on with `-ea` so the preconditions in `docs/specifications.md` are checked too.

---

## How the cases were chosen

Not by writing a test per method. Each rule the platform enforces was taken in turn, its
input split into partitions, and the boundary between two partitions tested from both
sides. The boundary is where the bugs are: an off by one on the free cancellation window
is the difference between a learner keeping their money and losing it, and nobody notices
until it happens to them.

The windows and limits that got this treatment:

| Rule | Boundary | Tested at |
|---|---|---|
| Free cancellation, FR10 | 24 hours before the session | exactly 24 hours, and one minute later |
| Automatic settlement, FR13 | 48 hours after delivery is claimed | 47 hours 59 minutes, and 48 hours |
| Unpaid booking timeout | 15 minutes | 14 minutes, and 16 minutes |
| Rate ceiling, FR14 | 5 and 20 sessions, averages of 4.0 and 4.5 | each threshold, and one step below it |
| Review score, FR12 | 1 and 5 | 0, 1, 5 and 6 |
| Wallet debit | the balance | one paisa under, exactly it, one paisa over |
| Slot clash, FR7 | the session's start and end | ending as it starts, overlapping by a minute, the same slot, starting as it ends |
| Session price | the platform floor | just under, exactly, just over |

---

## The state machine

This is the part with the most to go wrong, so it is tested differently from the rest.

The approved state transition diagram has eight states and ten events. Eighty
combinations; the diagram draws thirteen arrows.
`BookingStateTest.approvedDiagram()` holds those thirteen as a table, which is the diagram
transcribed, and three tests then use it:

- **every arrow works**, leading to the state the diagram says it does;
- **no combination the diagram leaves out is accepted**, which walks all eighty and fails
  with the name of any extra one;
- **the counts agree**, so an arrow added to the code without being added to the table
  fails, and an arrow deleted by accident fails too.

That last point is what the table buys. A test per transition would pass happily while a
fourteenth transition was quietly added somewhere.

---

## Concurrency

`PaymentControllerTest.twentyThreadsPayingAtOnce_spendTheMoneyOnlyOnce` funds one wallet
with exactly one session's price and has twenty threads book twenty different slots at the
same instant, released together from a `CountDownLatch`. Exactly one succeeds. Removing the
lock from `PaymentController` makes it fail, which is how we know it is testing the lock
and not the absence of a race.

`AutoConfirmWorkerTest` takes the clock as an argument rather than sleeping, so the forty
eight hour rule is tested in milliseconds.

---

## Persistence

`PersistenceTest` does what a marker would do: closes the platform, opens it again from the
same folder, and checks the object graph came back. The relationships are the part that is
easy to get wrong, because a file can only hold an id, so each test reaches an object
through another object rather than only checking a row was read: a tutor profile through
its student, a listing through its profile, a payment and a review through their booking.

It also covers what happens when the files are not perfect: a row that cannot be parsed is
skipped and the good rows still load, a field containing a comma survives the round trip,
and two saves leave no temporary file behind.

---

## The classes

| Test class | Tests | What it covers |
|---|---|---|
| `WalletTest` | 19 | Credit, debit, hold, release, settle, and the money invariant |
| `PaymentTest` | 12 | The fee, the tutor's share, and the four payment states |
| `TutorProfileTest` | 19 | The rate ceiling at every threshold, and the rating average |
| `ReviewTest` | 11 | The score range, from both sides of both ends |
| `SessionListingTest` | 12 | The slot clash check, seven positions around a booked slot |
| `BookingTest` | 10 | Confirm, cancel, mark complete, and what the booking itself refuses |
| `UserTest` | 13 | Sign in, and what each administrator level is allowed to do |
| `SwapOfferTest` | 11 | An offer answered once and once only |
| `SmallEntityTest` | 14 | The skill, the notification and the registration form data |
| `BookingStateTest` | 15 | The transition table, as described above |
| `RefundPolicyTest` | 11 | The twenty four hour boundary, and the three situations |
| `PaymentFactoryTest` | 5 | Money or swap, and where the policy lives |
| `PaymentGatewayTest` | 15 | Both gateways through one interface, and every status code |
| `ObserverTest` | 9 | Delivery, removal, and a listener that throws |
| `AppConfigTest` | 7 | One instance, and the figures the rest of the suite relies on |
| `SwapienceFacadeTest` | 10 | The wiring, the session, and start and stop |
| `AuthControllerTest` | 14 | Registration, the domain rule, and password storage |
| `ProfileControllerTest` | 11 | Approval before publishing, and the price range |
| `SearchControllerTest` | 17 | Search and all four filters |
| `BookingControllerTest` | 30 | The whole lifecycle, and every refusal along it |
| `PaymentControllerTest` | 18 | Hold, release, refund, the invariant, and the race |
| `ReviewControllerTest` | 11 | One review per completed session, and its effect on the ceiling |
| `AutoConfirmWorkerTest` | 13 | The two timers, from both sides |
| `NotificationServiceTest` | 7 | Delivery and the unread count |
| `PersistenceTest` | 15 | Save, reopen, and damaged input |
| `MoneyTest` | 9 | Rounding at the half paisa, and accumulated drift |
| `ValidationTest` | 10 | Every check the controllers make on panel input |
| `PasswordHasherTest` | 14 | One way storage, per account salt, and damaged stored forms |
| `CsvUtilTest` | 9 | Fields containing commas and quotes |
| **Total** | **371** | |

---

## Coverage

Line coverage of the core logic, from `docs/coverage/`:

| Package | Line | Branch |
|---|---|---|
| `control` | 93.0% | 70.3% |
| `repository` | 94.9% | 69.7% |
| `pattern.state` | 95.8% | 75.0% |
| `pattern.strategy` | 100% | 100% |
| `pattern.factory` | 100% | 100% |
| `pattern.observer` | 100% | 75.0% |
| `pattern.facade` | 95.2% | n/a |
| `pattern.adapter` | 90.8% | 67.6% |
| `pattern.singleton` | 78.8% | 50.0% |
| `entity` | 82.9% | 57.2% |
| `util` | 86.7% | 93.9% |
| `exception` | 78.9% | n/a |
| **Overall** | **90.1%** | **67.5%** |

### What is excluded, and why

`com.swapience.boundary`, `Main`, `SampleData` and `LoggingConfig` are left out of the
figure, which the assignment permits for interface classes. They are excluded because a
test that drove a Swing panel would be testing Swing, and because including them would
let a high number hide thin coverage of the logic. They are exercised by hand against
`docs/demo-script.md` instead.

### What the uncovered lines are

The missing ten percent is mostly `toString` and `equals` on entities that no test
compares, and a few `IOException` branches that need a file the operating system will not
let us write. Branch coverage is lower than line coverage because the entity constructors
validate several arguments each and the tests do not pass a bad value for every one of
them individually.

Both figures were measured, not estimated: `docs/coverage/jacoco.csv` holds the per class
numbers and the HTML report shows the uncovered lines in red.
