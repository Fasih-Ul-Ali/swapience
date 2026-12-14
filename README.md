# Swapience

A peer to peer skill exchange and tutoring platform for Air University students.
A student who is good at one thing teaches it; a student who needs that thing learns it,
and pays in rupees or in a skill of their own.

It runs as a website on your own machine, with a Java backend. The same platform is also
reachable through a desktop window, because both front ends sit on one set of controllers.

Built for SE 321, Software Construction and Development, as the implementation of the
object oriented analysis approved in Assignment 2.

![build](https://github.com/Fasih-Ul-Ali/swapience/actions/workflows/build.yml/badge.svg)

---

## What it does

| | |
|---|---|
| **Who can join** | Only an `@students.au.edu.pk` address, so a learner can look a tutor up on campus |
| **Becoming a tutor** | A profile waits for an administrator before any of its listings become visible |
| **Finding a session** | Search by skill, then filter by rating, price or department |
| **Paying** | The price is held when the booking is made, not paid. The tutor is paid only once the learner confirms the session happened, or forty eight hours pass |
| **Swapping instead** | A learner can offer a skill in place of money, and no money moves at all |
| **If it goes wrong** | The learner raises a dispute instead of confirming, and a senior administrator decides who the held money goes to |
| **What the platform keeps** | 15 percent of each paid session |

## Running it

Java 17 or newer is the only requirement. The application has no third party dependency:
everything it needs, the web server and the comma separated file handling included, is
written against the standard library. That means it will start on a lab machine with no
internet connection and nothing installed but a JDK.

**The quickest way.** Double click `run.bat` on Windows, or run `./run.sh` on macOS and
Linux. It builds the program if it has not been built yet, starts the website and tells
you the address. Then open:

```
http://localhost:8080
```

**From an IDE.** Open the project folder in IntelliJ IDEA Community Edition. It reads the
Maven setup by itself; no build path configuration is needed. Run `WebMain` for the
website, or `Main` for the desktop window.

**From the command line.**

```bash
mvn package                            # compiles, runs the 449 tests, builds the jar
java -jar target/swapience-1.0.0.jar   # the website, on http://localhost:8080
java -jar target/swapience-1.0.0.jar 9000       # a different port
java -jar target/swapience-1.0.0.jar --desktop  # the Swing window instead
```

Without Maven:

```bash
javac -d out $(find src/main/java -name '*.java')
cp -r src/main/resources/* out/
java -cp out com.swapience.WebMain     # the website
java -cp out com.swapience.Main        # the desktop window
```

On a first run the application finds no data folder, seeds a small set of sample records
and tells you the password in the log. Everything after that is kept in `data/` as comma
separated files you can open in any spreadsheet, and the log is written to
`logs/swapience.log`.

Sign in with any of the seeded accounts. They are student numbers at the university
domain, `242101@students.au.edu.pk` through `242103@students.au.edu.pk` for students and
`office@students.au.edu.pk` for the administrator, and the log prints the shared password.

## Layout

```
src/main/java/com/swapience/
  WebMain.java         starts the website, and is what the jar runs
  Main.java            starts the desktop window
  entity/              the twelve classes the approved class diagram draws
  control/             the seven controllers, plus the background worker
  boundary/            the eight Swing panels and the main window
  web/                 the HTTP server, the endpoint router and the JSON writer
  repository/          one comma separated file per kind of record
  pattern/             singleton, factory, adapter, facade, observer, strategy, state
  exception/           the platform's own exceptions
  util/                money rounding, validation, file handling, password hashing
src/main/resources/web/  the single page the browser loads, its stylesheet and its script
src/test/java/         449 JUnit tests, mirroring the packages above
config/                checkstyle, PMD and SpotBugs configuration
docs/                  the documents listed below
scripts/               quality.sh and metrics.py
```

## Documents

| Document | What it covers |
|---|---|
| [docs/patterns.md](docs/patterns.md) | The seven design patterns, what each one buys and what it costs |
| [docs/specifications.md](docs/specifications.md) | The preconditions, postconditions and invariants written on the methods that move money |
| [docs/error-handling.md](docs/error-handling.md) | The exception hierarchy and where each one is caught |
| [docs/concurrency.md](docs/concurrency.md) | The background worker, the lock on the wallet, and what is shared with the interface thread |
| [docs/test-plan.md](docs/test-plan.md) | What is tested, how the cases were chosen, and the coverage figures |
| [docs/defects.md](docs/defects.md) | Every defect found during construction and what was done about it |
| [docs/refactoring-report.md](docs/refactoring-report.md) | The static analysis numbers before and after, and what each change was for |
| [docs/web-interface.md](docs/web-interface.md) | The website: its four classes, its eighteen endpoints, and what was not changed to add it |
| [docs/user-guide.md](docs/user-guide.md) | How to use the application, screen by screen |
| [docs/demo-script.md](docs/demo-script.md) | A ten minute walkthrough for the demonstration |
| [docs/repo-setup.md](docs/repo-setup.md) | How the three of us set the repository up |
| [docs/commit-plan.md](docs/commit-plan.md) | How the work is divided and how we commit |
| [docs/release-notes-1.0.0.md](docs/release-notes-1.0.0.md) | What is in this release |
| [docs/coverage/](docs/coverage/) | The JaCoCo report, opened from `index.html` |
| [docs/quality/](docs/quality/) | The static analysis reports, before and after |

## Quality gates

`mvn verify` runs all of these. The figures below are from the current `main`.

| Gate | Result |
|---|---|
| JUnit | 449 tests, all passing |
| JaCoCo line coverage of the core logic | 86.4 percent of lines and 85.5 percent of instructions, against a 70 percent floor |
| Checkstyle | 0 against the team ruleset in `config/checkstyle.xml` |
| PMD | 0 against the team ruleset in `config/pmd-ruleset.xml` |
| PMD copy and paste detector | 0 duplicated blocks at 60 tokens |
| SpotBugs | 0 against the team filter in `config/spotbugs-exclude.xml` |

The rules each of those configuration files switches off carry the reason in a comment
beside them, so a reader can disagree with the decision rather than guess at it.

## The team

| | |
|---|---|
| Syed Fasih Ul Ali | 242189 |
| Ahad Urfan | 242271 |
| Abdullah bin Ahmed | 242255 |

BSSE 5 A, Air University Islamabad.
