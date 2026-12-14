# Demonstration script

Ten minutes, showing the four things that are hard to do rather than the four that are
easy. Start from a deleted `data` folder so the sample records are seeded in front of the
audience.

```bash
rm -rf data logs
java -jar target/swapience-1.0.0.jar
```

Then open `http://localhost:8080`. Every sample account uses the password
`swapience123`.

Have two browser windows side by side before you begin, one for the learner and one for
the tutor, so the audience watches the same booking change on both at once. A private
window makes the second one easy, since it keeps its own sign in.

If the machine has no browser available, the same walkthrough works in the desktop
window, started with `java -jar target/swapience-1.0.0.jar --desktop`.

---

## 0. Before you start, 30 seconds

Say what the platform is in one sentence: a student who is good at something teaches it, a
student who needs it learns it, and pays in rupees or in a skill of their own. Only Air
University addresses, so the two can find each other on campus.

Then say what you are going to show: the money, the state machine, the background worker,
and the quality gates. Those are the four parts with something to look at.

---

## 1. The domain restriction, 1 minute

**Register** with a Gmail address. It is refused, with the address shown back.

Say why: this is the one rule that makes the platform accountable. Anybody can join a
platform with an open sign up and vanish; a student with a roll number can be looked up.

Then register properly as `242189@students.au.edu.pk`, and point out that the new account
cannot sign in until the address is confirmed. Press **Confirm my email** and sign in.

> If asked why it is a button rather than a real link: sending mail needs a mail server
> the university would have to provide. The confirmation step itself is real; only the
> delivery is stubbed.

---

## 2. The money, 3 minutes

This is the part worth the most time.

Sign in as **Bilal**, `242102@students.au.edu.pk`. His wallet shows PKR 2000 spendable and
PKR 300 held, because the sample data has him booked into one session already.

**Point at the two figures.** The held PKR 300 is still his. It is not Ayesha's yet.

Search `figma`, open Ayesha's listing, and book a second session. Watch the spendable
balance drop by 300 and the held amount rise by 300. **The total did not change.** That is
the invariant the whole payment design rests on, and it is what makes a hold reversible
and a payment not.

Now try to book a third session, and a fourth, until the wallet runs out. The refusal says
what the wallet holds and what is needed. Then point out what did **not** happen: no
booking was created. The payment is taken before anything is stored, so Ayesha never sees
a booking Bilal could not pay for.

Sign in as **Ayesha**, `242101@students.au.edu.pk`, and mark the session delivered. Her
balance does not move. Say it out loud: the tutor saying a session happened is not the
same as it having happened.

Back as Bilal, confirm it. Now Ayesha has PKR 255 and the platform has PKR 45. Fifteen
percent, taken only on a session that actually completed.

---

## 3. The state machine, 2 minutes

Find a session that has not started and try to confirm delivery of it. It is refused, and
the message names the state the booking is in.

Say what is behind that. The approved state transition diagram has eight states and ten
events. Eighty combinations; the diagram draws thirteen arrows. Every state is a class, and
a state that does not override an event refuses it, so a transition has to be written to
exist.

If you have a terminal open, this is the test worth showing:

```bash
mvn test -Dtest=BookingStateTest
```

It holds the thirteen arrows as a table and walks all eighty combinations against it. Say
why that matters: a test per transition would pass happily while a fourteenth was quietly
added.

### The dispute path

Still worth a minute. Book a session, have the tutor mark it delivered, then **raise a
dispute** instead of confirming. The money stays held: neither of them has it.

Sign in as `office@students.au.edu.pk` and open the **Administration** tab. Settle it for
the learner; the PKR 300 goes back to spendable. Settle it the other way and the tutor is
paid as normal.

Then show the permission: a moderator cannot settle a dispute, because settling one moves
money held on behalf of two people. The screen says so rather than quietly doing nothing.

---

## 4. The background worker, 1 minute

The forty eight hour rule is the one thing you cannot demonstrate live, so demonstrate the
test instead:

```bash
mvn test -Dtest=AutoConfirmWorkerTest
```

Explain the design decision rather than the result: `runOnce` takes the current time as an
argument, so the test hands it a time of its choosing and the production schedule passes
`LocalDateTime.now()`. That one choice is what makes a forty eight hour rule testable in
milliseconds, and the test checks both sides of the boundary, at forty seven hours fifty
nine minutes and at forty eight hours.

Worth adding: the worker is a daemon thread, so closing the window ends the application
rather than leaving a thread holding it open.

---

## 5. Approval, 1 minute

As the office account, open the approval queue. Bilal has asked to teach and is waiting.

Point out what being unapproved means: his listing would not appear in anyone's search.
Approve him, then search for Java and show it appearing.

---

## 6. Persistence and the quality gates, 2 minutes

Close the window. Open `data/users.csv` in a spreadsheet, or just `cat` it.

Two things to point out:

1. **The passwords are not there.** What is stored is a salt and a derived key, which the
   application can check a password against but cannot turn back into one. Two accounts
   with the same password have different stored forms.
2. **Each file is written through a temporary name and then moved.** A move on the same
   filesystem is atomic, so a save interrupted halfway leaves either the old file or the
   new one, never a half written one.

Start the application again and sign in as Bilal. Everything is as it was, including the
held amount, which came back as held rather than as spendable.

Then the gates:

```bash
mvn verify
```

| | |
|---|---|
| 449 tests | all passing |
| JaCoCo | 86.4 percent of lines and 85.5 percent of instructions, against a 70 percent floor |
| Checkstyle | 0 against the team ruleset |
| PMD | 0 against the team ruleset |
| SpotBugs | 0 against the team filter |

If there is time, open `config/pmd-ruleset.xml` for ten seconds. Every rule switched off
carries the reason beside it. Say why that is there: it is easy to produce a clean
dashboard by switching rules off, and the reasons are what let somebody disagree with the
decision instead of guessing at it.

---

## Questions worth having an answer ready for

**Why is the payment gateway not real?** A merchant account needs a registered business. The
adapter is in place and tested against both gateways through the same interface, so the real
client drops in behind it. That is also non functional requirement 7.

**How do we know the design is actually layered, rather than just drawn that way?** Because
the web interface was added to a finished desktop application without changing it. Adding
the whole website touched no file in `entity`, `control`, `repository`, `pattern`, `util`,
`exception` or `boundary`. The only edit outside the new `web` package was two lines of
`pom.xml`, naming the new start class and leaving it out of the coverage figure. That is
the three way split between entity, control and boundary being paid back: no controller
imports anything from a front end, so a second front end costs nothing. `git log` shows
it, and so does the diff.

**Why `double` for money rather than `BigDecimal`?** The approved class diagram specifies
`double`, so the signatures match it. Every arithmetic result goes through `Money.round` to
the paisa, and comparisons go through `Money.equal` with a half paisa tolerance.
`MoneyTest` includes a test that adds a tenth of a rupee a thousand times and shows the
rounded total is exact while the unrounded one has drifted.

**How much is actually tested?** 449 tests, 86.4 percent of the lines of the core logic. The Swing
panels are excluded, which the assignment permits, and they are exercised by hand against
this script.

**Is anything not finished?** Three things, all in the changelog: the payment gateway is a
demonstration one, email confirmation is a button rather than a real link, and it is a
desktop application so two students cannot share one data folder at the same time.
