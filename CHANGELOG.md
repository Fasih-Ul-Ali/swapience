# Changelog

All notable changes to Swapience. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the version numbers follow
[semantic versioning](https://semver.org/spec/v2.0.0.html).

## 1.1.0

### Added

- A web interface. The platform now runs as a website on `http://localhost:8080`, served
  by a Java backend built on the HTTP server in the standard library, so the project still
  has no third party dependency.
- `run.bat` and `run.sh`, which build the program if it has not been built and start the
  website, for a machine with no IDE and no Maven.
- Eighteen endpoints under `/api`, answered by `web/HttpApi`, which holds no rules of its
  own and calls the same controllers the Swing screens call.
- Seventy eight tests for the web layer, bringing the suite to 449.

### Changed

- `java -jar swapience-1.0.0.jar` now starts the website. The desktop window is still
  there, started with the `--desktop` argument or by running `Main`.


## [1.0.0] - 2026-12-11

The first release. Implements the object oriented analysis approved in Assignment 2 as a
Java Swing desktop application.

### Added

- **Accounts.** Registration restricted to `@students.au.edu.pk`, email confirmation
  before a first sign in, and passwords stored as a salted hash rather than as text.
- **Tutor profiles.** A student can offer to teach. The profile waits for an
  administrator before any of its listings appear in search.
- **Listings and search.** Search by skill name or listing title, then filter by rating,
  price range or department.
- **Bookings.** The eight state lifecycle the approved state transition diagram draws,
  with the price held at booking time and released only on confirmation.
- **Skill swaps.** A learner may offer a skill in place of money on a listing that
  accepts one.
- **Payments.** A wallet holding a spendable balance and a held amount, a 15 percent
  platform fee taken only on a session that completed, and refunds under a cancellation
  policy that depends on how close to the session it is.
- **Disputes.** A learner may dispute instead of confirming. Only a senior administrator
  can settle one, because settling it moves money held on behalf of two people.
- **Reviews.** One review per completed session, one to five, which feeds the tutor's
  average and therefore the rate they are allowed to charge.
- **Notifications.** Every state change that affects a student reaches their inbox.
- **Background worker.** Settles a session the learner never answered after forty eight
  hours, cancels a booking left unpaid after fifteen minutes, and saves the files
  periodically.
- **Persistence.** One comma separated file per kind of record, written through a
  temporary file and a move so that an interrupted save cannot leave a half written file.
- **Seven design patterns.** Singleton, factory, adapter, facade, observer, strategy and
  state, each documented in `docs/patterns.md` with what it buys and what it costs.
- **371 JUnit tests** covering the full transition table, the money invariant, the
  boundary of every window the rules name, persistence across a restart, and twenty
  threads paying from one wallet at once.
- **Quality gates** wired into `mvn verify` and into GitHub Actions: JaCoCo, Checkstyle,
  PMD, the copy and paste detector, and SpotBugs.

### Fixed during construction

Four defects, each recorded with how it was found in `docs/defects.md`.

### Known limitations

- Payments run through a demonstration gateway. A live mobile wallet needs a registered
  business for a merchant account, which a student team does not have. The adapter is in
  place and tested, so the real client drops in behind the same interface.
- Email confirmation is a button rather than a real emailed link, which needs a mail
  server the university would have to provide.
- The application is a desktop one, so two students cannot use the same data at the same
  time. The three way split between entity, control and boundary is what would let a
  server replace the panels later.
