# Refactoring report

Phase C asks for the code to be measured, refactored and measured again. Everything below
is a measurement, not an estimate: the before numbers come from running the four tools
against commit `58eba36`, the after numbers from running the same tools against `main`,
and the reports themselves are in `quality/before/` and `quality/after/`.

The four commits in between are:

| Commit | What it did |
|---|---|
| `b0d20f4` | Fixed the two defects static analysis found |
| `d779eb4` | Split the three longest methods into named steps |
| `a34771a` | Named the file columns and the numbers that carry a rule |
| `3437131` | Acted on the last PMD and SpotBugs findings and recorded the rest |

---

## The numbers

### Metrics, in the rows the brief asks for

| Metric | Before | After |
|---|---:|---:|
| Checkstyle warnings | 125 | 5 |
| PMD violations | 173 | 167 unfiltered, 0 against the team ruleset |
| SpotBugs findings | 38 | 35 unfiltered, 0 against the team filter |
| Longest method (lines) | 57 | 57 |
| Duplicated code blocks | 0 | 0 |
| Test coverage | 89.9% | 90.1% |

Three of those rows need a word of explanation rather than being left to speak for
themselves.

**PMD and SpotBugs are given twice.** Quoting only the filtered figure would be claiming
credit for writing a filter. The unfiltered number barely moved, which is the honest
picture: of 173 PMD violations, three were worth acting on and the rest describe a
disagreement about style rather than a fault. Every rule switched off carries its reason
in `config/pmd-ruleset.xml` and `config/spotbugs-exclude.xml`.

**The longest method did not change.** `createBooking` came down from 57 lines to 18, and
`SampleData.seedIfEmpty` grew to 57 when the administrator account was added to it and
took its place. Section 4.4 says why that one is left alone. The numbers that did move are
the ones in the two packages that hold the rules: longest method in `control/` 57 to 39,
in `repository/` 54 to 25, and methods over 30 lines 10 to 8.

**Duplicated blocks were zero throughout.** The copy and paste detector found nothing at 60
tokens before the refactoring or after it. The duplication that was removed, described as
smell 3 above, was a repeated literal rather than a repeated block, which is what PMD's
`AvoidDuplicateLiterals` catches and what CPD by design does not.

### Static analysis

| Tool | Before | After | Note |
|---|---:|---:|---|
| Checkstyle warnings | 125 | 5 | Same configuration both times |
| PMD, all three categories | 173 | 167 | The unfiltered figure, for comparison |
| PMD, team ruleset | n/a | 0 | `config/pmd-ruleset.xml`, every exclusion with its reason |
| PMD copy and paste, 60 tokens | 0 | 0 | No duplication at either point |
| SpotBugs, all detectors | 38 | 35 | The unfiltered figure |
| SpotBugs, team filter | n/a | 0 | `config/spotbugs-exclude.xml` |

Both PMD and SpotBugs are given twice on purpose. Quoting only the filtered figure would
be a way of claiming credit for writing a filter. The unfiltered figure barely moved,
which is the honest picture: of 173 PMD violations, three were worth acting on and the
rest describe a disagreement about style rather than a fault.

### Size

Measured with `scripts/metrics.py`, which counts method lengths by walking braces rather
than by eye.

| | Before | After |
|---|---:|---:|
| Longest method in `control/` | 57 lines | 39 lines |
| Longest method in `repository/` | 54 lines | 25 lines |
| Methods over 30 lines, `control/` | 5 | 4 |
| Methods over 30 lines, `repository/` | 1 | 0 |
| Methods over 30 lines, whole project | 10 | 8 |
| Methods | 495 | 509 |
| Lines of Java | 9,344 | 9,865 |

The two packages that hold the rules are the ones that moved: the longest method in
`control/` came down from 57 lines to 39, and `repository/` has nothing over thirty lines
left at all.

Across the whole project the longest method is still 57 lines, because
`SampleData.seedIfEmpty` grew when the administrator account was added to it and is now
the longest. That is a list of sample records being created one after another, with no
decision in it to separate, so splitting it would produce `seedStudents`, `seedProfiles`
and `seedListings`, each called once from the next, and a reader would have to follow four
methods to see what the sample data is.

The line count also went up, by about five hundred. Splitting a long method into named
steps adds a signature, a Javadoc block and a call each time, so a line count rising is
what a successful extraction looks like rather than a cost.

### Tests and coverage

| | Before | After |
|---|---:|---:|
| Tests | 371 | 371 |
| Passing | 371 | 371 |
| Line coverage of the core logic | 89.9% | 90.1% |

The test count did not change, which is the point. Every one of the four commits was
verified against the same 371 tests, so each change is known to have preserved behaviour
rather than hoped to have.

---

## The code smells, with before and after

Three smells, each with the file and method it was in, what was wrong with it, the
technique used and the code either side of the change.

### Smell 1: Long Method

**Where.** `control/BookingController.createBooking`, 57 lines. Also
`repository/DataStore.rebuildRelationships` at 54 and
`control/PaymentController.holdPayment` at 50.

**The problem.** `createBooking` was seven guard clauses followed by four steps of actual
work. A reader wanting to know what the method does had to scroll past half a screen of
refusals first, and a reader wanting to know what is checked had to read the whole method
to be sure they had found them all. PMD reported `NPathComplexity` and
`CyclomaticComplexity` on it.

**Technique.** Extract Method, cutting along what the method was doing rather than at an
arbitrary line count.

**Before**

```java
public Booking createBooking(final SessionListing l, final Student st,
                             final LocalDateTime scheduledAt, final String swapSkill)
        throws SwapienceException {
    Validation.requireNotNull(l, "Listing");
    Validation.requireNotNull(st, "Learner");
    Validation.requireNotNull(scheduledAt, "Start time");
    if (!l.isActive()) {
        throw new SwapienceException("That listing is no longer available.");
    }
    if (!st.isVerified()) {
        throw new SwapienceException("Verify your email before booking a session.");
    }
    final int tutorId = l.getProfileId();
    if (tutorId == st.getUserId()) {
        throw new SwapienceException("You cannot book your own listing.");
    }
    if (!scheduledAt.isAfter(LocalDateTime.now())) {
        throw new SwapienceException("Choose a time in the future.");
    }
    if (l.getPrice() < config.getMinimumPrice()) {
        throw new SwapienceException("The smallest session the platform allows is PKR "
                + config.getMinimumPrice() + ".");
    }
    if (swapSkill != null && !l.isAcceptsSwap()) {
        throw new SwapienceException("This tutor does not accept a skill swap.");
    }
    if (!l.isAvailable(scheduledAt)) {
        throw new SlotUnavailableException(scheduledAt);
    }
    final Booking booking = new Booking(...);
    if (swapSkill != null) {
        final SwapOffer offer = new SwapOffer((int) store.offerIds().next(), swapSkill, "");
        booking.setSwapOffer(offer);
        store.swapOffers().save(offer);
        store.swapOffers().link(offer.getOfferId(), booking.getBookingId());
    }
    payments.holdPayment(booking);
    // ... 15 further lines of storing, notifying and announcing
}
```

**After**

```java
public Booking createBooking(final SessionListing l, final Student st,
                             final LocalDateTime scheduledAt, final String swapSkill)
        throws SwapienceException {
    checkBookingIsAllowed(l, st, scheduledAt, swapSkill);

    final Booking booking = new Booking((int) store.bookingIds().next(), l.getListingId(),
            st.getUserId(), l.getProfileId(), scheduledAt, l.getDurationMinutes(),
            LocalDateTime.now());
    if (swapSkill != null) {
        attachSwapOffer(booking, swapSkill);
    }

    // The payment is taken before anything is stored, so a wallet that is short
    // leaves no booking behind for the tutor to answer.
    payments.holdPayment(booking);
    advance(booking, BookingStates.of(booking.getStatus()).paymentHeld(booking));
    store.bookings().save(booking);
    // ...
}
```

The guards moved to `checkBookingIsAllowed`, which later split again into
`checkListingCanBeBooked` and `checkLearnerCanBook` when PMD reported a cyclomatic
complexity of 16 on it. What remains reads as the four steps: make, offer, pay, store.

**Result.** 57 lines to 18. Longest method in `control/` 57 to 39, in `repository/` 54 to
25. All 371 tests still passing.

---

### Smell 2: Magic Numbers

**Where.** 106 of the 125 Checkstyle warnings. The worst were the comma separated column
indices in all nine classes under `repository/`.

**The problem.** `row.get(8)` tells a reader nothing about which field is being read, and
inserting a column in the middle of a file would have meant finding and shifting every
index by hand across the class. The risk was concrete rather than cosmetic: an off by one
here silently writes a department into a semester field, and nothing would fail until
somebody noticed their profile was wrong.

**Technique.** Replace Magic Number with Named Constant.

**Before**

```java
@Override
protected User fromRow(final List<String> row) {
    final int id = Integer.parseInt(row.get(0));
    final String role = row.get(1).toUpperCase(Locale.ROOT);
    final User user;
    if (Admin.ROLE.equals(role)) {
        user = new Admin(id, row.get(2), row.get(3), row.get(4),
                Integer.parseInt(row.get(5)), row.get(13));
    } else {
        final Wallet wallet = new Wallet(Integer.parseInt(row.get(10)),
                Double.parseDouble(row.get(11)), Double.parseDouble(row.get(12)));
        user = new Student(id, row.get(2), row.get(3), row.get(4),
                Integer.parseInt(row.get(5)), row.get(7), row.get(8),
                LocalDate.parse(row.get(9)), wallet);
    }
    user.setVerified(Boolean.parseBoolean(row.get(6)));
    return user;
}
```

**After**

```java
/** Column holding the user id. */
private static final int ID = 0;
/** Column holding STUDENT or ADMIN. */
private static final int ROLE = 1;
/** Column holding the name. */
private static final int FULL_NAME = 2;
// ... one per column, in the order header() writes them

@Override
protected User fromRow(final List<String> row) {
    final int id = Integer.parseInt(row.get(ID));
    final String role = row.get(ROLE).toUpperCase(Locale.ROOT);
    final User user;
    if (Admin.ROLE.equals(role)) {
        user = new Admin(id, row.get(FULL_NAME), row.get(EMAIL), row.get(PASSWORD_HASH),
                Integer.parseInt(row.get(SEMESTER)), row.get(ADMIN_LEVEL));
    } else {
        final Wallet wallet = new Wallet(Integer.parseInt(row.get(WALLET_ID)),
                Double.parseDouble(row.get(BALANCE)),
                Double.parseDouble(row.get(HELD_AMOUNT)));
        user = new Student(id, row.get(FULL_NAME), row.get(EMAIL), row.get(PASSWORD_HASH),
                Integer.parseInt(row.get(SEMESTER)), row.get(STUDENT_ID),
                row.get(DEPARTMENT), LocalDate.parse(row.get(JOIN_DATE)), wallet);
    }
    user.setVerified(Boolean.parseBoolean(row.get(IS_VERIFIED)));
    return user;
}
```

Fifty eight indices named this way across nine classes. The file format now reads off the
class instead of having to be inferred from the header string.

**Result.** Checkstyle 125 warnings to 5.

Not every magic number was named. The 53 pixel sizes, grid positions and insets in the
Swing panels were left as literals, because a `GridLayout(3, 2)` states the shape of the
grid on the line that builds it and naming the three and the two would hide it. That
decision is recorded in `config/checkstyle-suppressions.xml` with the reason beside it.

---

### Smell 3: Duplicated Code

**Where.** The half paisa comparison tolerance, written as the literal `0.005` in five
places in `entity/Wallet` and once in `control/PaymentController`. Separately, the string
`"Session " + id` in two messages in `BookingController` and the label `"Booking"` in six
validation calls in the same file, which PMD reported as `AvoidDuplicateLiterals`.

**The problem.** Six copies of a number that defines what "the same amount of money" means.
If a rounding question ever forced that number to change, five of the six would be found
and the sixth would quietly compare balances by a different rule.

**Technique.** Extract Constant, pulled up to the class that already owned the concept.

**Before**

```java
// entity/Wallet.java, in four separate methods
if (amount <= 0.0d || amount > balance + 0.005d) {
    return false;
}
...
assert balance >= -0.005d : "A debit drove a wallet below zero.";
...
if (amount <= 0.0d || amount > heldAmount + 0.005d) {

// control/PaymentController.java
if (wallet.getBalance() + 0.005d < amount) {
    throw new InsufficientBalanceException(wallet.getBalance(), amount);
}
```

**After**

```java
// util/Money.java, where the concept already lived
/**
 * Half a paisa, the largest difference that still counts as the same amount.
 *
 * <p>Public because the controllers compare money too. Without it a balance of
 * 299.999999 would be treated as short of a 300 rupee session, which is a rounding
 * artefact rather than a real shortfall.</p>
 */
public static final double TOLERANCE = 0.005d;

// entity/Wallet.java
if (amount <= 0.0d || amount > balance + Money.TOLERANCE) {
    return false;
}
assert balance >= -Money.TOLERANCE : "A debit drove a wallet below zero.";

// control/PaymentController.java
if (wallet.getBalance() + Money.TOLERANCE < amount) {
    throw new InsufficientBalanceException(wallet.getBalance(), amount);
}
```

`Money.equal` already used the same constant privately, so after this change a balance and
a price are compared the same way everywhere in the platform rather than in two places
that happened to agree.

**Result.** PMD `AvoidDuplicateLiterals` cleared, and the copy and paste detector reports
no duplicated blocks at 60 tokens, as it did before.

---

## What each change was for

### Fixing the two defects, `b0d20f4`

Both are in `defects.md` with their full story. In short: `CsvRepository.flush` read
`getParent()` twice and checked it once, and `LoggingConfig.init` threw away the result of
`mkdirs()` and so reported the wrong reason when the log directory could not be created.
Neither was dangerous. Both were worth the five minutes.

### Splitting the three longest methods, `d779eb4`

PMD reported `NPathComplexity` and `CyclomaticComplexity` on these three, and the metrics
script put the longest at 57 lines. The split follows what each method was actually doing,
rather than cutting at a line count.

**`BookingController.createBooking`, 57 to 18 lines.** The method was seven guard clauses
followed by four steps. The guards moved to `checkBookingIsAllowed` and the swap offer to
`attachSwapOffer`, so what remains reads as the four steps: make the booking, attach the
offer, take the payment, store it. A reader who wants to know what is checked goes to the
method named after checking.

**`DataStore.rebuildRelationships`, 54 to 10 lines.** This one puts the object graph back
together after the flat files are read, by reattaching five different kinds of
relationship. It is now five methods named after those five, so a reader asking how
reviews get reattached reads `linkPaymentsOffersAndReviews` instead of finding the right
third of a long loop.

**`PaymentController.holdPayment`, 50 to 29 lines.** `paymentFor` covers creating the
payment on the first attempt, `takeFromWallet` covers the three steps of check, capture
and hold. The lock, the assertions and the money invariant stay in `holdPayment`, because
they are about the operation as a whole.

Behaviour unchanged; the same 371 tests pass.

### Naming the file columns and the numbers that carry a rule, `a34771a`

Of the 125 Checkstyle warnings, 106 were `MagicNumber`. They were not all the same kind of
problem, so they were not all treated the same way, and that distinction is the point of
this commit.

**Named, because a reader needs the number to mean something.**

The comma separated column indices in all nine repositories. `row.get(8)` said nothing,
and inserting a column in the middle of a file would have meant finding and shifting every
index by hand. Each repository now declares the columns its own header writes, so the file
format reads off the class. Fifty eight indices, and the risk they carried was real: an
off by one here silently puts a department into a semester field.

The half paisa comparison tolerance, which appeared as `0.005` in five places in `Wallet`
and once in `PaymentController`, is now `Money.TOLERANCE` in all six, so a balance and a
price are compared the same way everywhere.

The forty eight hour, twenty four hour and fifteen minute defaults in `AppConfig`, the one
week availability window in `BookingController`, and the five digit meeting code range in
`Booking`.

**Left as literals, with the reason in `config/checkstyle-suppressions.xml`.**

The pixel sizes, grid positions, column widths and insets in the Swing panels, 53 of them.
A `GridLayout(3, 2)` states the shape of the grid on the line that builds it, and naming
the three and the two would take that away. The seeded demonstration records in
`SampleData` are data rather than rules, and naming them would suggest they mean
something.

Checkstyle 125 to 5. The five that remain are all `HiddenField` on a parameter named after
the field it sets, in `restore(accepted, answered)`, `cancel(reason)`, `login(email)` and
a panel constructor. Those are the clearest names those parameters can have.

### The last findings, and recording the rest, `3437131`

Four more things were worth changing:

- `AuthController` held the signed in user in a field it set to `null` on logout. It now
  holds an `Optional`, so nothing is assigned null and the callers no longer have to
  wonder whether it can be.
- `BookingController` repeated `"Session " + id` in two messages and the label `"Booking"`
  in six validation calls. Both are now named once.
- `checkBookingIsAllowed`, created by the earlier split, had a cyclomatic complexity of
  16: seven guards with compound conditions. It split along a natural line, into what has
  to be true of the listing and what has to be true of the learner and the slot they
  chose.
- `AppConfig` read `config.properties` through the class loader. It now reads it through
  the class, which behaves the same inside a jar and does not depend on which loader found
  the class. Verified by running the jar and watching the settings load.

Everything else was recorded, with the reason, in `config/pmd-ruleset.xml` and
`config/spotbugs-exclude.xml`.

---

## The findings that were not acted on

This is the part of the report most worth reading, because a clean dashboard is easy to
produce by switching rules off and the question is whether each decision holds up.

| Finding | Count | Why it was left |
|---|---:|---|
| `EI_EXPOSE_REP` and `EI_EXPOSE_REP2` | 24 | Asks for a defensive copy of the wallet a student returns, the repositories `DataStore` returns and the controllers the facade returns. A copy of a wallet would take a top up and then throw it away, and a copy of a controller would not hold the lock that stops the same money being spent twice. The design depends on these being the same object, which is what the approved class diagram draws |
| `ConstructorCallsOverridableMethod` | 38 | Every Swing panel calls `setLayout` and `setBorder` in its constructor, because that is how a `JPanel` subclass is written. PMD cannot tell a library method from one of ours |
| `AvoidFieldNameMatchingMethodName` | 34 | `DataStore.users()` beside the `users` field, `BookingState.status()` beside `status`. The approved design names them that way, and `getUsersRepository()` is longer and says less |
| `GuardLogStatement` | 24 | Every log call already uses the parameterised form, which does not build the message unless the record is published. PMD wants an `isLoggable` guard on top, which would wrap two lines around every log line for no further saving |
| `LawOfDemeter` | 21 | `booking.getPayment().getAmount()`. A connected object graph is the design; a delegating method per hop would add methods without adding information |
| `CT_CONSTRUCTOR_THROW` | 12 | Every entity constructor that validates its arguments. The rule guards against a finalizer attack, which needs a subclass an attacker controls, and this is a desktop application with no untrusted caller. Failing where the bad value arrives is what keeps a damaged row out of the files |
| `AvoidLiteralsInIfCondition` | 13 | `if (amount <= 0.0d)`. Zero is zero |
| `SimplifyBooleanReturns` | 12 | Reported on `equals`, asking for the identity fast path to be folded into the returned expression. The three part shape, identity then type then field, is the one a reader recognises |
| `TooManyMethods`, `DataClass`, `GodClass`, `ExcessiveImports`, `CouplingBetweenObjects` | 14 | Reported on `DataStore` and the controllers. Each is already one responsibility, and splitting one to satisfy a method count would scatter a single idea across two files |
| `AvoidCatchingGenericException` | 7 | Caught in exactly three places, each with a comment and a test: a damaged row must not stop the files loading, a broken view must not stop the others refreshing, a failing booking must not stop the worker |
| `AbstractClassWithoutAbstractMethod` | 1 | `Observable` carries the add, remove and fire behaviour every controller shares, and nothing else. That is what a shared base class looks like |
| `UseVarargs` | 2 | On `PasswordHasher.hash(char[])`. A password is one array, not a list of arguments, and a varargs parameter would make `hash()` with no argument compile |

Two of these were changed in the course of considering them, which is worth saying because
it shows the rules were read rather than dismissed: `SimplifyBooleanReturns` prompted
rewriting all ten `equals` methods to use Java 17 pattern matching, which removed a cast
from each even though the rule itself still fires on the identity check;
`GuardLogStatement` prompted converting four log calls that were still concatenating
strings to the parameterised form.

---

## What was not refactored, and why

**The Swing panels.** They are long, repetitive, and would benefit from a shared form
builder. They were left alone because they carry no rules, because they are not covered by
tests, and because an untested refactoring of untested code is how a working demonstration
gets broken the day before it is due. The right time is after the panels have tests.

**`SampleData.seedIfEmpty`, 48 lines.** It is a list of records being created, one after
another. Splitting it would produce `seedStudents`, `seedProfiles`, `seedListings`, each
called once from the next, and the reader would then have to follow four methods to see
what the sample data is.

**The entity getters and setters.** PMD's `DataClass` fires on several of them. An entity
with mostly data and a few rules is what an entity layer is; the rules that belong to the
data, the rate ceiling, the fee, the slot clash, the review range, are all on the entity
rather than in a controller, which is the part that matters.
