# Specifications

Phase A step 7 asks for preconditions, postconditions and invariants on the important
methods. They are written in the Javadoc and, where they can be checked at run time, as
`assert` statements. Assertions are off by default in Java, which is what makes this
affordable: the test run switches them on with `-ea`, so a broken invariant fails a test,
and the shipped jar carries no cost.

This document collects them in one place and says, for each, what would go wrong if it
did not hold.

---

## The money invariant

Everything below rests on one sentence:

> At every moment, for every student, the money they put in equals their spendable
> balance, plus the amount held against their open bookings, plus what has been paid out
> of their wallet to tutors and to the platform.

A `Wallet` holds the first two figures. Money never leaves a wallet except through
`settleHold`, and never enters except through `credit`. A hold moves money between the two
figures inside one wallet and changes neither total, which is what makes a hold reversible
and a settlement not.

`PaymentControllerTest.releaseToTutor_keepsEveryRupeeAccountedFor` checks the whole sum
after a session settles: the learner's two figures, plus what reached the tutor, plus the
fee, come back to the two thousand rupees they started with.

---

## `PaymentController.holdPayment(Booking)`

**Preconditions.** The booking exists and carries no held payment yet. The learner has a
wallet. That wallet holds at least the price. A swap booking passes with a price of zero.

**Postconditions.** The learner's spendable balance is lower by exactly the price, the
same amount sits in the held part of the wallet, and the payment reads `HELD`. If the
wallet is short, nothing moves at all and the method throws.

**Invariant.** Across the call, balance plus held amount is unchanged.

```java
assert Money.equal(Money.round(wallet.getBalance() + wallet.getHeldAmount()), totalBefore)
        : "Holding a payment changed the money in the wallet.";
assert Payment.STATE_HELD.equals(payment.getState())
        : "A payment was taken but not marked held.";
```

**What would go wrong without it.** The all or nothing postcondition is the important
one. If the gateway were called and the wallet hold then failed, the learner would have
been charged for a booking that does not exist. The order in the method is therefore
check, capture, hold, and the balance is checked before the gateway is reached.
`holdPayment_whenRefused_leavesTheWalletExactlyAsItWas` and
`holdPayment_whenRefused_leavesNoBookingForTheTutorToAnswer` cover both halves.

---

## `PaymentController.releaseToTutor(Booking)`

**Preconditions.** The booking carries a payment in state `HELD`. Both students still
exist.

**Postconditions.** The held amount is gone from the learner's wallet. The tutor's
balance is higher by the price less the fee. The payment reads `RELEASED` and carries the
fee it took and the time it was paid.

**Invariants.**

```java
assert payment.getPlatformFee() <= amount + Money.TOLERANCE
        : "The platform fee came out larger than the payment.";
assert Money.equal(Money.round(tutorShare + payment.getPlatformFee()), amount)
        : "The tutor's share and the fee do not add up to the price.";
```

**What would go wrong without it.** The fee rounds down to the paisa and the tutor's
share is what is left. If the two did not add back up to the price, the platform would
either be paying out money it never took in, or quietly keeping money it never earned.
`PaymentTest.calculateFee_andTheTutorShare_addBackUpToThePrice` checks the sum across six
prices, including ones where fifteen percent is not a whole number of paisa.

---

## `PaymentController.processRefund(Booking)`

**Preconditions.** The booking carries a payment in state `HELD`.

**Postconditions.** The learner's spendable balance is back to what it was before the
hold. The held amount is zero. The payment reads `REFUNDED` and its fee is zero. The
tutor received nothing.

**What would go wrong without it.** A refund that took a fee would mean a learner losing
money on a session a tutor failed to deliver.

---

## `BookingController.createBooking(SessionListing, Student, LocalDateTime, String)`

**Preconditions.** The listing is active and priced at or above the platform floor. The
learner is verified and is not the tutor. The start time is in the future. The slot does
not overlap an open booking on the same listing. A swap offer is only present on a listing
that accepts one.

**Postcondition.**

```java
assert booking.getStatus() == BookingStatus.CONFIRMED
        : "A booking was stored without its payment being held.";
```

**What would go wrong without it.** The payment is taken before anything is stored, so a
wallet that is short leaves no booking behind. Without that order a tutor would see
bookings in their list that were never paid for and would have to work out which were
real.

---

## `AuthController.register(ProfileData)`

**Preconditions.** The address ends in `@students.au.edu.pk` and has something before the
at sign. No account already uses it, compared without regard to case. The password is not
empty.

**Postconditions.** One new unverified student exists, holding an empty wallet. The stored
password hash contains neither the password nor the same salt as any other account.

**What would go wrong without it.** The domain restriction is what makes the platform
accountable: a learner meeting a tutor on campus can look them up. The per account salt is
what stops two students who chose the same password being visible as such in the file.
`AuthControllerTest.twoAccountsWithTheSamePassword_getDifferentHashes` checks it.

---

## `Wallet.credit(double)` and `Wallet.debit(double)`

**Preconditions.** The amount is above zero. For a debit, the balance is at least the
amount, within half a paisa.

**Postconditions.** The balance moved by exactly the rounded amount, or the method
returned false and nothing moved.

**Invariant.**

```java
assert balance >= -Money.TOLERANCE : "A debit drove a wallet below zero.";
assert heldAmount >= -Money.TOLERANCE : "A settlement drove the held amount below zero.";
```

**What would go wrong without it.** A wallet below zero is a student owing the platform
money, which this platform has no way to collect and no business creating. The half paisa
tolerance is the reason the comparison is not a bare `<`: a balance of 299.999999 is three
hundred rupees, and refusing a three hundred rupee session over it would be a rounding
artefact rather than a real shortfall.

---

## `TutorProfile.raiseRate(double)`

**Preconditions.** The new rate is above zero and at or below the ceiling the tutor's
record allows: three hundred to start, five hundred after five sessions at an average of
four, eight hundred after twenty at four and a half.

**Postconditions.** Either the rate is the new one, or nothing changed and the method
returned false. The rate never ends up above the ceiling.

**What would go wrong without it.** The ceiling is what connects price to reputation. A
new tutor who could charge eight hundred rupees on their first day would be the quickest
way to lose the learners the platform needs.

---

## Where assertions are not used

Three kinds of check are not assertions, deliberately.

**Anything a student can cause** is an exception, not an assertion. A wallet that is short
is an ordinary Tuesday, not a broken program, so it throws
`InsufficientBalanceException`, which the panel turns into a sentence. Assertions are for
things that should be impossible, and they are off in the shipped jar, so a rule enforced
only by an assertion would not be enforced at all.

**Anything read from a file** is validated and reported, not asserted. A damaged row is
expected: the file is plain text a student can edit. `CsvRepository` logs the row it could
not read and carries on.

**The state machine** needs no assertions. A transition that should be impossible is
impossible by construction, because `BookingState` refuses every event a state does not
override.
