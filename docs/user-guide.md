# User guide

## Starting it

Double click `run.bat` on Windows, or run `./run.sh` on macOS and Linux. Either one
starts the website and prints the address:

```
http://localhost:8080
```

Open that in any browser. If you would rather use the desktop window, the same program
opens it:

```bash
java -jar target/swapience-1.0.0.jar --desktop
```

The two front ends are the same platform. A booking made in the browser is there in the
desktop window, because both of them call the same controllers over the same records.

On a first run the application finds no data folder, creates a small set of sample records
and writes them to `data/`. Every sample account uses the password **`swapience123`**,
which the log also tells you.

| Sample account | Who they are |
|---|---|
| `242101@students.au.edu.pk` | Ayesha Khan. An approved tutor teaching Figma, with PKR 1000 |
| `242102@students.au.edu.pk` | Bilal Ahmed. A learner with PKR 2000 and one booked session, whose own tutor profile is waiting for approval |
| `242103@students.au.edu.pk` | Hira Nadeem. An approved tutor teaching Calculus and Java, with PKR 1500 |
| `office@students.au.edu.pk` | The platform office, a senior administrator |

To start from nothing instead, delete the `data` folder before launching.

---

## Registering

**Register** on the sign in screen. Your name, your university address, a password, your
semester and your department.

The address has to end in `@students.au.edu.pk`. Anything else is refused, with the
address you typed shown back to you. This is the rule that keeps the platform to Air
University students, so that a learner who meets a tutor on campus can look them up.

A new account cannot sign in until the address is confirmed. In a deployed version that
would be a link in your inbox; here it is a **Confirm my email** button on the same
screen, because sending real mail needs a mail server the university would have to
provide.

---

## Finding a session

**Search** is the second tab. Type a skill or a few letters of one; it is not case
sensitive and matches part of a word, so `fig` finds "UI and UX with Figma". An empty
search lists everything available.

Then narrow it:

| Filter | What it does |
|---|---|
| Minimum rating | Hides tutors below that average. A tutor with no reviews yet shows at zero |
| Price range | Hides listings outside it |
| Department | Shows only tutors from that department |

Only listings from approved tutors appear. A tutor whose profile is still waiting is not
hidden from them, but their listings are not visible to anyone else.

---

## Booking a session

Pick a listing and choose a time. Two things happen at once:

1. **The price leaves your spendable balance.** It is not paid to the tutor; it is held.
   Your wallet shows both figures, and the held amount is still yours.
2. **The booking is confirmed** and gets a meeting code, a five digit number the two of
   you use to find each other.

If your wallet is short, nothing happens at all: no booking is created, so the tutor never
sees a booking you could not pay for. The message tells you what your wallet holds and
what is needed.

A slot that overlaps a session the tutor has already agreed to is refused. Slots that
touch are fine, so a tutor teaching at four can teach again at five.

### Swapping instead of paying

On a listing marked as accepting a swap, name the skill you will teach back instead of
paying. No money moves at all, in either direction. A listing that does not accept a swap
refuses the offer rather than silently charging you.

---

## After the session

The order matters, and it is the part worth reading.

1. **The tutor marks it delivered.** This does not pay them.
2. **You confirm it happened.** This pays them, less the platform's 15 percent.

If you do nothing, the session settles on its own **forty eight hours** after the tutor
marked it delivered. That is not a punishment for forgetting; it is what stops a tutor who
did the work from waiting forever.

If the session did not happen, or was not what was described, **raise a dispute instead of
confirming**. The money stays held, neither of you has it, and a senior administrator
decides. If they find for you, it comes back to your spendable balance in full. If they
find for the tutor, the tutor is paid as normal.

### Leaving a review

One review per completed session, one to five, with an optional comment. It feeds the
tutor's average, and the average is what decides the most they are allowed to charge, so
it is worth being accurate rather than kind.

---

## Cancelling

| When you cancel | What you get back |
|---|---|
| More than 24 hours before the session | Everything |
| Within 24 hours | Nothing |
| Any time, if the tutor cancels | Everything |

The twenty four hours is measured from the session's start time, and the message tells you
which rule applied.

---

## Teaching

**Become a tutor** on the profile tab. Add the skills you can teach and write a headline.
Your profile then waits for an administrator; nothing you publish is visible until it is
approved.

Once approved, publish a listing: a title, a description, how long a session runs, the
price, and whether you will accept a skill swap.

### What you can charge

Everyone starts at **PKR 300 an hour**. The ceiling rises with your record:

| Sessions completed | Average rating | Most you can charge |
|---|---|---|
| 0 | any | PKR 300 |
| 5 or more | 4.0 or more | PKR 500 |
| 20 or more | 4.5 or more | PKR 800 |

A rise above your ceiling is refused, and the message says what your ceiling currently is.
You can always lower your rate.

The floor is **PKR 100**: the platform's share of anything smaller would not be worth the
transaction.

### Getting paid

Your balance goes up when a learner confirms a session, or when the forty eight hours
pass. The platform keeps 15 percent, so a PKR 300 session pays you PKR 255.

---

## Administration

An administrator sees one extra tab.

| | |
|---|---|
| **Approval queue** | Tutor profiles waiting for a decision, with the skills each one claims. Approve or refuse; the tutor is told either way |
| **Disputes** | Open disputes, with the reason the learner gave. Decide who the held money goes to |

Only a **senior** administrator can settle a dispute or release held money, because both
move money held on behalf of two people. A moderator can clear the approval queue. The
screen says so rather than simply doing nothing when the button is pressed.

---

## Where your data lives

Everything is in `data/`, one comma separated file per kind of record, which you can open
in any spreadsheet. The application writes each file through a temporary name and then
moves it into place, so an interrupted save leaves either the old file or the new one and
never a half written one.

Passwords are not in there. What is stored is a salted hash, which the application can
check a password against but cannot turn back into one.

The log is `logs/swapience.log`.

---

## If something goes wrong

| What you see | What it means |
|---|---|
| "Use your @students.au.edu.pk email" | The address is outside the university domain |
| "That email and password do not match a verified account" | Either is wrong, or the address was never confirmed. The message is deliberately the same for all three, so the screen does not reveal which addresses have accounts |
| "Your wallet holds PKR x but PKR y is needed" | Top up the difference |
| "That time is taken" | The tutor has agreed to an overlapping session. Pick another slot |
| "Your tutor profile is waiting for approval" | An administrator has not looked at it yet |
| "Your rating allows up to PKR x an hour" | The rate is above your ceiling. The table above says how to raise it |
| "Live payments are not switched on yet" | The real gateway's merchant account has not been issued. The demonstration wallet is in use |
