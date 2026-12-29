# Building

Nothing here needs a checkout of [Porelo](https://github.com/porelo-ai/porelo). This
repository compiles against the **published agent contract** - `porelo-agent-api`,
`porelo-contracts-base`, `porelo-wire` and `porelo-wire-adapter` - resolved from Maven, and that is the
property worth keeping: if a build here ever needs the Porelo sources, the split
has been undone without anyone deciding to undo it.

```
./mvnw -s settings.xml verify                     # unit tests
./mvnw -s settings.xml -Pnative,dist verify       # + the binary, the .deb and the .rpm
```

`-s settings.xml` is not optional while the contract is a snapshot: it declares the
repository the snapshot comes from. The native build needs GraalVM as `JAVA_HOME`.

What the second command leaves in `target/`:

```
porelo-agent-omp                              the adapter, 15 MB, run by Porelo on the host
porelo-agent-omp_0.5.5~snapshot.0_amd64.deb     6.2 MB
porelo-agent-omp-0.5.5~snapshot.0-1.x86_64.rpm  6.2 MB
```

**The packages are for the machine that builds them**: `amd64` and `x86_64` on x86-64, `arm64` and `aarch64` on
arm64, each with the download and digest of its own architecture; on any other the build fails. The Build makes both,
installs the arm64 ones beside Porelo's in its `arm64` job, and publishes the two together or neither. The acceptance
suites run on x86-64. The arm64 bill is published as `porelo-agent-omp-arm64.cdx.json`.

Both packages install the executable as `/usr/libexec/porelo/adapters/omp/adapter`;
Porelo finds it by its describe. An account-local copy at
`$XDG_DATA_HOME/porelo/adapters/omp/adapter` shadows the packaged one.

Measured on one machine: 2 s for the unit build, 25 s with the native image and
both packages. **No container runtime is needed to build this** — the tool is not
carried in the package, so there is no tree to assemble. That is the whole
difference from [porelo-pi](https://github.com/porelo-ai/porelo-pi), which takes
minutes and needs podman: Pi is 162 npm packages with no single URL to pin, while
Oh My Pi publishes one self-contained 200 MB binary per release with a
`SHA256SUMS.txt` beside it. Where a publisher offers a digest, the image build
fetches and checks it and the package stays small.

The trade that buys: a task image build for this agent needs network access to
`github.com`, where a Pi image build needs none.

**The package version is this agent's own**, not Porelo's and not Oh My Pi's. An
agent released against an unchanged CLI is still an upgrade, and a Porelo release
does not move it. A snapshot's `-SNAPSHOT` becomes `~snapshot.<run>`, the build's run
number (`agent.snapshot.run`, 0 in a local build), so every build of `main` is an upgrade.
`~` rather than `-` because dpkg and rpm sort `~` below everything; left as `-SNAPSHOT`
it would sort *above* the release and apt would refuse the upgrade.

The Oh My Pi version the image installs is carried in the package description
instead, so `dpkg -s porelo-agent-omp` and `rpm -qi` still answer it.

## Bumping the Oh My Pi version

`src/main/resources/agent/omp.yaml` pins one version, and one digest per package:

```yaml
install:
    version: "${agent.cli.version}"
    artifacts:
        - url: https://github.com/can1357/oh-my-pi/releases/download/v${agent.cli.version}/omp-${agent.cli.platform}
          sha256: "${agent.cli.sha256}"
          license: "MIT"
```

Maven fills in the build of the machine's architecture; `pom.xml` holds the digests of both.

**The version, both digests and the module's own version change in `pom.xml`, and none is typed.** Porelo's release
tool does it, resolved with the machine tooling:

```
./mvnw -s settings.xml -Pci-tools dependency:build-classpath -Dmdep.outputFile=target/cp.txt
java -cp "$(cat target/cp.txt)" org.fuin.porelo.release.Main update --pin omp <version>
```

It reads the `omp-linux-x64` and `omp-linux-arm64` lines of that release's own `SHA256SUMS.txt` - the glibc builds,
which are what a task image on `ubuntu:24.04` runs - and writes nothing when one is missing. The digests are the
publisher's, so they are verifiable rather than trusted. `--dry-run` says what it would do.

`OmpAgentTest` and `PinAgreementTest` fail if the URL and the version stop agreeing,
so the pair cannot drift silently; the digest itself is only checked where it is
used, at image-build time, where a mismatch fails the layer.

`porelo agents --supply-chain` reports what the installed adapter pins, so which
version ran is answered from the package rather than from a build log.

## Checking it

Three things, in the order they are worth running.

1. **`./mvnw -s settings.xml verify`** — the unit tests. They cover the shape of
   the command line, the definition, and the file the adapter writes into a
   container, including a token containing quotes and newlines.

2. **The `broker.feature` scenario** — a real task on an installed Porelo, with a
   deliberately fake OpenRouter key. It asserts everything around the credential:
   the file is in the container and `0600`, it carries a phantom token, the real
   key is in neither the environment nor the file, and the request reached the
   provider through the broker. The provider's 401 is what proves the chain ran:
   it is OpenRouter refusing a bad key, not the broker refusing the token.
   OpenRouter answers a bad bearer token with `401 Missing Authentication header`
   and no header at all with `No cookie auth credentials found`, so the first
   means the key was sent and refused.
   Needs no account; it uses a vault of its own and removes what it created.

3. **Porelo's own `buildtools/e2e-tier1.sh`**, pointed here:

   ```
   PORELO_E2E_AGENT=omp PORELO_E2E_AGENT_MODULE=<path to this checkout> \
       buildtools/e2e-tier1.sh
   ```

   It expects a Porelo build tree - `app/target/porelo` and
   `<module>/target/porelo-agent-omp` relative to its own parent directory - so a
   directory with those two paths and the installed binaries copied into them is
   enough to run it against packages rather than a checkout.

   It covers what (2) does not: that the CLI reaches the image at the pinned
   version, that the firewall is applied at create time, and **domain coverage** -
   which names omp resolves that its definition does not declare. That check is
   why `registry.npmjs.org` is in `refused_domains`; nothing else found it.

   Its `credential exchange` check cannot pass for this agent. It looks for a
   socket or base-URL variable in the container, and an agent pointed at a broker
   by a file has neither; `porelo-agent-pi` fails it identically.

That a **valid** key gets an answer is what the `@credential` scenarios below check,
and only they: `credential.feature` runs a task with a real OpenRouter key, attended
and headless, and waits for the model to answer through the broker. They need an
OpenRouter account.

## The changelog

`CHANGELOG.md`, in [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) format.
**One sentence per change** - it is a compressed summary of the commits it covers, and
`git log` is where anyone who wants the reasoning goes.

A version bump is not written by hand: the `update` of Porelo's release tool writes its own line and replaces
the one it wrote last time. Everything else is by hand, and nothing checks for
it; requiring one is Porelo's changelog check - see [`doc/decisions.md`](doc/decisions.md).

## Following Oh My Pi without watching it

`.github/workflows/update.yml` runs once a week, on Wednesday at 05:17 UTC. It asks GitHub for the newest
release and, once that is three days old (`porelo.release.min-age`) and not what this module pins,
does what a person would: the release tool's
`update`, rebuild, and prove the result on a real Ubuntu machine and a real Fedora one **before anything
is published**.

**There is no stable channel here.** Claude Code publishes `stable` beside `latest`, so that
pipeline can follow somebody else's judgement about what is ready. Upstream's newest release is
all this one has, which puts the whole weight on the verification below.

**The point is the stopping.** The run refuses to publish when an acceptance suite failed, when
a third-party component is new or a license changed, or when the upstream **major** version
moved. Whatever the outcome it opens a pull request; merging is what publishes.

An update merges itself once it is green. The run opens its request with a one-hour token of the GitHub App
`porelo-update`, so the request's Build runs, and sets it to merge; GitHub squashes it onto `main` when the
checks *Build and unit tests* and *Build and unit tests on arm64* are green, and the push that makes publishes Oh My Pi. A red request stays open,
and one the run stopped is never set to merge: its text says why. A request left behind by another push waits;
the next run on the same version opens a fresh one, while a newer version gets a request of its own and leaves
the older one open.

**The pinned Ubuntu packages move the same way, once a day.** `packages.yml` resolves
`packages/ubuntu-24.04.list` and, on an arm64 runner, `packages/ubuntu-24.04-arm64.list` anew from the root
packages in the `.roots` file beside each and opens a request only for a list that installs in a fresh container. It and `package-list.sh` are copies of porelo-buildtools'
master, changed there first; `check-shared` refuses a copy that differs. Merging a package request starts no
Build on `main` and publishes nothing.

Switched on in this order:

1. The GitHub App `porelo-update` is installed on this repository, and the organization secrets
   `PORELO_UPDATE_APP_ID` and `PORELO_UPDATE_APP_PRIVATE_KEY` are available to it. Without them both jobs stop
   red.
2. *Settings > General*: auto-merge and squash merging are allowed.
3. A ruleset on `main` requires the status checks *Build and unit tests* and *Build and unit tests on arm64* and
   branches to be up to date, with squash as the only merge method, no required review and a bypass for whoever pushes to `main` directly, not
   for the app. Without that rule the package job stops red, and so does an update that would merge itself;
   the request stays open. Both ask only whether some check is required:
   with the arm64 one missing from the rule, a request whose arm64 job is red merges, and `main` publishes
   neither architecture. A request the Build ignores, of documents or of `.github/` alone, never gets that
   check and is merged by somebody with the bypass. A ruleset of the organization that asks for a review
   exempts the app.
4. *Propose the pinned Ubuntu packages* is dispatched once, and its request is watched until it has merged
   itself.
5. The repository variable `PORELO_UPDATE_AUTO_MERGE` is `true`. Until then an agent update waits for a person
   to merge it, and the run says so.

**A fact newly recorded in the bill stops the next update once.** The published bill does not carry
it, so the comparison sees it change from nothing - a license field appearing reads as *relicensed*.
That is expected, and it is cleared by publishing a bill that carries the fact, not by approving the
update.

`PinAgreementTest` fails the unit tests when the filtered definition's version, the pom and
the download URL disagree. The license in `omp.yaml` is not moved by an update: `check-pin` compares it with
GitHub's license API at the release's tag, and an update stops until a person has written the new one. It lands in the
bill. The digest and the license need the
network, so the release tool's `check-pin` still checks both on every push, against the
`SHA256SUMS.txt` and the license upstream publishes.

## Publishing

Where `PORELO_PUBLISH` is `true`, a push to `main` uploads the four packages, two for each
architecture, to Artifactory once both builds are green, into the **same repositories Porelo itself publishes to** - `porelo-dist-deb` and `porelo-dist-rpm`. They belong
together: this package declares `Depends: porelo`, so split across repositories an
operator would have to configure both for the dependency to resolve.

A pull request builds and packages but publishes nothing.

Three repository settings are needed, the same ones Porelo uses: the variable
`PORELO_PUBLISH`, `true` to publish and `false` to build without publishing (anything else
fails the build), the variable `JF_URL` (the platform url, **without** `/artifactory`) and
the secret `JF_ACCESS_TOKEN`. The
token needs Read, Deploy/Cache, **Annotate** and **Delete** on both repositories -
Annotate because the Debian index is driven by properties, Delete because the bill's
file names, `porelo-agent-omp.cdx.json` and `porelo-agent-omp-arm64.cdx.json`, are stable and every build
overwrites them.

Uploading is not the same as being installable: indexing is asynchronous, and a
package with missing or wrong properties is stored happily and never listed. The
workflow polls the Debian index of each architecture for the exact file it uploaded, so its version, afterwards
and fails the run if it never appears: the package's name alone is there after the first
publish.

**A release whose upload broke off is finished by *Re-run failed jobs* of its own run on GitHub**, which GitHub allows
for 30 days and only while it keeps that run's artifacts. The job asks for each package whether the channel holds it, and uploads only those it
lacks, with the bytes that run built. *Re-run all jobs* builds other bytes: a release that is published in part then
refuses them, since a published package is never replaced. A release that is published whole is refused too.

## Acceptance, as a person at a terminal

`src/acceptance` holds Cucumber scenarios that drive a real machine over ssh - a pty for what a
person sees, no pty for what a script gets - through Porelo's published acceptance kit. They are
off unless a host is named, so an ordinary build neither resolves the kit nor compiles them:

```
./mvnw -s settings.xml verify \
    -Dporelo.acceptance.host=<machine with porelo and this agent's package installed> \
    -Dporelo.acceptance.user=acceptance \
    -Dporelo.acceptance.key=<a private key in your SSH folder>
```

The report lands in `target/acceptance.html`. The scenarios tagged `@credential` need
`PORELO_E2E_OPENROUTER_API_KEY` and `PORELO_E2E_MODEL` in the environment of the machine running the
suite - typed into the vault at a terminal, never on a command line - and are **skipped**, not
passed, without them. There is no glue class here: every step is the kit's, which is what keeps
this repository free of test code that knows about ssh.

**A scenario's vault passphrase must be a string no terminal prints.** Each scenario that needs a
vault brings its own - a temporary file and a passphrase the scenario states - and the kit then checks
the passphrase never appears on screen. The rented machine's account is named `acceptance`, and
Ubuntu 26.04's shell integration prints `user=acceptance` in its escape sequences, so a passphrase of
`acceptance` reads as echoed and fails the scenario - on the rented machines only, where the account
has that name.

In CI the same suite runs from the runner against the rented machine on every push to `main`, unless a
run of this repository proved the same tree within a day; then the Build takes those legs instead.
A run that produces no scenarios fails rather than passing quietly.
