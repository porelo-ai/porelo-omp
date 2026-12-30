# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

Headings name this package's version; Oh My Pi's version is what the package installs and
appears as an entry rather than a heading. One sentence per change - `git log` has the detail.

## [Unreleased]

### Added

- `porelo-agent-omp` is published for arm64 too, as a .deb and an .rpm beside the x86-64 ones, and a task there runs the arm64 build of Oh My Pi at the pinned version and digest.
- A task's Oh My Pi knows the MCP servers the project grants it: the adapter writes each into its settings with the address of Porelo's gateway and the task's own token, never the server's key.
- The adapter tells Porelo when Oh My Pi's provider answers that the usage limit is reached or the paid balance is spent, and when it resets where the answer names it; a short rate limit or any other error tells it nothing.
- The adapter reads its task's usage from the provider's answers Porelo's broker saw, with porelo-agent-wire, and declares which requests generate, so Porelo itself reads no provider's format.
- A finished unattended run answers its last reply, `session.waiting.last_message`: the text parts of the
  last assistant `message_end`, never its reasoning or a tool's output; a run without a reply answers nothing.
- The definition says how an attended session takes an opening text, `session.opening_flag: ""`, so Porelo
  opens a discussion on Oh My Pi with the person's text as its first turn, after which it waits for them.
- Unattended tasks report tool calls, shell command lines, background job completion times, and named sub-agent spans to Porelo.
- A task's agent starts no subagent unless the task allows it, and then no more at once than it says, with none of their own. A task's skills are switched off.
- The adapter says what it finds of Oh My Pi on the host: set up by its `agent.db`, and its sign-ins by provider and kind, read from that database read-only; the definition names `config_dir`.
- Each sign-in the adapter finds in Oh My Pi's database that an import can take says, for a person choosing one to carry to a host, the account its row names, when the access token carried expires and when Oh My Pi last wrote the row, never a value; a sign-in a remote broker holds is not offered.
- `porelo vault import omp` takes a sign-in Oh My Pi holds, for the provider asked for: an API key, Copilot's GitHub token, or an Anthropic subscription with what renews it.
- The definition names how its sign-in is answered, `login.flow: device-code`, so a person granting GitHub Copilot on a host over SSH can be told to confirm the code on GitHub's page; the Porelo it builds against reads the key, and its agent listing names the flow.
- `porelo vault authorize github-copilot` grants GitHub Copilot on github.com through the OAuth app Oh My Pi itself signs in with there, and the weekly update stops when a new pin signs in with another.
- The package carries the full license texts of what its executable compiles in from outside Porelo - SnakeYAML, JSpecify, sqlite-jdbc and the GraalVM runtime - in `THIRD-PARTY-NOTICES`, in its doc directory and as an RPM license file, and its Debian copyright names them.

### Security

- `porelo-agent-omp` is built by GraalVM CE 25.6, whose Base64 decoder no longer lets a malformed string from outside run code (CVE-2026-114938), and its build refuses a JDK below 25.0.5.1; a task's image on this repository installs the same GraalVM by its digest.

### Changed

- The adapter answers Porelo over HTTP in the contract Agent 8.1 from porelo-contracts, no longer over varlink, and both packages require a Porelo that speaks it, `porelo-agent-protocol` 8.
- The adapter builds against `porelo-wire-adapter` beside `porelo-wire`, since Porelo moved the adapter protocol into an artifact of its own; the package's copyright names both, under Apache-2.0.
- Both packages depend on Porelo 0.5.2~snapshot.779 or later, the first that speaks Agent 8.2 and so wakes the agent by its command, so the package manager refuses an older Porelo.
- The adapter installs as `/usr/libexec/porelo/adapters/omp/adapter`, found by Porelo by its describe.
- Oh My Pi describes its agent service in the contract Agent 8.1, naming every function it answers and the credential kinds it takes (`api-key`, `oauth`, `access-token`), so Porelo calls only supported functions and lends only credentials the adapter accepts.
- Both packages depend, beside `porelo`, on `porelo-agent-protocol` 8, the major of the Agent contract this adapter describes: Porelo refuses a major it does not speak, older or newer.
- Reading Oh My Pi's sign-in database waits for a lock its running Oh My Pi holds one second times the `machines` factor of the limits Porelo passes with `--limits`, when finding sign-ins and when taking one, so a slow machine does not hide a sign-in.
- The definition says how Oh My Pi takes a reasoning effort - `--thinking={effort}` with off, minimal, low, medium, high, xhigh, max, auto - for a Porelo that offers it at a start; an older Porelo skips it.
- An unattended task's log shows each tool call with its key input - a command's first line, a file's path, a search's pattern, else what the call says it intends - and each result by whether it failed, with its first line or its size - a failure with its first three lines, so its cause shows - never the whole output; no other argument, which may be a file's content or a secret, is shown.
- An unattended task's log shows what Oh My Pi says and does and no event as raw JSON: an event it does not know is left out, and one that reports an error or a warning - by its type, level, status or a flag, or an error it carries - is always shown as such, on one line.
- omp is installed by root at `/usr/local/bin/omp`, so the agent in a task cannot replace what the next start runs, and `omp update` fails to write over it.
- The acceptance legs run on every forge, the host's lending each a machine of its kind from its pool through `PORELO_POOL_SSH`, and a leg takes the packages its run built from the Actions cache, keyed by the run; GitHub's artifact stays for the release job.
- Central's snapshots (`central.sonatype.snapshots`) are asked only for `org.fuin.porelo`, the group listed in `.mvn/rrf/`, through the switch in the now committed `.mvn/maven.config`, on a forge too, where they are read beside its registry and the newest wins; the forge's own repository stays unfiltered. The daily shared rules check refuses a filter that would let another name out.
- The CI takes the runner's distribution packages and the Oh My Pi binary the update job checks from the Actions cache, keyed by the package list's hash and the binary's digest, each file checked against its hash before use, so an outage of a package mirror or the release host fails only a run on a new pin.
- The package says that the `porelo-wire` classes in its executable are under Apache-2.0, in its
  Debian copyright and its RPM license, with the license's text beside the GPL's in the RPM.
- Oh My Pi pinned to 19.8.14 (was 18.4.1).
- The code is in the shared style, google-java-format in its AOSP variant, with YAML and Gherkin at four spaces, and `validate` refuses code that is not; `.git-blame-ignore-revs` lets `git blame` skip the commit that reformatted it.
- The acceptance suite allows the agent 120 seconds to reach work and an unattended run 120 seconds to end, about four times what the adapters' rented test machine measured, so a run stuck at a question fails in minutes, not half an hour.
- Built on the snapshot of `porelo-parent` (0.2.2-SNAPSHOT, with the release tooling 0.5.2-SNAPSHOT), against Porelo 0.5.2-SNAPSHOT.
- No checkout leaves the job's token in `.git/config`; the weekly update's push gets it from its own environment, and no other step holds it.
- The weekly update neither calls its pull request green nor merges it unless every step before succeeded, so a step ended by its time limit or a cancel stops it as a failed gate does.
- A release is not uploaded when the release index cannot be read, and a publish is believed only once the index lists the exact package file it uploaded.

### Fixed

- A message that wakes Oh My Pi no longer joins and sends what a person has half written in its input: the definition's `session.wake_command` hands the line over instead of having it typed.
- With Oh My Pi 19.4.6 an open question is read as waiting for a person again, and never as at rest, so no wake
  line is typed into it: 19.4.6 draws its question in a box headed `╭─ Ask ─` without key hints, and the rule now
  looks for that header in the last 30 lines.
- With Oh My Pi 18.20.2 an open question is read as waiting for a person again, and never as at rest, so no wake
  line is typed into it: the rule follows the footer of its new question form, `next field · ⎋ cancel`.
- An attended task on Oh My Pi 18.18.1 starts at its prompt again: the adapter marks the setup wizard done at version 3, which 18.18.1 asks for with a step about updates.
- A task on Oh My Pi 18.11 is seen at work: the adapter reads the start of the status line under omp's prompt, since 18.11 no longer draws the welcome box it read before, and the setup wizard still hides it.
- A log line cut to its readable length is cut between characters, never inside one that takes two UTF-16 units, such as an emoji.
- The log formatter and the run's end drop every terminal control character but a newline and a tab, so an escape sequence from a model, a tool or a provider cannot act on the terminal that shows the log.

## [0.5.0] - 2026-10-17

### Changed

- The adapter is renamed with the product it serves: it is `org.fuin.porelo:porelo-agent-omp`, its packages `porelo-agent-omp` depend on `porelo`, provide `porelo-agent` and install into `/usr/libexec/porelo/agents`, and its repository is `porelo-ai/porelo-omp`.
- Every workflow's token reads only at its top; only the update job may push the pin's branch and open its pull request, and only the job that deletes old runs may delete them.
- A tag's build takes nothing from Central's snapshots and asks for nothing again, and a tag on a Porelo snapshot is seen refused by the channel step itself, run in a test.
- The wake scenarios read the model's answer rather than the typed line, and wait for the agent at rest, or for its tool at work, instead of fixed pauses.
- Built against Porelo 0.5.0 and on `porelo-parent` 0.2.0, which brings the release tooling 0.5.0.
- Every workflow run is titled by its workflow, the branch or tag and the commit; the shared rules run as `Shared rules check`, the weekly pin move as `Agent version update`.

## [0.4.1] - 2026-10-08

### Added

- The build reads the version from the `.deb` and `.rpm` it made and fails unless it is the project's, as the packages map it.

### Changed

- A push that changes only documents - Markdown, `mkdocs.yml`, `doc/` or `issues/` - no longer starts the build.

## [0.4.0] - 2026-10-05

- Initial public version.
