# Swapience 1.0.0

Released 11 December 2026. Tagged `v1.0.0`, cut from `release/1.0.0`.

A peer to peer skill exchange and tutoring platform for Air University students,
implementing the object oriented analysis approved in Assignment 2 as a Java Swing desktop
application.

## Getting it

The runnable jar is attached to this release.

```bash
java -jar swapience-1.0.0.jar
```

Java 17 or newer. No other dependency: everything the application needs is written against
the standard library.

On a first run it seeds a small set of sample records and tells you the password in the
log. `docs/user-guide.md` lists the sample accounts.

## What is in it

- Registration restricted to `@students.au.edu.pk`, with email confirmation and passwords
  stored as a salted hash
- Tutor profiles that wait for administrator approval before anything they publish becomes
  visible
- Search by skill, with filters on rating, price and department
- The eight state booking lifecycle from the approved state transition diagram
- Money held at booking time and released only on confirmation, with a 15 percent platform
  fee taken on completion
- Skill swaps, where no money moves in either direction
- Disputes, settled by a senior administrator
- Reviews, which feed the tutor's average and therefore the rate they may charge
- A background worker that settles sessions nobody answered after forty eight hours
- Comma separated persistence, written atomically

## Quality

| | |
|---|---|
| Tests | 371 JUnit, all passing |
| Coverage | 90.1 percent of the core logic, against a 70 percent floor |
| Checkstyle | 5 warnings, each recorded in the refactoring report |
| PMD | 0 against the team ruleset |
| PMD copy and paste | 0 duplicated blocks at 60 tokens |
| SpotBugs | 0 against the team filter |
| Design patterns | 7, documented with what each costs |

Four defects were found and fixed during construction, recorded in `docs/defects.md`.

## Known limitations

**Payments run through a demonstration gateway.** A live mobile wallet needs a registered
business for a merchant account, which a student team does not have. The adapter is in
place and tested against both gateways through one interface, so the real client drops in
behind it.

**Email confirmation is a button rather than a real link,** because sending mail needs a
server the university would have to provide. The confirmation step itself is real.

**It is a desktop application,** so two students cannot use the same data folder at the
same time. The three way split between entity, control and boundary is what would let a
server replace the panels later: no controller imports anything from `boundary`.

## Checksum

Run this against the downloaded jar to check it arrived intact:

```bash
sha256sum swapience-1.0.0.jar
```

The expected value is in `docs/release-checksum.txt`.
