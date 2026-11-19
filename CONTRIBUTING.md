# Contributing

## Branching convention

- `main` is always buildable (`mvn test` passes).
- Create one short-lived branch per task, prefixed by what kind of change
  it is, always the full word, never abbreviated (`feat/` is wrong):
  `feature/<short-description>` for new functionality (e.g.
  `feature/arena-station`), `fix/<short-description>` for a bug fix,
  `docs/<short-description>` for docs-only changes, `chore/<short-description>`
  for everything else (build config, cleanup).
- Open a PR back into `main`. Once it's merged, delete the branch, pull
  latest, then start the next task branch.

## Workflow

**One-time setup:**

```bash
git clone <repo-url>
cd <the-folder-git-just-created>
mvn -q -DskipTests package   # confirms the project builds
```

**For every task:**

1. Make sure `main` is up to date before branching off it:
   ```bash
   git checkout main
   git pull
   ```
2. Create your branch:
   ```bash
   git checkout -b feature/<short-description>
   ```
3. Make your changes, then check what you've changed:
   ```bash
   git status
   git diff
   ```
4. Stage and commit:
   ```bash
   git add <files-you-changed>
   git commit -m "Short description of what you did"
   ```
5. Push your branch (first push needs `-u` to link it to GitHub):
   ```bash
   git push -u origin feature/<short-description>
   ```
6. Open a Pull Request on GitHub targeting `main`. Fill in what changed
   and how you verified it.
7. Add `DevBytAmir` as reviewer. Merges use
   **Squash and merge** to keep `main`'s history one commit per PR. Once
   merged, clean up locally:
   ```bash
   git checkout main
   git pull
   git branch -D feature/<short-description>
   ```
   Use `-D`, not `-d`, since it's a squash merge: git won't recognize the
   branch as "fully merged" even though it is.

**Rules of thumb:**

- Never commit directly to `main`, always go through a branch + PR.
- Keep PRs small and scoped to one task (ideally one GitHub issue) so
  they're easy to review.
- Before opening a PR, run `mvn test` locally. This also runs Checkstyle
  (`config/checkstyle.xml`, bound to the `validate` phase) and fails the
  build on a violation, same as CI. Run `mvn checkstyle:check` on its own
  if you just want the style check without compiling/testing.
- Never change the *logic* in `src/main/java/eduni/` or
  `src/main/java/simu/framework/` without raising it with the team
  first: those are the frozen framework files given by the course
  template. Formatting (the project's indentation convention) was
  already normalized once; no need to touch them again.
- If your branch falls behind `main` (someone else merged first), update
  it before requesting review:
  ```bash
  git checkout main
  git pull
  git checkout feature/<short-description>
  git merge main
  ```

## Working from an Issue

Pick an open issue from the repo's **Issues** tab (assign yourself, or
comment so two people don't grab the same one), then branch/commit/PR as
above. Each issue corresponds to exactly one checkbox in
[`ROADMAP.md`](./ROADMAP.md): check it off there in the same PR that
closes the issue.

**Link the PR to the issue** by putting one of these anywhere in the PR
description:

- `Closes #12` (or `Fixes #12`) if this PR finishes the issue. GitHub
  auto-closes it the moment the PR is squash-merged into `main`.
- `Related to #12` if this PR only makes partial progress.

**Before opening a PR, checklist:**

- [ ] `mvn test` passes locally
- [ ] `CHANGELOG.md` has a new bullet under `[Unreleased]` (see below)
- [ ] `ROADMAP.md` checkbox(es) updated if this finishes or starts
      something tracked there
- [ ] PR description says what changed, how you verified it, and links
      the issue (`Closes #N` / `Related to #N`)

## Continuous Integration

Every PR into `main` runs `.github/workflows/build.yml` (`mvn test`). A red
X on your PR means it failed. Fix it before merging.

## Changelog & versioning

Changes are tracked in [`CHANGELOG.md`](./CHANGELOG.md), following
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and
[Semantic Versioning](https://semver.org/) (`MAJOR.MINOR.PATCH`).

**When you open a PR, add an entry under the `[Unreleased]` section.**
Create the relevant subheading if it doesn't exist yet:

```markdown
## [Unreleased]

### Added
- Short description of what you added.

### Changed
- Short description of what you changed.

### Fixed
- Short description of what you fixed.
```

One bullet per notable change is enough.

**Version numbers** (`MAJOR.MINOR.PATCH`, e.g. `0.1.0`) only get bumped
when `main` is tagged as a release:

- `PATCH` (`0.0.x`): bug fixes, no new features.
- `MINOR` (`0.x.0`): new features, backward compatible.
- `MAJOR` (`x.0.0`): breaking changes, check with the team first.

To cut a release:

1. Rename `[Unreleased]` to the new version and date (e.g.
   `## [0.1.0] - 2026-11-20`), add a fresh empty `[Unreleased]` section
   above it.
2. Bump `<version>` in `pom.xml` to match.
3. Update the Version badge at the top of `README.md`.
4. Commit, then tag and push the tag:
   ```bash
   git tag -a v0.1.0 -m "Release v0.1.0"
   git push origin v0.1.0
   ```
