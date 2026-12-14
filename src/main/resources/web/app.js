"use strict";

// The browser side of Swapience. It holds no rules: every decision about money, slots,
// approval and state is made by the Java controllers behind /api, which are the same
// objects the Swing screens call. This file only sends requests and draws answers.

var me = null;

function post(path, fields) {
  var body = Object.keys(fields || {}).map(function (k) {
    return encodeURIComponent(k) + "=" + encodeURIComponent(fields[k]);
  }).join("&");
  return fetch(path, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: body
  }).then(read);
}

function get(path) { return fetch(path).then(read); }

function read(res) {
  return res.json().then(function (data) {
    if (!res.ok) { throw new Error(data.error || "That did not work."); }
    return data;
  });
}

function flash(message, kind) {
  var box = document.getElementById("flash");
  box.textContent = message;
  box.className = "flash " + (kind || "ok");
  box.classList.remove("hidden");
  if (kind !== "err") { setTimeout(function () { box.classList.add("hidden"); }, 4000); }
}

function fail(e) { flash(e.message, "err"); }

function money(n) {
  return "PKR " + Number(n).toLocaleString("en-PK", { minimumFractionDigits: 2,
    maximumFractionDigits: 2 });
}

function el(tag, cls, text) {
  var n = document.createElement(tag);
  if (cls) { n.className = cls; }
  if (text !== undefined) { n.textContent = text; }
  return n;
}

// ------------------------------------------------------------------ navigation

function show(tab) {
  ["auth", "find", "sessions", "wallet", "teach", "admin"].forEach(function (name) {
    document.getElementById(name).classList.toggle("hidden", name !== tab);
  });
  Array.prototype.forEach.call(document.querySelectorAll("nav button"), function (b) {
    b.classList.toggle("on", b.dataset.tab === tab);
  });
  if (tab === "find") { search(); }
  if (tab === "sessions") { loadBookings(); }
  if (tab === "wallet") { loadWallet(); }
  if (tab === "teach") { loadTeach(); }
  if (tab === "admin") { loadAdmin(); }
}

Array.prototype.forEach.call(document.querySelectorAll("nav button"), function (b) {
  b.onclick = function () { show(b.dataset.tab); };
});

function signedIn(user) {
  me = user;
  document.getElementById("nav").classList.remove("hidden");
  document.getElementById("adminTab").classList.toggle("hidden", user.role !== "ADMIN");
  var who = document.getElementById("who");
  who.innerHTML = "";
  who.appendChild(el("span", null, user.name + " (" + user.role.toLowerCase() + ")"));
  var out = el("button", null, "Sign out");
  out.onclick = function () {
    post("/api/logout", {}).then(function () { location.reload(); });
  };
  who.appendChild(out);
  show(user.role === "ADMIN" ? "admin" : "find");
}

// ------------------------------------------------------------------ accounts

document.getElementById("btn-login").onclick = function () {
  post("/api/login", {
    email: document.getElementById("li-email").value,
    password: document.getElementById("li-pass").value
  }).then(signedIn).catch(fail);
};

document.getElementById("btn-register").onclick = function () {
  post("/api/register", {
    name: document.getElementById("rg-name").value,
    email: document.getElementById("rg-email").value,
    password: document.getElementById("rg-pass").value,
    semester: document.getElementById("rg-sem").value,
    department: document.getElementById("rg-dept").value
  }).then(function (r) {
    flash("Account created for " + r.email + ". You can sign in now.");
    document.getElementById("li-email").value = r.email;
  }).catch(fail);
};

// ------------------------------------------------------------------ find

document.getElementById("btn-search").onclick = search;

function search() {
  var q = encodeURIComponent(document.getElementById("q").value);
  var r = document.getElementById("f-rating").value;
  var p = document.getElementById("f-price").value;
  get("/api/listings?q=" + q + "&minRating=" + r + "&maxPrice=" + p)
    .then(function (data) {
      var box = document.getElementById("listings");
      box.innerHTML = "";
      if (!data.listings.length) {
        box.appendChild(el("div", "empty", "Nothing matches that yet."));
        return;
      }
      data.listings.forEach(function (l) { box.appendChild(listingCard(l)); });
    }).catch(fail);
}

function listingCard(l) {
  var card = el("div", "item");
  var main = el("div", "main");
  main.appendChild(el("div", "title", l.title));
  main.appendChild(el("div", "meta", l.tutor + " · " + l.skill + " · "
    + l.minutes + " min · " + (l.rated ? l.rating.toFixed(1) + " ★" : "no reviews yet")));
  if (l.description) { main.appendChild(el("div", "desc", l.description)); }
  if (l.acceptsSwap) { main.appendChild(el("span", "tag", "Skill swap accepted")); }

  var acts = el("div", "acts");
  var when = el("input");
  when.type = "datetime-local";
  when.style.maxWidth = "220px";
  acts.appendChild(when);

  var swap = el("input");
  swap.placeholder = l.acceptsSwap ? "Skill to teach back (optional)" : "This tutor wants payment";
  swap.disabled = !l.acceptsSwap;
  swap.style.maxWidth = "230px";
  acts.appendChild(swap);

  var go = el("button", "primary small", "Book this session");
  go.onclick = function () {
    go.disabled = true;
    post("/api/bookings", { listingId: l.listingId, scheduledAt: when.value,
      swapSkill: swap.value })
      .then(function (b) {
        flash("Booked. " + (b.method === "SWAP"
          ? "No money moved, you are teaching " + b.swap + " back."
          : money(b.amount) + " is held until you confirm the session happened."));
        show("sessions");
      }).catch(fail).then(function () { go.disabled = false; });
  };
  acts.appendChild(go);
  main.appendChild(acts);

  card.appendChild(main);
  var price = el("div", "price", l.acceptsSwap && l.price === 0 ? "Swap" : money(l.price));
  price.appendChild(el("small", null, l.acceptsSwap ? "or swap a skill" : "per session"));
  card.appendChild(price);
  return card;
}

// ------------------------------------------------------------------ sessions

function loadBookings() {
  get("/api/bookings").then(function (data) {
    var box = document.getElementById("bookings");
    box.innerHTML = "";
    if (!data.bookings.length) {
      box.appendChild(el("div", "empty", "No sessions yet. Find a tutor to book one."));
      return;
    }
    data.bookings.forEach(function (b) { box.appendChild(bookingCard(b)); });
  }).catch(fail);
}

var TAGS = {
  PENDING: "warn", CONFIRMED: "", IN_PROGRESS: "", AWAITING_CONFIRMATION: "warn",
  COMPLETED: "good", CANCELLED: "flat", DISPUTED: "warn", REFUNDED: "flat"
};

function bookingCard(b) {
  var card = el("div", "item");
  var main = el("div", "main");
  main.appendChild(el("div", "title", b.title));
  main.appendChild(el("div", "meta", new Date(b.scheduledAt).toLocaleString()
    + " · " + (b.role === "learner" ? "with " : "teaching ") + b.otherParty));
  main.appendChild(el("span", "tag " + (TAGS[b.status] || ""), b.status.replace(/_/g, " ").toLowerCase()));
  if (b.meetingLink) { main.appendChild(el("span", "tag flat", b.meetingLink)); }
  if (b.swap) { main.appendChild(el("span", "tag", "swap: " + b.swap)); }

  var acts = el("div", "acts");
  function act(label, action, cls, ask) {
    var btn = el("button", (cls || "") + " small", label);
    btn.onclick = function () {
      var reason = "";
      if (ask) {
        reason = window.prompt(ask) || "";
        if (!reason.trim()) { return; }
      }
      btn.disabled = true;
      post("/api/booking-action", { bookingId: b.bookingId, action: action, reason: reason })
        .then(function () { flash("Done."); loadBookings(); })
        .catch(fail).then(function () { btn.disabled = false; });
    };
    acts.appendChild(btn);
  }

  if (b.role === "tutor" && b.status === "CONFIRMED") { act("Start session", "start"); }
  if (b.role === "tutor" && (b.status === "CONFIRMED" || b.status === "IN_PROGRESS")) {
    act("Mark delivered", "deliver", "primary");
  }
  if (b.role === "learner" && b.status === "AWAITING_CONFIRMATION") {
    act("Confirm it happened", "confirm", "primary");
    act("Dispute", "dispute", "danger", "What went wrong? An administrator will read this.");
  }
  if (b.role === "learner" && (b.status === "CONFIRMED" || b.status === "PENDING")) {
    act("Cancel", "cancel", "danger", "Why are you cancelling?");
  }
  if (b.role === "learner" && b.status === "COMPLETED" && !b.reviewed) {
    var stars = el("select");
    [5, 4, 3, 2, 1].forEach(function (n) {
      var o = el("option", null, n + " ★"); o.value = n; stars.appendChild(o);
    });
    stars.style.maxWidth = "90px";
    acts.appendChild(stars);
    var send = el("button", "small", "Leave review");
    send.onclick = function () {
      post("/api/review", { bookingId: b.bookingId, rating: stars.value, comment: "" })
        .then(function () { flash("Thanks, that feeds the tutor's rate ceiling."); loadBookings(); })
        .catch(fail);
    };
    acts.appendChild(send);
  }
  main.appendChild(acts);
  card.appendChild(main);

  var price = el("div", "price", b.method === "SWAP" ? "Swap" : money(b.amount));
  price.appendChild(el("small", null, b.role === "learner" ? "you pay" : "you earn"));
  card.appendChild(price);
  return card;
}

// ------------------------------------------------------------------ wallet

function loadWallet() {
  get("/api/wallet").then(function (w) {
    document.getElementById("w-balance").textContent = Number(w.balance).toLocaleString();
    document.getElementById("w-held").textContent = Number(w.held).toLocaleString();
    document.getElementById("w-total").textContent = Number(w.total).toLocaleString();
    var box = document.getElementById("payments");
    box.innerHTML = "";
    if (!w.payments.length) {
      box.appendChild(el("div", "empty", "No payments yet."));
      return;
    }
    w.payments.forEach(function (p) {
      var card = el("div", "item");
      var main = el("div", "main");
      main.appendChild(el("div", "title", "Booking " + p.bookingId));
      main.appendChild(el("div", "meta", p.method === "SWAP" ? "Skill swap, no money"
        : "Platform fee " + money(p.fee)));
      main.appendChild(el("span", "tag " + (p.state === "RELEASED" ? "good" : "warn"),
        p.state.toLowerCase()));
      card.appendChild(main);
      card.appendChild(el("div", "price", p.method === "SWAP" ? "Swap" : money(p.amount)));
      box.appendChild(card);
    });
  }).catch(fail);
}

document.getElementById("btn-topup").onclick = function () {
  post("/api/wallet/topup", { amount: document.getElementById("w-amount").value })
    .then(function () { flash("Topped up."); loadWallet(); }).catch(fail);
};

// ------------------------------------------------------------------ teach

function loadTeach() {
  get("/api/teach").then(function (t) {
    var box = document.getElementById("teachBody");
    box.innerHTML = "";
    if (!t.hasProfile) {
      var card = el("div", "card");
      card.appendChild(el("h2", null, "Teach what you know"));
      card.appendChild(el("p", "note", "Everyone starts at PKR 300 an hour. The ceiling "
        + "rises to 500 after five sessions at a 4.0 average, and to 800 after twenty at "
        + "4.5. Your profile waits for an administrator before anything you publish "
        + "becomes visible."));
      var go = el("button", "primary", "Become a tutor");
      go.onclick = function () {
        post("/api/teach/become", {}).then(function () { loadTeach(); }).catch(fail);
      };
      card.appendChild(go);
      box.appendChild(card);
      return;
    }

    var head = el("div", "card");
    var figs = el("div", "figures");
    [["Rating", t.sessions ? t.rating.toFixed(1) : "new", t.sessions + " sessions"],
     ["Your rate", Number(t.rate).toLocaleString(), "PKR an hour"],
     ["Ceiling", Number(t.ceiling).toLocaleString(), "most you may charge"]]
      .forEach(function (f) {
        var d = el("div");
        d.appendChild(el("span", null, f[0]));
        d.appendChild(el("b", null, f[1]));
        d.appendChild(el("small", null, f[2]));
        figs.appendChild(d);
      });
    head.appendChild(figs);
    head.appendChild(el("span", "tag " + (t.status === "APPROVED" ? "good" : "warn"),
      t.status === "APPROVED" ? "Approved" : "Waiting for approval"));
    if (t.status !== "APPROVED") {
      head.appendChild(el("p", "note", "Nothing you publish is visible to other students "
        + "until an administrator approves this profile."));
    }
    box.appendChild(head);

    var form = el("div", "card");
    form.appendChild(el("h3", null, "Publish a listing"));
    var r1 = el("div", "row");
    r1.innerHTML = '<label class="grow">Title<input id="pl-title" placeholder="UI and UX with Figma"></label>'
      + '<label>Skill<input id="pl-skill" placeholder="Figma basics"></label>';
    var r2 = el("div", "row");
    r2.innerHTML = '<label>Minutes<input id="pl-min" type="number" value="60"></label>'
      + '<label>Price (PKR)<input id="pl-price" type="number" value="300"></label>'
      + '<label>Accept a skill swap<select id="pl-swap"><option value="true">Yes</option>'
      + '<option value="false">No</option></select></label>';
    var r3 = el("div", "row");
    r3.innerHTML = '<label class="grow">Description<input id="pl-desc" placeholder="What a learner gets out of the session"></label>';
    form.appendChild(r1); form.appendChild(r3); form.appendChild(r2);
    var pub = el("button", "primary", "Publish");
    pub.onclick = function () {
      post("/api/teach/publish", {
        title: document.getElementById("pl-title").value,
        skill: document.getElementById("pl-skill").value,
        description: document.getElementById("pl-desc").value,
        minutes: document.getElementById("pl-min").value,
        price: document.getElementById("pl-price").value,
        acceptsSwap: document.getElementById("pl-swap").value
      }).then(function () { flash("Listing published."); loadTeach(); }).catch(fail);
    };
    form.appendChild(pub);
    form.appendChild(el("p", "note", "A price above your ceiling, or below the PKR 100 "
      + "floor, is refused with the reason."));
    box.appendChild(form);

    t.listings.forEach(function (l) {
      var card = el("div", "item");
      var main = el("div", "main");
      main.appendChild(el("div", "title", l.title));
      main.appendChild(el("div", "meta", l.skill + " · " + l.minutes + " min"));
      main.appendChild(el("span", "tag " + (l.active ? "good" : "flat"),
        l.active ? "live" : "not shown"));
      if (l.acceptsSwap) { main.appendChild(el("span", "tag", "swap accepted")); }
      card.appendChild(main);
      card.appendChild(el("div", "price", money(l.price)));
      box.appendChild(card);
    });
  }).catch(fail);
}

// ------------------------------------------------------------------ admin

function loadAdmin() {
  get("/api/admin").then(function (a) {
    var box = document.getElementById("adminBody");
    box.innerHTML = "";

    var head = el("div", "card");
    head.appendChild(el("h2", null, "Administration"));
    head.appendChild(el("p", "note", "Signed in as a " + a.level.toLowerCase()
      + " administrator. Only a senior administrator can settle a dispute, because "
      + "settling one moves money held on behalf of two people."));
    box.appendChild(head);

    box.appendChild(el("h3", null, "Tutor profiles waiting for a decision"));
    if (!a.profiles.length) {
      box.appendChild(el("div", "empty", "The queue is empty."));
    }
    a.profiles.forEach(function (p) {
      var card = el("div", "item");
      var main = el("div", "main");
      main.appendChild(el("div", "title", p.headline));
      main.appendChild(el("div", "meta", "Profile " + p.profileId + " · " + money(p.rate)));
      var acts = el("div", "acts");
      [["Approve", "true", "primary"], ["Reject", "false", "danger"]].forEach(function (o) {
        var b = el("button", o[2] + " small", o[0]);
        b.onclick = function () {
          post("/api/admin/profile", { profileId: p.profileId, approve: o[1] })
            .then(function () { flash(o[0] + "d."); loadAdmin(); }).catch(fail);
        };
        acts.appendChild(b);
      });
      main.appendChild(acts);
      card.appendChild(main);
      box.appendChild(card);
    });

    box.appendChild(el("h3", null, "Open disputes, with the money still held"));
    if (!a.disputes.length) {
      box.appendChild(el("div", "empty", "No open disputes."));
    }
    a.disputes.forEach(function (d) {
      var card = el("div", "item");
      var main = el("div", "main");
      main.appendChild(el("div", "title", "Booking " + d.bookingId));
      main.appendChild(el("div", "meta", d.learner + " against " + d.tutor));
      if (d.reason) { main.appendChild(el("div", "desc", "“" + d.reason + "”")); }
      var acts = el("div", "acts");
      [["Settle for the learner", "true"], ["Settle for the tutor", "false"]].forEach(function (o) {
        var b = el("button", "small", o[0]);
        b.onclick = function () {
          post("/api/admin/dispute", { bookingId: d.bookingId, tutorAtFault: o[1] })
            .then(function () { flash("Settled."); loadAdmin(); }).catch(fail);
        };
        acts.appendChild(b);
      });
      main.appendChild(acts);
      card.appendChild(main);
      card.appendChild(el("div", "price", money(d.amount)));
      box.appendChild(card);
    });
  }).catch(fail);
}

// ------------------------------------------------------------------ start

get("/api/session").then(function (data) {
  if (data.signedIn) {
    signedIn(data);
  } else {
    show("auth");
  }
}).catch(function () { show("auth"); });
