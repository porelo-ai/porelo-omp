# Decisions

Settled reasoning that outlives the change that produced it. A decision is written here when
somebody would otherwise ask "why is it like this?" and find only code.

Accepted risks live here too. An accepted risk is not a forgotten one: it says what the exposure
is, why it is not being removed, and what would change the answer.

Ordered by what each decision covers: what the package is, how the agent is pointed at the broker,
what it may do in a task, how it is built and updated, and the risks accepted on the way.

| What it covers | What holds |
|---|---|
| The package | [Why the package is small and the download is not](#why-the-package-is-small-and-the-download-is-not) - about 6 MB carrying a 200 MB fetch, checked against upstream's digest |
| The package | [What the acceptance proves, and with what](#what-the-acceptance-proves-and-with-what) - Fedora 44, the installed package, a real credential |
| The package | [Installed beside Pi, nothing is shared but two variables](#installed-beside-pi-nothing-is-shared-but-two-variables) - no file claimed by both packages; `PI_CONFIG_DIR` and `PI_PROFILE` stay unset |
| The package | [What the adapter finds of Oh My Pi on the host](#what-the-adapter-finds-of-oh-my-pi-on-the-host) - `agent.db` read read-only: each provider's sign-in by kind, and what an import takes |
| The broker | [A fork is not a promise: how this agent is pointed at the broker](#a-fork-is-not-a-promise-how-this-agent-is-pointed-at-the-broker) - the extension loads and does not redirect; a file does |
| The broker | [The broker at a host address](#the-broker-at-a-host-address) - omp takes only a URL; `host.containers.internal` with the port of the task's broker, the provider's `/api/v1`, a file at `0600` |
| The broker | [A model id that starts with a provider's name goes to that provider](#a-model-id-that-starts-with-a-providers-name-goes-to-that-provider) - measured on 18.1.13; prefix the provider |
| The broker | [GitHub Copilot is brokered by one header, because omp exchanges no token](#github-copilot-is-brokered-by-one-header-because-omp-exchanges-no-token) - a person's grant on the host, a task token in the container, the provider ranked first |
| The task | [omp does not check for a newer version in a task](#omp-does-not-check-for-a-newer-version-in-a-task) - the check could only fail, and never installs anything |
| The task | [No host of its own, and six refused](#no-host-of-its-own-and-six-refused) - what 18.1.13 resolved and did not need |
| The task | [omp starts at its prompt: the setup wizard is marked done](#omp-starts-at-its-prompt-the-setup-wizard-is-marked-done) - a wizard opens even with a credential; setupVersion: 3 answers it on 18.18.1 |
| The task | [Reaching work is checked on the rendered screen, because omp draws its prompt first](#reaching-work-is-checked-on-the-rendered-screen-because-omp-draws-its-prompt-first) - a declared marker, three seconds on screen; the byte stream passes wrongly |
| The task | [Waiting for a person is read from the header of the question's box](#waiting-for-a-person-is-read-from-the-header-of-the-questions-box) - `╭─ Ask ─` in the last 30 lines, attended only |
| The task | [A wake line is handed over, never typed](#a-wake-line-is-handed-over-never-typed) - an extension takes it; a person's half-written request stays in the input |
| The task | [A task that comes back continues its conversation](#a-task-that-comes-back-continues-its-conversation) - `--resume` with the id from the session record |
| Updates | [Its release cadence is unlike the other two](#its-release-cadence-is-unlike-the-other-two) - many releases to Pi's few, so no rule follows from a shared origin |
| Updates | [What an update takes, and when](#what-an-update-takes-and-when) - three days old and still the newest, a patch bump, a real model call |
| The build | [The release tooling is Porelo's, configured from the pom](#the-release-tooling-is-porelos-configured-from-the-pom) - data beside the pin, and the matrix its digest parser was measured on |
| The build | [A release is built from releases only](#a-release-is-built-from-releases-only) - on a tag no snapshot repository, Central's, the forge's or the upstream one, and a tag on a Porelo snapshot refused by the step itself |
| The build | [Accepted risk: a forge's snapshot can lose to the upstream's](#accepted-risk-a-forges-snapshot-can-lose-to-the-upstreams) - the newer timestamp wins for one version; nothing here builds against a snapshot it publishes |
| The build | [Actions run from a commit, and Dependabot moves them](#actions-run-from-a-commit-and-dependabot-moves-them) - every `uses:` at a commit, `check-actions` refuses the rest, GraalVM by Porelo's pin |
| The build | [An acceptance leg rides out Central's rate limit](#an-acceptance-leg-rides-out-centrals-rate-limit) - the suite comes from the build job's cache, a leg asks nothing anew, and a 429 is retried eight times |
| The build | [NullAway comes from `porelo-parent`](#nullaway-comes-from-porelo-parent) - one compiler configuration for every repository; `.mvn/jvm.config` stays here |
| The build | [The changelog is written by hand, and nothing enforces it](#the-changelog-is-written-by-hand-and-nothing-enforces-it) - requiring an entry belongs to Porelo's changelog check, on logchange |
| Risk | [Accepted risk: the release binary and its digest share one trust root](#accepted-risk-the-release-binary-and-its-digest-share-one-trust-root) - nothing independent to verify the download against, and why that stays |
| The task | [The MCP servers of a task are named in the agent's own file](#the-mcp-servers-of-a-task-are-named-in-the-agents-own-file) - in `mcp.json` of the agent directory; a repository's entry of the same name wins |
| The task | [Accepted risk: a task's subagent bound is the agent's own](#accepted-risk-a-tasks-subagent-bound-is-the-agents-own) - the CLI holds it, and its shell can start another copy; a hard bound is Porelo's |

## Why the package is small and the download is not

The package is about 6 MB because it fetches upstream's self-contained 200 MB binary at image-build
time and checks it against the digest upstream publishes, rather than carrying it. The trade is
recorded in the accepted risk below: one trust root for both the binary and its digest.

## What the acceptance proves, and with what

Run whole on **Fedora 44** against the installed `.rpm` with a **real OpenRouter key**:

- both packages install from the package repository rather than from a build tree;
- `porelo` discovers an agent it was never linked against;
- **the agent authenticates against the provider and completes a prompt**;
- the container holds no credential but the task-scoped token;
- and the key appears in no log the run produces.

Also measured: the digest matching upstream's published sum; `omp --version` on a stock
`ubuntu:24.04` with nothing added; the broker path end to end with a deliberately fake key, ending
in the provider's own 401 rather than the proxy's; and coexistence with Pi, whose tree is nearly
identical under a different name and is exactly where a collision would hide.

## Installed beside Pi, nothing is shared but two variables

Oh My Pi and Pi are near-identical trees under different names, which is where a collision would hide.
Porelo finds their host adapters at `/usr/libexec/porelo/adapters/omp/adapter` and
`/usr/libexec/porelo/adapters/pi/adapter`, using each adapter's describe.

Measured on Ubuntu 26.04 with both packages installed:

| | `porelo-agent-omp` | `porelo-agent-pi` |
|---|---|---|
| agent name | `omp` | `pi` |
| binary in the container | `omp` | `pi` |
| what the package installs elsewhere | `/usr/share/porelo/sbom/porelo-agent-omp.cdx.json` | `/usr/libexec/porelo/adapters/pi/pi-tree.tar.gz` |
| where the tool lands in the image | `/usr/local/bin/omp`, root's | `/opt/pi`, `/opt/node`, `/usr/local/bin/pi` |
| file Porelo writes into the container | `.omp/agent/models.yml` in the agent's home | `.pi/agent/extensions/porelo-route.ts` in the agent's home |

`comm -12` over the two `dpkg -L` listings finds no file claimed by both, and `porelo agents` lists
each under its own name from its own package.

**One shared name remains, and it is an environment variable.** omp honours `PI_CONFIG_DIR` and
`PI_PROFILE` from its ancestry. Either one moves its config directory away from `.omp/agent` in the home, so the
file Porelo writes is never read and the task talks straight to the provider - measured. Porelo sets
neither, and nothing in a task image sets them.

## A fork is not a promise: how this agent is pointed at the broker

Oh My Pi is a fork of Pi, and sharing an origin does not mean sharing a mechanism.
**`registerProvider` survives the fork** - same name, compatible signature - **and it does not
redirect a built-in provider** in 18.1.13. Measured: the extension loads, runs, writes its marker,
and requests still go to `openrouter.ai`.

What works is `providers.<name>.baseUrl` in `.omp/agent/models.yml` in the home, so the container is pointed
at the broker **by a file rather than by a variable or an extension**. The packaging this agent
shares with Pi matters more than the mechanism it does not.

## The broker at a host address

omp can only be given a URL. It gets the port of the task's own broker on the host, at
`host.containers.internal`, and Porelo places nothing in the task for it. The broker listens on the host's
loopback only, never on every interface; that loopback is mapped into the task, and where it cannot be, the
task is refused. It answers only a request with the task's token, over a connection of the account that runs
the task. The broker itself stays on the host, where it keeps the host's DNS and egress and holds the real
credential.

What the container gets is one file, `.omp/agent/models.yml` in the agent's home, and no variable:

```yaml
providers:
  "openrouter":
    baseUrl: "http://host.containers.internal:<port>/api/v1"
    apiKey: "porelo_pt_…"
```

`porelo_pt_…` is a token for this task only; the broker checks it, swaps in the real key and reissues
the request to `https://openrouter.ai`. Three things about the file are load-bearing:

- **`/api/v1` belongs to the provider, not to omp.** OpenRouter serves the OpenAI dialect there, and
  omp appends its own `/responses` to whatever base URL it is given. A base URL without `/api/v1`
  answers 404.
- **The address is a name with one IPv4 entry.** `host.containers.internal` stands in the task's hosts
  file with an IPv4 address and no IPv6 one, so Bun never tries an address the broker does not listen on.
- **It is written `0600` and owned by the agent user**, because it holds a token.

A task whose `vault.log` shows no request at all never used the endpoint: omp's own output, the file in
the container and the two variables in
[Installed beside Pi](#installed-beside-pi-nothing-is-shared-but-two-variables) are where to look.

## A model id that starts with a provider's name goes to that provider

`--model` is passed straight through, and omp resolves it against its bundled catalogue. Measured on
18.1.13:

```
--model z-ai/glm-4.6                   -> provider openrouter, which is the one with a credential
--model openai/gpt-4o-mini             -> provider openai, which has none: "No API key found"
--model openrouter/openai/gpt-4o-mini  -> provider openrouter
```

A bare id resolves to the provider with a credential **unless its first segment is itself a
provider's name** - then that provider wins and the run fails looking like a missing key. Prefixing
the provider answers it. Whether the provider order the adapter writes (see GitHub Copilot below)
changes this on 18.4.1 is not measured.

## GitHub Copilot is brokered by one header, because omp exchanges no token

A subscription reached through a browser sign-in is what this agent is for, and Copilot is the one
that matters: an organisation that has approved only Copilot can run Oh My Pi only if Copilot
can be brokered. **It can, measured on 18.4.1** with a real Copilot account, through Porelo on a VM:
`--provider github-copilot` answered, and the container held only the task's token - no GitHub token
in its environment or its files.

**Why one header is enough:** omp sends the GitHub OAuth token itself to Copilot as `Authorization:
Bearer`, with no exchange for a short-lived Copilot token - its source says so, and its refresh hands the
same token back. So the broker mints nothing; it replaces one header. The token comes from GitHub's
device flow - OpenCode's OAuth app on github.com, scope `read:user` - which a person grants once on the
host with `porelo vault authorize github-copilot`. The token never expires, so Porelo keeps it as it is,
and removing it here cannot revoke it: that is done at GitHub, under Authorized OAuth Apps. An
organisation that restricts third-party OAuth apps has to approve OpenCode's, which is a different
approval from Copilot's.

**omp's own store is not in the way.** `/login` writes into `agent.db`, but a key in `models.yml`
ranks above it, and the adapter writes the endpoint and the task's token there for Copilot as for any
provider. A base that is not Copilot's own is kept as given, with Copilot's headers and per-model paths
under it, and omp does not then ask `api.github.com` for an endpoint; none was asked in the run.
`porelo vault import` reads that store (see "What the adapter finds of Oh My Pi on the host"); Oh My
Pi's other `/login` services are not brokered.

**The task's provider is ranked first.** Several providers offer the same model id - `gpt-4.1` is
`openai`'s too - and without an order omp picks `openai`, which the task has no key for. So the
adapter writes `modelProviderOrder: [<the task's provider>]` into its settings, and a bare model goes
to the provider the task was started with. Proven by `OmpContainerSetupTest` and the run above.

## omp does not check for a newer version in a task

**Read in 18.1.13, not run:** with `startup.checkUpdate` on, which is the default, omp
asks the npm registry or GitHub for a newer release at start and shows a notice. It installs nothing
by itself. Neither host is reachable from a task, so the check can only fail.

**How it is stopped:** `startup.checkUpdate: false` in `.omp/agent/config.yml` in the home, written into every
container. Measured on 18.1.13: `omp config get startup.checkUpdate` answers `false` with the file
and `true` without it.

**What is not covered:** `omp update` has no switch. It cannot replace the binary, which is root's at
`/usr/local/bin/omp`, and the task reaches neither host it would download from.

**What would change it:** an omp release that installs updates by itself, or a switch for
`omp update`.

## No host of its own, and six refused

omp needs nothing to resolve before it will start: the provider's host is declared by the provider,
so `omp.yaml` has no `allowed_domains`. Its `refused_domains` are what 18.1.13 resolved during a
headless run - `catalog.stencil.so`, `api.kilo.ai`, `api.venice.ai`, `zenmux.ai`,
`coding-intl.dashscope.aliyuncs.com`, `registry.npmjs.org`: its own model catalogue, live model lists
for providers the task has no credential for, and the registry it was published to. Every one was
answered NXDOMAIN and the run still reached its endpoint and completed, which is why they are refused
rather than allowed. Listing them lets a reviewer, and the domain-coverage check, tell a refusal from
an oversight.

Every provider Porelo knows is declared for it, because it speaks `native` - whichever dialect its
provider does. OpenRouter and GitHub Copilot are the ones that have been run.

## omp starts at its prompt: the setup wizard is marked done

**A fresh omp opens at a five-step setup wizard** - providers to sign in to, the default model, glyph
mode, composer layout, theme - **even with a credential in place.** Attended, the task then waits at
a menu. Skipping every step writes `setupVersion: 2` to `.omp/agent/config.yml` in the home and nothing else
that changes behavior; the rest is session state. So the config file this adapter writes carries
that line, and omp starts at its prompt.

Measured on 18.1.13 at a terminal, a fresh task per run: without the line, the wizard; with it, the
prompt - with a credential, and without one (omp started by hand in a task with a shell attached,
since Porelo does not start the agent without a credential; it then warns that no model is
available). **Headless**, a prompt run answers and exits either way: the wizard is attended only.

**18.18.1 asks for version 3**, with one more step, how new releases reach you (update automatically
or notify), and opens at that step for a file at version 2; `startup.checkUpdate: false` does not keep it
away. Which release since 18.14.2 added it was not measured. Skipping it writes `setupVersion: 3` and
nothing else that matters, so the line is now 3.
Measured in a task of the 18.18.1 pin with a copy of the written file at 2 and at 3. A pin that raises
the version again stops every attended task at a menu, as this one did.

## Reaching work is checked on the rendered screen, because omp draws its prompt first

**The acceptance run fails when anything comes before omp's prompt**, known or not. The definition
declares `📁 /workspace`, the start of the status line omp draws under its prompt, and the kit's step waits
for it attended, typing nothing; a second scenario requires an unattended run to end within its bound.
**omp draws its prompt before a dialog and the dialog over it**: in the bytes of a start with the setup
wizard back, 18.4.1's welcome box came at 3,509 and `Setup step` at 468,241. So a check that reads the
byte stream passes while the wizard is up - measured, it did. The step reads the screen as the task's tmux
renders it, and needs the marker there for three seconds on end. Measured on 18.11.0 with `setupVersion: 2`
taken out of the build, it fails and reports the wizard ("Setup step 1 of 5 … Select provider to login");
with the line in, the five scenarios that attach pass. 18.11 dropped the "Welcome back!" box the marker read
before, which is why it is the status line now. The 18.18.1 pin shows it: its pull request ran no leg, as no pull
request does, and the legs of its push to `main` failed "reaches work" on the screen "Setup step 1 of 1 /
Keep omp up to date".

## What the adapter finds of Oh My Pi on the host

**The database is read, read-only** (the operator's decision of 2026-11-11 reversed "never opened"). A regular
`agent.db` in `.omp/agent` in the home is a configuration finding with its path. Its sign-ins are in table
`auth_credentials`: a provider, `credential_type` `api_key` or `oauth`, `data` as JSON, and `disabled_cause` set on a
tombstone. One finding per provider with a live row, in Porelo's order (`anthropic`, `openai`, `google`,
`github-copilot`, `openrouter`, then the rest), each with the path, provider and kind, never a value: `api_key` is an API
key, `oauth` a subscription, except OpenRouter's, which ends in a key. A row is importable when Porelo has the provider and
can take its shape; not a Copilot row with `enterpriseUrl`, nor one whose refresh token is a remote broker's
`__remote__`. Of several live rows of a provider, the first by id, as Oh My Pi lists them. A readable database without a
live row is "not signed in". No such file is no finding; a directory it may not look into, a file that is no SQLite
database, or a schema version other than the pinned package's is a sign-in "cannot say", and an import refuses it.

**Never in Oh My Pi's way.** The database is open while Oh My Pi runs, in WAL mode, and its rows may be only in
`agent.db-wal`: on a host measured, `agent.db` held a bare 4 KB page. So the reader is `sqlite-jdbc` (Apache-2.0; SQLite
is public domain), opened read-only and never `immutable` (which skips the WAL), with a one-second busy timeout, one query
per table, and closed at once. It is opened by a `file:` URI: sqlite-jdbc reads what follows a `?` in a plain path as
connection settings, so a directory named with one would have changed how the file is opened. A WAL reader blocks no writer; at worst it holds a checkpoint back for one query. A unit
test reads a database whose writer is still open, and checks that no file appears beside it.

**The schema is Oh My Pi's, not a contract.** `auth_schema_version` says which: 8 in 18.18.1 (5 in a 16.3 database),
read in `packages/ai/src/auth/sqlite-credential-store.ts` and in a database 18.18.1 wrote. A pin that moves it makes the
findings "cannot say" until the reader knows the new version. What the extractor sends is read in the same release:
Copilot's GitHub token is the row's `refresh`; Anthropic renews at `https://api.anthropic.com/v1/oauth/token` with the
client `9d1c250a-e61b-44d9-88ed-5944d1962f5e` (kept there in base64), from
`packages/catalog/src/compat/rules/auth/anthropic.kdl`. Once imported, Porelo and Oh My Pi hold one Anthropic grant,
and the first to renew may end the other's; Pi's import has the same exposure.

**Only the binary shows the library loads.** SQLite comes as a JNI library the reader loads at run time, which the
linkage check of the binary's `NEEDED` does not see. `NativeDatabaseCheck` starts the built binary as Porelo does and
asks it what it finds and what an import takes, from such a database. sqlite-jdbc unpacks the library to `/tmp` under
a random name (`TMPDIR` does not move it) and removes it on exit, so on a `/tmp` mounted `noexec` a read fails;
`org.sqlite.tmpdir` would move it, and nothing sets it.

Read in the pinned package 18.12.1, not run. `PI_CODING_AGENT_DIR` moves `.omp/agent` in the home and `PI_CONFIG_DIR` moves
`.omp` in the home, and `OMP_PROFILE` selects a profile elsewhere. The adapter reads no environment: a moved directory reaches it
only as the `configDirectory` Porelo passes, so an account that moved it reads as nothing there. A sign-in for Oh My Pi
is made with `vault put` and `vault authorize github-copilot`. `vault login omp` refuses, and only because no
directory was named: with `config_dir` it must go on refusing, which needs Porelo to read a `login:` section without
`arguments` as no login, since the definition's section holds only `flow` and `grants`.

## Its release cadence is unlike the other two

Hundreds of npm versions against Pi's pre-1.0 handful, often a release a day. Nothing in the
update pipeline can be shared with Pi on the grounds of the two being the same project. The ageing
rule is the same as the other two's, and it is what answers the cadence - see below.

## Waiting for a person is read from the header of the question's box

Porelo tells a person the agent is waiting for them from `session.waiting` in the agent's YAML: literal
lines on the attached screen that only a question draws. On 19.4.6 a question Oh My Pi puts is a box headed
`╭─ Ask ─` holding the question, its choices and `Submit`, with no key hints; below it stand the working line and
the status line. 18.20.2's form, headed `╭─── Ask ───` with a footer ending `⇥ next field · ⎋ cancel`, is no longer
drawn. The rule is `╭─ Ask ─` in the last 30 lines: with a one-line question and three choices the header is the
11th non-empty line from the bottom (measured on the VM), and a longer question or more choices push it up. Its
working line starts with `⎋`, which is why the rule is not that symbol. The window title's `π !` says the same, but
Porelo reads the screen; the box is drawn for its ask tool, not the model picker or /login - it under-reports,
the safe direction.

**Proven three ways.** `WaitingDeclarationTest` reads the declaration against the measured screens, and
fails without it. By hand on the VM, Porelo read the agent as not waiting at rest and as waiting once it
asked. `waiting.feature` drives it to a question at the version it pins and asks Porelo, never the
screen - so a release that words its questions differently fails the build instead of going quiet. The scenario enters the prompt with the kit's `I enter`, text and Enter together, which Oh My Pi takes as typed and submits.

**Unattended there is nothing to declare**: a run that wanted to ask ends, and Porelo says what it said
last rather than that it waits.

**What would change the answer:** a release that draws its questions differently, which the scenario is
there to catch.

## A wake line is handed over, never typed

Porelo wakes an agent at rest with one fixed line. Typed into the console, that line joined whatever a person had
half written there, and its Enter sent both. So the definition names `session.wake_command`, which Porelo runs in the
container as the agent's user, and nothing is typed.

**For Oh My Pi an extension takes it**, `porelo-wake.ts`, and calls `sendUserMessage`. Measured on 19.8.6 at a terminal:
a turn begins at once, and a two-line draft stays as it was. Only a session with a screen (`hasUI`) looks for a line.

**Only an agent at rest is given the line.** While it works or asks, a sent line would be queued, and Esc puts what is
queued into the input, before the person's draft: measured, that was the joined text again. So the command fails then,
and the message waits. The file goes only once the line is seen to start its turn, since sending answers nothing and is
refused without a word while the history is compacted.

The command lays the line down in a directory only the agent's user can read and waits until it is taken. After 5
seconds it takes the line back and fails, so Porelo tries again later: a line is not lost, and one left behind does not
arrive a second time.

## A task that comes back continues its conversation

Porelo records the session a task's agent ran and passes it back with `--resume` when the task starts
again. **`--resume`, not `--session`:** 18.4.1 has no `--session`, and a task started again with it fails
on an unknown option. Where the id is, `omp.yaml` declares under `session.session_id`. Measured on
18.4.1: an unattended run's first record, `{"type":"session"}`, carries it as `id`. An attached session is
kept as `.omp/agent/sessions/--workspace--/<timestamp>_<id>.jsonl` in the home, with the same `{"type":"session"}`
record inside it after a title record; Porelo reads the id from inside the newest session file.

**Proven at the version it pins.** `SessionIdDeclarationTest` reads the declaration against the measured
records and file names. `session.feature` drives it through Porelo on a VM: a word to remember in one run,
the task started again, Porelo reporting that it continues the session, and the word given back although
the second prompt never names it.
The attached half is proven the same way: a message, the task stopped and started
again, and the earlier message back on its screen.

## The release tooling is Porelo's, configured from the pom

The release tooling is the shared `porelo-release`, not a copy in each agent repository: copies of
one tool drift apart.

**What differs between agents is data**, and it lives in `pom.xml` as `porelo.release.*`, beside
`agent.cli.version`: the label, the source definition, the newest GitHub release as upstream, and
the `SHA256SUMS.txt` both architectures' digests are read from. Flags on each call would put the same facts on every
workflow line, and the second copy is the one that goes stale. At package time the tool is a
plugin dependency of the exec plugin, not of the project, so it never reaches the bill of materials
or the native image's classpath.

**The digest parser was measured on this matrix**, each row served as a `SHA256SUMS.txt` to the tool's
`check-pin`:

| input | expected |
|---|---|
| one valid digest for the asset | accepted |
| the asset absent from the body | refused, exit 1 |
| two different digests for the asset | refused, exit 1 |
| `abc123` | refused - not a digest |
| 64 uppercase hex characters | refused - not lowercase |
| the same digest twice | accepted |

**Also measured of the tool:** `add-fetched-cli` writes the bill entry for the fetched binary;
`upstream-version` answers `rollback` for a newest release older than the pin; `check-pin` fails on
a digest one character off; `compare-bills` stops on a component the update did not name.


## A release is built from releases only

Between releases everything is built on snapshots: `porelo.version`, the parent, and with the parent the release
tooling. A tag's build takes none of them.

- **No snapshot repository on a tag.** The snapshot repositories are three profiles in `settings.xml`: `standard`
  (Central's snapshots, under the id `central.sonatype.snapshots`, asked only for `org.fuin.porelo`) wherever the
  filter's switch in `.mvn/maven.config` and its file in `.mvn/rrf/` are, on a forge too, `forge` where
  `MAVEN_SNAPSHOTS_URL` does, and `upstream` where `MAVEN_UPSTREAM_SNAPSHOTS_URL` names where the snapshots a forge's
  registry does not hold come from. On a forge Sonatype is so asked beside its registry: on the local Forgejo a newer
  snapshot of `main` on Sonatype can shadow one the forge published from a branch, and a forge that cannot reach
  Sonatype waits on it; on GitHub the forge's repository is Sonatype itself and unfiltered. Accepted with the filter,
  by the coordinator on 2026-11-12. A profile's activation takes one property only, so `build.yml` sets `MAVEN_ARGS`
  to `-P!standard,!forge,!upstream` on a tag and to `-U` elsewhere; a tag's run on GitHub proves that list. Measured: with it, a build from an empty local repository cannot resolve the
  snapshot parent, with `MAVEN_SNAPSHOTS_URL` set and without, and with both variables set; without it, it does in
  each case.
- **Nothing asked for again on a tag.** `-U` is in no command; `MAVEN_ARGS` carries it where it belongs, also into
  the `pinned-jdk` action.
- **A tag on a snapshot is refused.** "Which channel" refuses a `porelo.version` that names a snapshot, in the build
  job and in the release job. The tag's run on GitHub proves the refusal: a tag on a snapshot Porelo stops there.
  `check-releases` then refuses any snapshot left in the effective pom.
- **Secrets only where a tool needs them.** The channel is decided in a step that holds no secret, and the tooling
  is resolved in steps that hold only the token that reads the forge's snapshots, as every step that calls Maven
  does. The other steps that hold one run only what needs it: the acceptance legs and their clean-up the cloud's key
  and the provider's, publishing the repository's token.

## Accepted risk: a forge's snapshot can lose to the upstream's

A forge's own registry holds only what its organization publishes, so the `upstream` profile reads every other Porelo
snapshot from the repository `MAVEN_UPSTREAM_SNAPSHOTS_URL` names, anonymously: its id has no `<server>`, so the
forge's token goes to the forge's registry alone, which porelo-release's `check-upstream-snapshots` holds.

**The exposure:** for one snapshot version, Maven reads the metadata of every repository and takes the newest
timestamp. Where the forge and the upstream repository both hold the same snapshot version, the upstream one can win,
and a build is made against what the central forge published instead of what the organization's own forge did.

**Why it stays:** this repository builds against no snapshot it publishes itself, and the snapshots it takes from
upstream are published by the central forge's builds of the same repositories.

**What would change it:** a forge that publishes a Porelo snapshot this repository builds against, under a version
the central forge also publishes. Then the upstream profile names only what the forge does not hold, or the forge
mirrors upstream itself.

## Actions run from a commit, and Dependabot moves them

Every `uses:` names a full commit with its release beside it, `@<commit> # vX.Y.Z`. A tag is a name its
owner may point anywhere, and these jobs hold the publishing token, the machine credentials and a
token that merges pull requests. GitHub's own actions are held to the same rule: the argument does not
depend on who publishes the action.

**Dependabot keeps the pins current**, in every repository. A pin nobody moves rots, and a stale action with a known flaw is not safer than the current tag. Each
release arrives as a pull request with the new commit and its version, and nothing merges it
automatically: the review is what the pin buys.

**`porelo-release check-actions` fails the build on a step that names a tag, a branch, a bare hash or a
line of releases like `# v7`**, and says how to pin it, so a new workflow cannot bring a tag back. It is
Porelo's one check for this rule, run in the build job, and this repository keeps no second test for it.
A step of this repository and an image by digest pass. Measured against this repository's workflows,
with a tag, a `# v7`, a `setup-graalvm` at a commit and a Dependabot without `/.github/actions/*` each
put in: every one refused.

**Dependabot watches the local actions too, and waits three days.** `dependabot.yml` lists
`/.github/actions/*` beside `/`, because the pinned-JDK action pins its cache, and a Dependabot that
watches only the workflows never moves that pin. A release is taken after three days, as every other
pin here, and the week's moves come as one grouped pull request. `check-actions` fails when the local
actions are not watched.

**`mvnw` checks the Maven it downloads**: `distributionSha256Sum` in `.mvn/wrapper/maven-wrapper.properties`,
for 3.9.15 the digest Apache's own SHA-512 confirms. A wrong one stops the wrapper before Maven runs.

**Nothing else in these workflows is fetched by a name**: `curl` reads and writes only this product's
own Artifactory, through `artifactory.sh`. The setup actions download their tools themselves:

- **Publishing downloads no client.** `.github/scripts/artifactory.sh`, the agent adapters' copy of porelo's,
  speaks to Artifactory's REST interface with `curl`; the token reaches each call as its config on standard
  input, so neither `set -x` nor a process listing shows it and nothing is left on the runner's disk. The JFrog CLI
  and its setup action are gone. Each attempt is bounded by `--connect-timeout` and `--max-time`; no answer, an
  answer cut off midway, a 5xx, a 408 or a 429 is tried again by the pinned rule's pauses, or after the
  `Retry-After` Artifactory names, and any other refusal ends the step at once. A 404 is a refusal too, except
  where a read of an index takes it as "not there yet". A refusal prints Artifactory's status, the message of its error
  body and its `Retry-After` beside the step's own words, never the token. An upload cut off midway is finished
  by running it again, since each is a PUT to a fixed path.
- **GraalVM is the one Porelo pins, checked against its digest.** `setup-graalvm` with `'25'` resolves
  the newest 25.x at run time and checks nothing for community builds - and that JDK compiles the
  native binary this repository publishes. So every job uses `./.github/actions/pinned-jdk`: the
  runner's own Java 25 runs `porelo-machines jdk --github` once, which installs the GraalVM
  `porelo-machines` pins (`machines.graalvm.*`, moved by Porelo's Machines workflow under the same
  three-day rule), checks its digest before unpacking, and sets `JAVA_HOME`. The build and the
  acceptance machines use the same pin, by construction. `check-actions` refuses `setup-graalvm` and
  `setup-java` even at a pinned commit, because the commit fixes the action, not the JDK it fetches.
  Measured on the VM as a stand-in runner - an empty home, Temurin 25 in place of the runner's Java:
  GraalVM 25.0.2 installed and checked, and this repository's native build and packages made with it.

## What an update takes, and when

Porelo's release tool applies these rules, and its `upstream-version` refuses to run without a minimum age, which this pom sets to three days;
`UpdateRulesTest` fails when it sets another age or none.

**A release is taken once it is three days old, and still the newest**: `porelo.release.min-age` is
`3d`. A release withdrawn or patched within days never becomes a pull request, and the people who
install on the first day get the days to report what breaks. A younger release is not skipped for the
one before it: the job waits and says until when. A release whose date cannot be read is never old
enough.

**A pin move bumps the package's patch version**, `0.4.1-SNAPSHOT` to `0.4.2-SNAPSHOT`, so a package
version names what it installs and `apt` sees an upgrade.

**The verifying tier makes a real model call**, with its key in the workflow's secrets - intended, not
temporary. Published metadata proves the download is intact; only a real request proves the new
version still starts without a question, reads its credential variable, routes through the broker and
gets an answer.

**The CI machines are not kept current here.** GraalVM and the pre-pulled base images are Porelo's
machine tooling, under the same rule, once for every repository.

**The three-day rule answers this agent's cadence**: a release superseded within three days is never
opened as a pull request.

**What would change the answer:** a release that cannot wait three days. Dispatching the job with the
version named takes it at once - that is the way round the rule, not a change to it.

## A finished run's last message

An unattended run of 18.18.1 ends each message in a `message_end` record whose `message.content` is
a list of parts: `thinking`, `text` and `toolCall`. Read in a run recorded in a Porelo task on
2026-11-12, its first assistant message held a reasoning, a sentence and a tool call, its last a
reasoning and the reply; `turn_end` and `agent_end` repeat the messages under their own types. The
definition answers the text parts of the last assistant `message_end` that holds any, joined by a
newline, as Pi's does: a later message of a tool call alone leaves the reply before it standing. A
text part whose text is empty still counts and answers an empty text, which the declaration cannot
leave out; no such part was seen, though the recorded thinking parts were empty. A run without an
assistant reply answers nothing.

Not seen: a run stopped at a turn limit, an API error during a run, and a run with a sub-agent,
whose messages might stand in the same stream after the last reply.

**What would change it:** a release that moves the parts, or one of the runs not seen ending
otherwise than this says.

## An acceptance leg rides out Central's rate limit

**A leg failed on HTTP 429 from Maven Central** while its Cucumber half, run by Maven on the runner,
fetched the suite's dependencies. Three things answer it:

- **The build job resolves the suite** (`-Pacceptance`, Failsafe loaded, no test run) before it saves
  the Maven cache that both legs restore, so each artifact is fetched once per run, not once per leg.
- **A leg runs Maven without `-U`.** The build job of the same run asked for everything anew; a leg
  asking again would send the metadata of every version range the suite's dependencies declare, such
  as the range in a BouncyCastle pom, to Central once more.
- **A 429 is retried eight times**, `aether.connector.http.retryHandler.count=8` in `.mvn/jvm.config`.
  Measured on Maven 3.9.15 (resolver 1.9.27) against a stand-in repository answering 429: by default the
  resolver retries a 429 three times, waiting 5, 10 and 15 seconds, and fails on the fourth; a
  `Retry-After` of one second was waited instead; with the count at 8, read from `.mvn/jvm.config`,
  five 429s in a row passed after waits of 5 to 25 seconds. Computed from that 5-second step, eight
  retries wait up to 180 seconds for one request, and an artifact and its checksum are two requests.

**What it costs:** the count holds for every Maven call of the repository, local and CI, not only a
leg's. A request Central refuses for longer than three minutes still fails the build, now after a wait
instead of at once. How a long `Retry-After` is bounded was not measured.

## NullAway comes from `porelo-parent`

The compiler configuration that runs NullAway - Error Prone with only NullAway, `OnlyNullMarked`, the
two processor paths - is `porelo-parent`'s, managed for every Porelo repository, so this pom declares no
compiler plugin. Only the `default-compile` execution runs it: tests pass `null` on purpose, and Error
Prone never sees them.

What stays here is `.mvn/jvm.config`: Error Prone runs inside javac in Maven's own JVM, and from JDK 16
on that JVM refuses it the compiler's internals - measured on JDK 25, an `IllegalAccessError` on
`com.sun.tools.javac.api` before a single file is checked.

## The changelog is written by hand, and nothing enforces it

The changelog is written by hand in the same commit as the change, and no check requires it. A
check for a hand-kept file would have to be rebuilt as soon as Porelo's move to logchange - one YAML
file per change, and a generated `CHANGELOG.md` - reaches this repository. Requiring an entry comes
with Porelo's changelog check, proposed to logchange upstream, which keeps three lessons: a waiver answers for its
own commit only, documentation is not exempt, and a range that cannot be compared fails.

**What would change it:** Porelo's changelog check landing, or logchange being adopted here.

## Accepted risk: the release binary and its digest share one trust root

This package installs the Oh My Pi binary from that project's GitHub releases, pinned to a version
and checked against a SHA-256 recorded in `pom.xml`, one for each architecture. The digest that pin is compared with
comes from `SHA256SUMS.txt` **in the same release**.

That protects against a corrupted download, a mismatched pin and accidental drift. It does **not**
prove authenticity: anybody who can change both objects - a compromised release account or a
tampered release asset - passes every check this repository makes. The binary then runs in every
task image built with this adapter.

**Why it is accepted rather than fixed:** upstream publishes no signature or provenance
attestation that we could verify against, and both objects come from one authority. A check we
cannot perform cannot be written.

**What would change it:** upstream signing its releases, publishing build provenance, or GitHub
artifact attestations for the release assets. Upstream changes its release workflow often.

**What reduces it meanwhile:** the version is pinned rather than floating; the digest is checked
before installation in the image layer; the update job opens a pull request rather than publishing
by itself; and the release tool refuses a malformed or duplicated digest before writing it anywhere.

## Accepted risk: a task's subagent bound is the agent's own

`OmpConfigFile` writes `task.maxRecursionDepth: 0` at 0, which also refuses `agent()` in the eval tool. Above 0 it
writes `task.maxConcurrency` as the count and a depth of 1. `skills.enabled` is off at every number.

**The exposure:** the agent has a shell and can start another copy of the CLI, and it can read a skill's file as any
file. A model call from eval's `completion()`, `judge()` or `judge_batch()` is no subagent, and eval stays. At a
count of 1 omp queues the next subagent rather than refusing it. That they ran one after another was seen only in the
agent's report, and no scenario covers the count.

**Why it stays:** the container, not the CLI, is the boundary of a task, and a bound the agent cannot leave is Porelo's own to set, outside this repository.

**What would change it:** a scenario that sees the queue from outside the agent, or a bound Porelo enforces from
outside it.

## The MCP servers of a task are named in the agent's own file

Porelo hands the adapter the MCP servers a task may use, each with a name, the gateway's address and the task's own
token for it. The adapter writes them into `mcp.json` in Oh My Pi's agent directory, each with the address and the
token as an `Authorization` header. The address is the same for all; the token alone says which server is meant.
The server's real key never reaches the task. A file that names a server is readable by the agent alone, and a task
without servers gets exactly the files it got before.

A file of its own beside the settings and the models file, since that is where Oh My Pi looks for a person's
servers.

Measured on the pinned 19.8.6 with two servers at one address: it sent each server its own token, read both tool
lists and called a tool of each.

**A repository's own entry with the same name:** the repository's entry wins, so the task asks the address the
repository names, without the task's token. The server Porelo named is then missing from the task.

**The limit:** that server receives what the agent sends it, arguments included, and the call does not go through
the gateway. Whether its address is reachable at all is decided by the project's egress.

**What would change it:** a release that reads its servers from another place, or ranks the two entries otherwise.
