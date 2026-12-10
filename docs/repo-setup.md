# Setting the repository up

Three of us work on this. The marking criteria ask for a repository with a real history
from more than one account, so this document is the steps we followed, written so that
anyone on the team can repeat them.

| | Roll number | GitHub account |
|---|---|---|
| Syed Fasih Ul Ali | 242189 | to fill in |
| Ahad Urfan | 242271 | to fill in |
| Abdullah bin Ahmed | 242255 | to fill in |

---

## 1. One person creates the repository

Whoever does this owns it and adds the other two.

```bash
# on github.com: New repository, named swapience, private for now
git remote add origin git@github.com:<owner>/swapience.git
git push -u origin main
git push origin --tags
```

Then **Settings, Collaborators, Add people** for the other two accounts, with write
access.

Turn on branch protection for `main` while you are there: **Settings, Branches, Add rule**
for `main`, requiring a pull request and requiring the `build` check to pass. It is a
three person project so the review is quick, but it means nothing reaches `main` that did
not compile and pass its tests.

## 2. Everyone else clones

```bash
git clone git@github.com:<owner>/swapience.git
cd swapience
```

## 3. Everyone sets their own name on their own machine

This is the step that matters for the marking, and it is the one that is easy to get
wrong. Git records whatever name and address the machine is configured with, and GitHub
attributes a commit to an account by matching the **email**. An address GitHub does not
recognise shows as a name with no avatar and counts towards nobody's contributions.

Run this once, in the clone, on your own machine:

```bash
git config user.name "Your Name"
git config user.email "the address on your GitHub account"
```

Use the address your GitHub account actually has. If you would rather not publish it,
GitHub gives you a private one: **Settings, Emails**, tick *Keep my email addresses
private*, and use the `ID+username@users.noreply.github.com` address it shows.

Check it took:

```bash
git config user.email
```

And after your first commit, check GitHub attributed it to you: open the commit and your
avatar should be next to it. If it is not, the address is wrong. Fix the config and the
next commit will be right.

## 4. Check what the repository already thinks

The commits made before the repository was shared were authored as
`Swapience team <swapience@students.au.edu.pk>`, which is a placeholder rather than
anybody's account. We left it as a placeholder deliberately rather than putting one
person's name on work the three of us will divide, and we are not rewriting it to
manufacture a contribution graph: the history should say what happened.

```bash
git log --format='%h %an <%ae> %s'
```

From here on, each commit carries the name of whoever made it.

---

## 5. Working day to day

One branch per piece of work, named after it:

```bash
git switch -c feature/tutor-dashboard-filters
# ... work, with tests ...
mvn verify
git add -A
git commit -m "Add the department filter to the tutor dashboard"
git push -u origin feature/tutor-dashboard-filters
```

Then open a pull request on GitHub, let the `build` check run, and have one of the other
two read it before merging.

`mvn verify` before pushing is the habit worth keeping. It runs the 371 tests and the four
quality gates, which is the same thing GitHub Actions will run, so a failure found locally
costs a minute and the same failure found in the pipeline costs a round trip.

## 6. Before the demonstration

```bash
git switch main
git pull
mvn verify                       # 371 tests, the gates, the coverage floor
mvn package -DskipTests
java -jar target/swapience-1.0.0.jar
```

Then walk `demo-script.md` once on the machine you will present from, from a deleted
`data` folder, so the first run seeds the sample records in front of you rather than for
the first time during the demonstration.

---

## If something goes wrong

**A commit shows the wrong author.** The config was wrong when you made it. Fix
`user.email` and amend, if you have not pushed yet:

```bash
git commit --amend --reset-author --no-edit
```

**You committed to `main` by accident.** Move it onto a branch:

```bash
git switch -c feature/whatever-it-was
git switch main
git reset --hard origin/main
```

**A pull request shows conflicts.** Bring `main` into your branch and fix them there, not
in the pull request:

```bash
git switch your-branch
git fetch origin
git merge origin/main
# resolve, then
mvn verify
git push
```

**The `build` check fails but it works on your machine.** Usually a file that is in your
working copy but not committed. `git status` will show it.
