package org.fuin.porelo.agent.impl.omp;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.yaml.snakeyaml.Yaml;

/**
 * The weekly update job's gates, read from {@code update.yml} as the runner reads them: a step's
 * {@code if:} decides whether it runs, and its script what it tells the rest of the run.
 *
 * <p>A gate writes STOP rather than failing, so the first gate that stopped is what the request and
 * the red end name; a later step that runs regardless would overwrite it.
 */
class UpdateJobTest {

    private static final Path WORKFLOW = Path.of(".github/workflows/update.yml");

    private static final String JOB = "update";

    private static final String MAJOR = "The major version moved";

    private static final String TREE = "Name the tree this run verifies";

    private static final String TREE_ARTIFACT = "porelo-verified-tree-";

    /** One term of an {@code if:}: {@code steps.<id>.outputs.<name> ==|!= '<value>'}. */
    private static final Pattern OUTPUT =
            Pattern.compile("steps\\.([\\w-]+)\\.outputs\\.([\\w-]+) *(==|!=) *'([^']*)'");

    @Test
    void theMajorVersionStepLeavesAnEarlierStopAsItWas(@TempDir final Path dir) throws Exception {
        final Map<String, Object> step = step(MAJOR);
        final Map<String, String> outputs = Map.of("plan.proceed", "yes", "detect.major", "moved");
        final String first = "the unit suite failed";
        final Path env = dir.resolve("env");
        Files.writeString(env, "STOP=" + first + "\n");

        if (runs(step, outputs, Map.of("STOP", first))) {
            final Result run =
                    run(
                            dir,
                            (String) step.get("run"),
                            Map.of(
                                    "GITHUB_ENV",
                                    env.toString(),
                                    "WAS",
                                    "1.0.0",
                                    "TARGET",
                                    "2.0.0"));
            assertThat(run.exit()).as("exit of the step:%n%s", run.output()).isZero();
        }

        assertThat(lastStop(Files.readString(env)))
                .as("the STOP the rest of the run reads after %s", MAJOR)
                .isEqualTo(first);
        assertThat(runs(step, outputs, Map.of("STOP", first)))
                .as("whether %s runs after an earlier gate stopped", MAJOR)
                .isFalse();
    }

    @Test
    void theMajorVersionStepStillStopsAMajorReleaseThatPassedEveryGate(@TempDir final Path dir)
            throws Exception {
        final Map<String, Object> step = step(MAJOR);
        final Path env = dir.resolve("env");
        Files.writeString(env, "");

        assertThat(runs(step, Map.of("plan.proceed", "yes", "detect.major", "moved"), Map.of()))
                .as("whether %s runs for a major release no gate stopped", MAJOR)
                .isTrue();
        final Result run =
                run(
                        dir,
                        (String) step.get("run"),
                        Map.of("GITHUB_ENV", env.toString(), "WAS", "1.0.0", "TARGET", "2.0.0"));

        assertThat(run.exit()).as("exit of the step:%n%s", run.output()).isZero();
        assertThat(lastStop(Files.readString(env))).isEqualTo("the upstream major version moved");
    }

    @Test
    void noStepNamesTheVerifiedTreeBeforeBothLegsPassed() throws IOException {
        final List<Map<String, Object>> steps = steps();
        final int lastLeg =
                Math.max(index(steps, "Acceptance - ubuntu"), index(steps, "Acceptance - fedora"));
        assertThat(lastLeg).as("the acceptance legs of the update job").isNotNegative();

        for (int i = 0; i < steps.size(); i++) {
            final Map<String, Object> step = steps.get(i);
            final boolean names =
                    TREE.equals(step.get("name"))
                            || String.valueOf(step.get("with")).contains(TREE_ARTIFACT);
            if (names) {
                assertThat(i)
                        .as("the position of step %d (%s), which names the verified tree", i, step)
                        .isGreaterThan(lastLeg);
            }
        }
        assertThat(index(steps, TREE)).as("the step %s", TREE).isNotNegative();
    }

    @Test
    void aWeekThatPinsNothingStillChecksThePinnedDigest() throws IOException {
        final List<Map<String, String>> weeks =
                List.of(
                        Map.of(), // nothing newer, or newer but too young
                        Map.of("STOP", "upstream points at 1.0.0, older than the pinned 2.0.0"));
        for (final Map<String, String> env : weeks) {
            final List<String> ran = new ArrayList<>();
            for (final Map<String, Object> step : steps()) {
                if (step.get("run") instanceof String script
                        && runs(step, Map.of("plan.proceed", "no"), env)) {
                    ran.add(script);
                }
            }
            assertThat(ran)
                    .as("the scripts a run that pins nothing runs, with %s", env)
                    .anyMatch(script -> script.contains("mvnw") && script.contains(" test"))
                    .anyMatch(
                            script ->
                                    script.contains("org.fuin.porelo.release.Main check-pin")
                                            && !script.contains("STOP="));
        }
    }

    @Test
    void aGatesStopInAJobThatSucceededOpensNoGreenRequest(@TempDir final Path dir)
            throws Exception {
        final Path work = repository(dir);
        final Path bin = gh(dir);
        final Path body = dir.resolve("body.md");
        final Map<String, String> env = new LinkedHashMap<>();
        env.put("PATH", bin + ":" + System.getenv().getOrDefault("PATH", "/usr/bin:/bin"));
        env.put("GH_TOKEN", "marker-token");
        env.put("TARGET", "2.0.0");
        env.put("WAS", "1.0.0");
        env.put("JOB_STATUS", "success");
        env.put("STOP", "the pinned version and digest disagree");
        env.put("RUNNER_TEMP", dir.toString());
        env.put("GITHUB_OUTPUT", dir.resolve("output").toString());
        env.put("GITHUB_REPOSITORY", "owner/repo");
        env.put("GITHUB_SHA", "0000000");
        env.put("GITHUB_RUN_NUMBER", "1");
        env.put("GH_BODY_COPY", body.toString());

        final Result run = run(work, script("Open the pull request"), env);

        assertThat(run.exit()).as("exit of the request step:%n%s", run.output()).isZero();
        assertThat(Files.readString(body))
                .as("the request's body")
                .contains("This is not ready to publish: the pinned version and digest disagree")
                .doesNotContain("Green");
    }

    @Test
    void aGatesStopInAJobThatSucceededMergesNothing(@TempDir final Path dir) throws Exception {
        final Path bin = gh(dir);
        final Map<String, String> env = merge(bin);
        env.put("STOP", "acceptance failed on fedora");

        final Result run = run(dir, script("Merge, or say why not"), env);

        assertThat(run.exit()).as("exit of the merge step:%n%s", run.output()).isZero();
        assertThat(run.output()).contains("Not merging: acceptance failed on fedora.");
        assertThat(calls(dir)).as("what the merge step asked gh").doesNotContain("pr merge");
    }

    @Test
    void autoMergeWithoutItsTokenFailsAndMergesNothing(@TempDir final Path dir) throws Exception {
        final Path bin = gh(dir);
        final Map<String, String> env = merge(bin);
        env.put("HAVE_TOKEN", "false");

        final Result run = run(dir, script("Merge, or say why not"), env);

        assertThat(run.exit()).as("exit of the merge step:%n%s", run.output()).isNotZero();
        assertThat(run.output()).contains("PORELO_UPDATE_TOKEN is not set");
        assertThat(calls(dir)).as("what the merge step asked gh").doesNotContain("pr merge");
    }

    private static Map<String, String> merge(final Path bin) {
        final Map<String, String> env = new LinkedHashMap<>();
        env.put("PATH", bin + ":" + System.getenv().getOrDefault("PATH", "/usr/bin:/bin"));
        env.put("GH_TOKEN", "marker-token");
        env.put("AUTO", "true");
        env.put("HAVE_TOKEN", "true");
        env.put("TARGET", "2.0.0");
        env.put("JOB_STATUS", "success");
        return env;
    }

    /** A stand-in {@code gh} that records its arguments and keeps a copy of any body file. */
    private static Path gh(final Path dir) throws IOException {
        final Path bin = Files.createDirectories(dir.resolve("bin"));
        final Path gh = bin.resolve("gh");
        Files.writeString(
                gh,
                """
                #!/bin/bash
                echo "$*" >> "$(dirname "$0")/../gh-calls"
                prev=""
                for a in "$@"; do
                    if [ "$prev" = "--body-file" ] && [ -n "${GH_BODY_COPY:-}" ]; then cp "$a" "$GH_BODY_COPY"; fi
                    prev="$a"
                done
                exit 0
                """);
        Files.setPosixFilePermissions(gh, PosixFilePermissions.fromString("rwx------"));
        return bin;
    }

    private static String calls(final Path dir) throws IOException {
        final Path calls = dir.resolve("gh-calls");
        return Files.exists(calls) ? Files.readString(calls) : "";
    }

    /** A clone with one unstaged change and a bare origin it can push to. */
    private static Path repository(final Path dir) throws Exception {
        final Path origin = dir.resolve("origin.git");
        final Path work = dir.resolve("work");
        git(dir, "init", "-q", "--bare", "-b", "main", origin.toString());
        git(dir, "init", "-q", "-b", "main", work.toString());
        Files.writeString(work.resolve("pom.xml"), "<version>1.0.0</version>\n");
        git(work, "add", "pom.xml");
        git(
                work,
                "-c",
                "user.name=t",
                "-c",
                "user.email=t@example.org",
                "-c",
                "commit.gpgsign=false",
                "commit",
                "-q",
                "-m",
                "base");
        git(work, "remote", "add", "origin", origin.toString());
        git(work, "push", "-q", "origin", "main");
        git(work, "config", "commit.gpgsign", "false");
        Files.writeString(work.resolve("pom.xml"), "<version>2.0.0</version>\n");
        return work;
    }

    private static void git(final Path dir, final String... args) throws Exception {
        final List<String> command = new ArrayList<>(List.of("git"));
        command.addAll(List.of(args));
        final ProcessBuilder builder =
                new ProcessBuilder(command).directory(dir.toFile()).redirectErrorStream(true);
        isolate(builder, dir);
        final Process process = builder.start();
        final String output =
                new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(process.waitFor()).as("git %s:%n%s", String.join(" ", args), output).isZero();
    }

    /**
     * Leaves nothing of the parent's environment but PATH, so neither a STOP nor a git setting of
     * whoever runs the tests reaches a step: the runner starts each step as fresh.
     */
    private static void isolate(final ProcessBuilder builder, final Path home) {
        builder.environment().clear();
        builder.environment().put("PATH", System.getenv().getOrDefault("PATH", "/usr/bin:/bin"));
        builder.environment().put("HOME", home.toString());
        builder.environment().put("TMPDIR", System.getProperty("java.io.tmpdir"));
        builder.environment().put("LC_ALL", "C");
        builder.environment().put("GIT_CONFIG_GLOBAL", "/dev/null");
        builder.environment().put("GIT_CONFIG_NOSYSTEM", "1");
    }

    /**
     * Whether the runner runs the step: its {@code if:} read term by term, each joined by {@code
     * &&}. A term this reader does not know fails the test rather than guess.
     */
    private static boolean runs(
            final Map<String, Object> step,
            final Map<String, String> outputs,
            final Map<String, String> env) {
        final Object condition = step.get("if");
        if (condition == null) {
            // success(): a gate writes STOP instead of failing, so every step before it succeeded.
            return true;
        }
        for (final String raw : String.valueOf(condition).split("&&")) {
            final String term = raw.strip();
            final boolean holds;
            if (term.equals("always()")) {
                holds = true;
            } else if (term.equals("!env.STOP")) {
                holds = !env.containsKey("STOP");
            } else if (term.equals("env.STOP")) {
                holds = env.containsKey("STOP");
            } else if (term.matches("steps\\.[\\w-]+\\.outputs\\.[\\w-]+")) {
                holds =
                        !outputs.getOrDefault(
                                        term.substring("steps.".length()).replace(".outputs.", "."),
                                        "")
                                .isEmpty();
            } else {
                final Matcher matcher = OUTPUT.matcher(term);
                assertThat(matcher.matches())
                        .as("a term of %s's if: this test can read: %s", step.get("name"), term)
                        .isTrue();
                final String value =
                        outputs.getOrDefault(matcher.group(1) + "." + matcher.group(2), "");
                holds = "==".equals(matcher.group(3)) == value.equals(matcher.group(4));
            }
            if (!holds) {
                return false;
            }
        }
        return true;
    }

    private static String lastStop(final String env) {
        String last = "";
        for (final String line : env.split("\n")) {
            if (line.startsWith("STOP=")) {
                last = line.substring("STOP=".length());
            }
        }
        return last;
    }

    private static int index(final List<Map<String, Object>> steps, final String name) {
        for (int i = 0; i < steps.size(); i++) {
            if (name.equals(steps.get(i).get("name"))) {
                return i;
            }
        }
        return -1;
    }

    private static Map<String, Object> step(final String name) throws IOException {
        final List<Map<String, Object>> found = new ArrayList<>();
        for (final Map<String, Object> step : steps()) {
            if (name.equals(step.get("name"))) {
                found.add(step);
            }
        }
        assertThat(found).as("the steps named %s in the update job", name).hasSize(1);
        return found.get(0);
    }

    private static String script(final String name) throws IOException {
        return (String) step(name).get("run");
    }

    /** The update job's steps, in the file's order. */
    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> steps() throws IOException {
        final Map<String, Object> root;
        try (Reader reader = Files.newBufferedReader(WORKFLOW)) {
            root = new Yaml().load(reader);
        }
        final Map<String, Object> jobs = (Map<String, Object>) root.get("jobs");
        final Map<String, Object> job = (Map<String, Object>) jobs.get(JOB);
        assertThat(job).as("the job %s in %s", JOB, WORKFLOW).isNotNull();
        return (List<Map<String, Object>>) job.get("steps");
    }

    private record Result(int exit, String output) {}

    private static Result run(final Path dir, final String script, final Map<String, String> env)
            throws Exception {
        final ProcessBuilder builder =
                new ProcessBuilder("bash", "--noprofile", "--norc", "-e", "-c", script)
                        .directory(dir.toFile())
                        .redirectErrorStream(true);
        isolate(builder, dir);
        builder.environment().putAll(env);
        final Process process = builder.start();
        final String output =
                new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(process.waitFor(60, TimeUnit.SECONDS)).as("the step ended").isTrue();
        return new Result(process.exitValue(), output);
    }
}
