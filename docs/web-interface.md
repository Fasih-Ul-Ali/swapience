# The web interface

Swapience runs as a website on `http://localhost:8080`, served by a Java backend. This
document is about how that backend is built and why it is built that way.

---

## What was added, and what was not

The web interface was added to a finished desktop application. Adding it changed no file
in `entity`, `control`, `repository`, `pattern`, `util`, `exception` or `boundary`. The
only edit outside the new code was two lines of `pom.xml`, naming the new start class and
leaving it out of the coverage figure.

That is worth stating plainly because it is the one claim about a layered design that can
actually be checked rather than asserted. The approved class diagram separates entity,
control and boundary. If that separation were only drawn and not real, a second front end
would have forced changes into the controllers. It did not, because no controller imports
anything from a front end, and every rule about money, slots, approval and state lives
behind `SwapienceFacade`.

| | Files | Lines |
|---|---|---|
| New backend code | 5 | 1,179 |
| New browser code | 3 | 608 |
| New tests | 3 | 717 |
| Existing code changed | 0 | 0 |

---

## The four classes

```
WebMain      starts the platform, then the server, and is what the jar runs
WebServer    the only class that knows HTTP: sockets, cookies, headers, static files
HttpApi      one method per endpoint, each of which calls a controller
Json         a JSON writer, because the project takes no third party dependency
ApiResult    a status and a body, so an endpoint can be tested without a socket
```

The split between `WebServer` and `HttpApi` is the one that earns its keep. `HttpApi`
takes a method, a path and two maps of fields, and returns an `ApiResult`. It never
touches `com.sun.net.httpserver`. That is why 51 of the 78 web tests can drive every
endpoint, including the money and the authorisation rules, without opening a port: the
tests call `api.handle(...)` directly and read the JSON back.

`WebServer` is left with the parts that genuinely need a socket, and they are tested
separately: form and query decoding has its own nine tests, because percent escapes and
the plus sign are easy to get wrong and silently corrupt a booking time.

---

## No third party dependency

The server is `com.sun.net.httpserver.HttpServer`, which has shipped inside the JDK since
Java 6. The JSON is written by `Json`, 164 lines, which escapes the six characters JSON
names plus every control character below space.

The alternative was Spring Boot. It was not taken for three reasons. The project would
have gone from zero dependencies to roughly fifty transitive ones, which on a university
lab machine means the demonstration depends on the network. The framework would have done
the routing, so the part of the work being marked would have been configuration rather
than construction. And a framework's own error handling tends to swallow the exceptions
that carry the platform's refusals, which are exactly what this platform is about.

The cost of that decision is real and should be said: no connection pooling, no content
negotiation, no HTTPS, and a hand written JSON writer that would have to grow if the API
did. For a platform that runs on one machine for a demonstration, that is the right trade.
For a deployed system it would not be.

---

## The endpoints

Every one of them calls a controller. None of them decides anything.

| Endpoint | Method | What it calls |
|---|---|---|
| `/api/register` | POST | `AuthController.register` |
| `/api/login` | POST | `AuthController.authenticate` |
| `/api/session` | GET | asks whether this browser is already signed in |
| `/api/me` | GET | the signed in student |
| `/api/listings` | GET | `SearchController.searchBySkill`, then its rating, price and department filters |
| `/api/bookings` | GET | `BookingController.bookingsOf`, as learner and as tutor |
| `/api/bookings` | POST | `BookingController.createBooking`, which holds the money |
| `/api/booking-action` | POST | `startSession`, `completeSession`, `confirmDelivery`, `cancelBooking` or `raiseDispute` |
| `/api/wallet` | GET | the balance, what is held, and the payments behind it |
| `/api/wallet/topup` | POST | `PaymentController.topUp` |
| `/api/teach` | GET | the signed in student's tutor profile and its listings |
| `/api/teach/become` | POST | `ProfileController.createTutorProfile` |
| `/api/teach/publish` | POST | `ProfileController.publishListing` |
| `/api/review` | POST | `ReviewController.postReview` |
| `/api/notifications` | GET | `NotificationController.inboxOf` and `unreadCount` |
| `/api/admin` | GET | `ProfileController.pendingProfiles` and `BookingController.disputes` |
| `/api/admin/profile` | POST | `ProfileController.decideOnProfile` |
| `/api/admin/dispute` | POST | `BookingController.resolveDispute` |

A refusal from the platform, a `SwapienceException`, becomes HTTP 400 carrying the
platform's own sentence. The browser shows that sentence unchanged. "Your wallet holds
PKR 200.00 but PKR 300.00 is needed" is written once, in the controller, and the desktop
window and the browser both print it.

---

## Sessions

Signing in issues a random 24 byte token from `SecureRandom`, sent as a cookie marked
`HttpOnly` and `SameSite=Strict`, and held in a `ConcurrentHashMap` from token to user id.
`HttpOnly` means a script on the page cannot read it, `SameSite=Strict` means another site
cannot make the browser send it, and holding the map in memory means signing out or
restarting the server ends every session.

The password itself is never held. It is hashed by the same `PasswordHasher` the desktop
application uses, and the comparison happens in `AuthController`.

Two things are deliberately missing, and the report says so rather than hiding them: there
is no HTTPS, because a certificate for `localhost` would have to be trusted by hand on
every machine, and there is no rate limit on sign in attempts. Both matter for a deployed
system and neither matters for a program bound to the loopback address.

---

## What the browser is not allowed to do

- The server binds `InetAddress.getLoopbackAddress()`, so it answers only this machine.
  Nothing on the campus network can reach it.
- Static files are read from inside the jar, never from disk, and `..` is stripped from
  the path. A crafted address cannot walk out of the program into the file system.
- `app.js`, 444 lines, holds no rules. It fetches, it renders, and it shows whatever
  sentence the server returns. Every check it appears to make is made again on the server,
  which is the only place it counts.
- An endpoint that needs a signed in student checks the session before anything else, and
  the administration endpoints check the administrator's level through `Admin`, exactly as
  the Swing screens do. A student calling `/api/admin` directly is refused.

---

## Tested

| Class | Tests | What they cover |
|---|---|---|
| `HttpApiTest` | 51 | every endpoint, the refusals, the money invariant, authorisation |
| `JsonTest` | 18 | escaping, ordering, nesting, numbers |
| `WebServerParseTest` | 9 | form and query decoding, percent escapes, the plus sign |

The money invariant is the test worth naming. It asserts that the sum of every wallet
balance and everything held is unchanged by booking, delivering, confirming and disputing
through the web endpoints: money moves between students and the platform fee, and none is
created or lost on the way.
