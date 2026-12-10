# Concurrency

Three threads touch the model.

| Thread | What it does |
|---|---|
| The Swing event dispatch thread | Everything a student clicks |
| The background worker | Settles sessions nobody answered, drops bookings nobody paid for, saves the files |
| The main thread | Starts the application and hands over, then does nothing |

Two of those change money, which is what makes this worth being careful about.

## The background worker

`control/AutoConfirmWorker`, a `ScheduledExecutorService` with one daemon thread, running
every thirty seconds. Daemon so that closing the window ends the application rather than
leaving a thread holding it open.

Each pass does three things:

1. **Settles** every booking that has been awaiting the learner's confirmation for longer
   than the window in `AppConfig`, forty eight hours. This is requirement FR13: a tutor
   who delivered a session must get paid even if the learner never comes back.

2. **Cancels** every booking left pending longer than the payment timeout, fifteen
   minutes. Under normal use a booking is paid for inside `createBooking`, so this only
   fires on a booking left pending by something outside the controller, which is what a
   crash between the two steps would look like.

3. **Saves** the files, so a crash loses at most thirty seconds of work.

**Testing it.** Waiting forty eight real hours is not a test. `runOnce(now)` takes the
current time as an argument, so a test hands it a time of its choosing and the production
schedule passes `LocalDateTime.now()`. `AutoConfirmWorkerTest` then checks the boundary
from both sides: at forty seven hours fifty nine minutes the learner still has the last
word, and a minute later the tutor is paid. Taking the clock as an argument is the single
thing that makes the worker testable at all.

**Running twice is safe.** Each settlement goes through
`BookingController.confirmDelivery`, which goes through the state machine, which refuses
`autoConfirm` on a booking already completed. `runOnce_twiceAfterTheWindow_paysTheTutorOnlyOnce`
checks that the second pass pays nothing.

**One failure does not stop the pass.** Each booking is settled inside its own try. A
booking that cannot be settled is logged and the pass carries on, because an exception
escaping a scheduled task cancels the schedule, which would silently stop every later
settlement.

## The lock on the money

`PaymentController` holds a `ReentrantLock`. `holdPayment`, `releaseToTutor`,
`processRefund` and `topUp` each take it for their whole body.

The reason is a read then write on a wallet. `holdPayment` reads the balance, decides it
is enough, and then moves the money. Between those two steps another thread could do the
same, and both would decide the same three hundred rupees were available. One wallet, two
sessions, one payment.

The lock is on the controller rather than on the wallet because a release touches two
wallets, the learner's and the tutor's. Locking each wallet in turn would let two
settlements take them in opposite orders and deadlock. One lock over every money operation
cannot deadlock, and this is a desktop application where no student is contending with
another, so the contention the single lock costs is nil.

**The test.** `PaymentControllerTest.twentyThreadsPayingAtOnce_spendTheMoneyOnlyOnce`
funds a wallet with exactly one session's price, then has twenty threads book twenty
different slots at the same moment, released together from a `CountDownLatch` so they
genuinely race. Exactly one succeeds, nineteen are refused, and the wallet ends with
nothing spendable and the price held. Without the lock this test fails.

## What is shared, and how

| | |
|---|---|
| **The stores** | `ConcurrentHashMap` inside each repository, so a read from the interface thread during a worker write cannot see a half built map or throw |
| **The listener lists** | `CopyOnWriteArrayList` in `Observable`. The worker fires events while the interface thread may be adding a panel. Iteration is over a snapshot, so a listener added during delivery hears the next event rather than breaking the current one, which `ObserverTest` records |
| **The id generators** | `AtomicLong` in `IdGenerator`, so two threads creating a booking at the same moment cannot get the same id |
| **The money** | The lock above |
| **The wallet fields** | Only ever touched while the lock is held |

## Getting back onto the interface thread

Swing components may only be touched from the event dispatch thread. The worker runs on
its own thread, so an event it fires reaches a panel on the wrong thread. Every panel's
listener therefore wraps its refresh in `SwingUtilities.invokeLater`, which queues the
work onto the interface thread.

Without this the symptom would not be a crash. It would be a label that is occasionally
blank, or a table that redraws wrongly once in fifty runs, which is the kind of bug that
is hard to find and easy to blame on something else.

## Shutting down

`SwapienceFacade.stop` stops the worker and then saves. `AutoConfirmWorker.stop` calls
`shutdown`, waits up to five seconds for the current pass to finish, and then
`shutdownNow`. Waiting matters: a pass interrupted in the middle of a settlement would
leave money held against a booking that had already been marked complete. Saving after
the worker has stopped means nothing is writing to the stores while they are being
written out.

`stop` is safe to call twice, which `SwapienceFacadeTest.stop_canBeCalledTwiceWithoutComplaint`
checks, because the window closing and the shutdown hook can both reach it.
