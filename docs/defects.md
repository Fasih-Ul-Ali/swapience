# Defects found during construction

Four defects were found and fixed while the platform was being built. Each entry says how
it was found, because that is the part worth knowing: two were found by a tool, one by a
test that was written to check something else, and one by reading the code against the
requirement it was meant to implement.

---

## 1. A tutor could publish a listing nobody could book

| | |
|---|---|
| **Severity** | Medium |
| **Found by** | Writing `ProfileControllerTest.publishListing_belowTheMinimumPrice_isRefused`, which failed because nothing was refused |
| **Fixed in** | `58eba36`, before the baseline was recorded |
| **Status** | Closed |

**What happened.** `BookingController.createBooking` checked that the listing's price was
at or above the platform floor of one hundred rupees. `ProfileController.publishListing`
did not. A tutor could therefore publish a listing at fifty rupees, see it appear in
search, and wait. The first learner to try to book it would be turned away by a rule they
had nothing to do with, and would have no way of knowing the listing was the problem.

**Why it was there.** The floor was added to the booking path, which is where the money
moves, and the publishing path was not revisited. Each path was individually sensible.

**The fix.** The same check at publish time, so the tutor finds out immediately and can
price the listing properly:

```java
if (l.getPrice() < config.getMinimumPrice()) {
    // Checked here as well as at booking time. Without this a tutor could publish
    // a listing below the floor and only find out when a learner, who did nothing
    // wrong, was turned away at the payment step.
    throw new SwapienceException("The smallest session the platform allows is PKR "
            + config.getMinimumPrice() + " an hour.");
}
```

**What stops it coming back.** `publishListing_belowTheMinimumPrice_isRefused`.

**What it taught us.** A rule that belongs at the point money moves usually also belongs
at the point the data is created. The two checks are not duplication: one protects the
money, the other gives the person who can fix the problem a chance to fix it.

---

## 2. `CsvRepository.flush` read a value twice and checked it once

| | |
|---|---|
| **Severity** | Low |
| **Found by** | SpotBugs, `NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE` |
| **Fixed in** | `b0d20f4` |
| **Status** | Closed |

**What happened.**

```java
if (file.getParent() != null) {
    Files.createDirectories(file.getParent());
}
```

The guard was correct, but `getParent()` was called twice. The second call is the one
whose result is used, and nothing in the code said it had to return the same thing as the
first. SpotBugs could not see that it did, and nor could a reader.

**The fix.** Read it once into a local, which is both correct and clearer.

**What it taught us.** A null check on an expression rather than on a variable only
protects the call you wrote it next to. This one happened to be safe because `Path` is
immutable; the same shape over a mutable object would have been a real bug.

---

## 3. `LoggingConfig` reported the wrong reason when the log file could not be opened

| | |
|---|---|
| **Severity** | Low |
| **Found by** | SpotBugs, `RV_RETURN_VALUE_IGNORED_BAD_PRACTICE` |
| **Fixed in** | `b0d20f4` |
| **Status** | Closed |

**What happened.** The result of `new File(LOG_DIR).mkdirs()` was thrown away. If the
directory could not be created, the `FileHandler` on the next line threw an
`IOException`, which was caught, and the log said "Could not open the log file". The
behaviour was never wrong, the application carried on with console logging as intended,
but the message pointed at the file rather than at the directory, which is where somebody
diagnosing it would have had to look.

**The fix.** Check the result and say what actually failed, then keep the console handler.

**What it taught us.** An ignored return value is not always a missing check. Sometimes
the check happens later by accident, and the cost is a misleading message rather than a
crash, which is harder to notice and no less annoying.

---

## 4. The audit test's own fixture was wrong

| | |
|---|---|
| **Severity** | None, in the application |
| **Found by** | A failing test in the earlier iteration of this project |
| **Status** | Closed |

**What happened.** An earlier iteration kept a double entry ledger and had a test that
walked it looking for a wallet whose balance did not match the movements recorded against
it. The test failed. The ledger was right: the test's fixture had set an opening balance
by construction rather than by recording a movement, so the audit correctly reported a
balance with nothing behind it.

**The fix.** The fixture funds the wallet through a movement, like everything else does.

**Why it is in this list.** The defect was in the test, but the finding was real: a wallet
can only hold money that arrived through an operation. The current `Wallet` enforces that
by construction, since `credit` is the only way in and `settleHold` the only way out, and
`TestFixture` funds every account through `PaymentController.topUp`.

**What it taught us.** When a test that checks an invariant fails, the invariant is
usually right. The first instinct, that the test is too strict, was wrong.

---

## Open defects

None.

## Findings that were deliberately not changed

Static analysis reported a further 167 PMD violations and 35 SpotBugs findings that were
examined and left alone, because acting on them would have made the code worse. They are
not defects, and each carries its reason in `config/pmd-ruleset.xml` and
`config/spotbugs-exclude.xml`. The summary is in `refactoring-report.md`. The largest
group, `EI_EXPOSE_REP`, asks for defensive copies of the wallet, the controllers and the
repositories; a copy of a wallet would take a top up and then throw it away, so the
finding is wrong about this program.
