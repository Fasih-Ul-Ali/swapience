# Error handling

## The hierarchy

```
Exception
  └── SwapienceException                 anything a student can cause
        ├── InvalidEmailDomainException  an address outside @students.au.edu.pk
        ├── SlotUnavailableException     the chosen slot overlaps an open booking
        ├── InsufficientBalanceException the wallet does not hold the price
        ├── IllegalBookingStateException the event does not belong to this state
        └── DisputeException             a dispute cannot be raised or settled
```

`SwapienceException` is checked, and that is on purpose. Every one of these is something
the person using the application did, so the compiler should make the caller decide what
to tell them. A panel that forgot to catch one would not compile.

`IllegalArgumentException` is used instead for a caller mistake: a null booking, an empty
name, a negative amount. Those are programming errors, not student errors, and there is
nothing useful to say to a student about them.

## What each one is for

| Exception | Thrown when | What the student sees |
|---|---|---|
| `InvalidEmailDomainException` | Registration with another domain | Use your `@students.au.edu.pk` email, with the address they typed |
| `SlotUnavailableException` | The slot overlaps an open booking | That time is taken, with the time they chose |
| `InsufficientBalanceException` | The wallet is short | What the wallet holds and what is needed, both in rupees |
| `IllegalBookingStateException` | The event is not on the diagram from this state | What they tried and what state the booking is in |
| `DisputeException` | A dispute with no reason, or settled by a moderator | Why it was refused, and what to do instead |

Each message is written for a student rather than for a log. The panel shows it as it is,
so `InsufficientBalanceException` carries both figures: "Your wallet holds PKR 100.00 but
PKR 300.00 is needed" tells the learner how much to top up, which "insufficient funds"
does not.

## Where exceptions are caught

**At the panel.** Every button handler catches `SwapienceException` and puts the message
in a dialog. This is the only place a student facing exception is caught, which is what
keeps the controllers free of interface code.

**Three places catch `RuntimeException` on purpose.** Each has a comment saying why, and
PMD's `AvoidCatchingGenericException` is switched off for them in
`config/pmd-ruleset.xml` with the same reason:

1. `CsvRepository.loadAll`, around reading one row. A damaged row must not stop the
   application from opening. The row is logged with its line number and skipped, so the
   rest of the data is still usable.
   `PersistenceTest.aDamagedRowIsSkippedRatherThanStoppingTheLoad` covers it.

2. `Observable.fireEvent`, around notifying one listener. One broken panel must not stop
   the others refreshing, and must not roll back a model change that has already
   happened. `ObserverTest.aListenerThatThrows_doesNotStopTheOthersFromHearingIt` covers
   it.

3. `AutoConfirmWorker.runOnce`, around settling one booking. A booking that cannot be
   settled must not stop the worker settling the rest, and must not kill the scheduled
   task, which would silently stop every later settlement.

In all three, letting the exception out is worse than what the rule guards against. In
none of them is the exception swallowed: each is logged at `WARNING` or `SEVERE` with
enough context to find it.

## Validation

`util/Validation` holds the checks the controllers make on what a panel sends them:
`requireUniversityEmail`, `requireText`, `requirePositive`, `requireNotNull`. They return
the cleaned value, which is what lets a controller write

```java
this.store = Validation.requireNotNull(store, "Store");
```

in one line instead of three. `requireText` trims, `requireUniversityEmail` lower cases,
and `requirePositive` rounds to the paisa, so the value a controller works with is already
in the shape it should be.

## Failing before changing anything

The rule the whole platform follows: check everything first, then change things. Nothing
is half done.

`createBooking` is the clearest case. It runs seven checks, takes the payment, and only
then stores the booking and attaches it to the listing and the learner. If the wallet is
short, the payment throws and nothing has been stored, so there is no orphan booking for
the tutor to answer.

`CsvRepository.flush` applies the same idea to the file. It writes the whole file to a
temporary name and then moves it over the original with `REPLACE_EXISTING`. A move on the
same filesystem is atomic, so a save interrupted halfway leaves either the old file or the
new one, never a half written one. The alternative, writing in place, would mean a power
cut during a save losing every record.

## Logging

`java.util.logging`, configured in `util/LoggingConfig`, writing to the console and to
`logs/swapience.log`.

| Level | Used for |
|---|---|
| `INFO` | Something happened that a reader of the log would want: a sign in, a booking, money held or released |
| `WARNING` | Something was refused or skipped and the application carried on: a damaged row, a refused sign in, a listener that threw |
| `SEVERE` | The application could not do what it was asked: a file that could not be written |

A refused sign in is logged with the address but never with the password, and a hash is
never logged. Log calls use the parameterised form, `LOG.log(Level.INFO, "{0}", value)`,
which does not build the message unless the record is published.
