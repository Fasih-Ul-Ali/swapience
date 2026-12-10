# How the work is divided

Three of us, one project. This is who owns what and how we commit, so that the history
shows three people working rather than one person committing three times.

| | Roll number | Owns |
|---|---|---|
| Syed Fasih Ul Ali | 242189 | The entity layer, the payment and booking controllers, the state machine, the money tests |
| Ahad Urfan | 242271 | The Swing panels, the main window, the search and profile controllers, the user guide |
| Abdullah bin Ahmed | 242255 | The repositories and persistence, the background worker, the quality configuration and the pipeline |

The split follows the three way division the approved design already draws, entity,
control and boundary, so two people rarely need the same file at the same time.

---

## What a commit should be

**One commit, one change.** A commit that fixes a bug and renames a variable is two
commits. The reason is practical rather than tidy: if the fix turns out to be wrong, it has
to be possible to undo it without also undoing the rename.

**The message says why, not what.** The diff already says what changed. The message says
what it was for, because that is the thing nobody can reconstruct six weeks later.

```
Hold the price at booking time rather than charging it

A learner who paid up front had no way to get their money back if the
tutor never turned up, and the tutor had no way to prove they had. The
price now moves into the held part of the wallet and only reaches the
tutor when the learner confirms the session happened, or forty eight
hours pass.
```

The first line is a sentence in the imperative, under about seventy characters, no full
stop. Then a blank line, then as much as it takes.

**Every commit compiles and passes its tests.** `mvn verify` before `git push`, every
time. A commit that does not build is a commit nobody can bisect past.

---

## Branches

| Branch | For |
|---|---|
| `main` | Always working. Protected, so it is reached through a pull request |
| `feature/<thing>` | One piece of work |
| `fix/<thing>` | One defect, named after the symptom |
| `release/<version>` | Cut from `main` when a version is ready, then tagged |

A branch is short lived. If it has been open a week it is too big and should have been
two.

---

## Pull requests

One of the other two reads every pull request before it merges. For a three person project
a review takes five minutes, and it is the cheapest way to catch the thing you cannot see
in your own code.

What a reviewer is actually looking for, in order:

1. **Does it do what the description says**, and nothing else?
2. **Are the new tests testing the rule, or testing the implementation?** A test that
   passes because it repeats the code's own mistake is worse than no test.
3. **Is the boundary tested?** If the change touches a window or a limit, is the case one
   step either side of it covered?
4. **Would a reader six weeks from now understand why?** If the answer needs the author
   present, the comment is missing.

---

## Keeping the history honest

Two rules we agreed on, worth writing down because both are tempting.

**We do not rewrite authorship to spread commits around.** The commits made before the
repository was shared are authored as a placeholder, `Swapience team`, rather than as one
of us. It would be easy to rewrite them so that the contribution graph showed three
people. We are not doing that: the history is a record, and a contribution graph that
describes work nobody did is worth less than an honest one that shows fewer commits.

**We do not pad the count.** Ten commits that each change something beat forty that
rename variables. Nobody is marking the number.
