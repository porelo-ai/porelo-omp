package org.fuin.porelo.agent.impl.omp;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Objects;
import org.fuin.porelo.agent.api.Agent;
import org.fuin.porelo.agent.api.AgentGrant;
import org.fuin.porelo.agent.api.AgentRegistry;
import org.fuin.porelo.agent.api.RunRequest;
import org.fuin.porelo.agent.support.PiFamilyJsonFormatter;
import org.junit.jupiter.api.Test;

/** Tests for the Oh My Pi agent module. */
class OmpAgentTest {

    private final Agent agent = new OmpAgent();

    @Test
    void declaresWhatItShowsOnceAtWork() {

        // The kit's check waits for this text and types nothing; a dialog before the prompt hides
        // it.
        assertThat(agent.definition().ready()).isNotNull();
        assertThat(agent.definition().ready().text()).isEqualTo("📁 /workspace");
    }

    @Test
    void grantsGitHubCopilotOnGitHubComThroughTheAppOmpSignsInWithThere() {

        // Without it 'porelo vault authorize github-copilot' refuses Oh My Pi as an agent that
        // signs
        // in nowhere, so a Copilot task cannot be given its credential at all.
        final AgentGrant grant =
                Objects.requireNonNull(
                        agent.definition().grantFor("github-copilot"),
                        "the GitHub Copilot grant omp.yaml declares");
        for (final String host : new String[] {"github.com", "www.github.com", "api.github.com"}) {
            assertThat(grant.clientIdFor(host))
                    .as("the client id Oh My Pi signs in with on %s", host)
                    .isEqualTo("Ov23li8tweQw6odWQebz");
        }
        // Oh My Pi uses another app on an Enterprise host; granting the OpenCode one there would
        // hand a token to an app that instance does not know.
        assertThat(grant.clientIdFor("company.ghe.com"))
                .as("the client id offered for a GitHub Enterprise host")
                .isNull();
    }

    @Test
    void declaresWhereOhMyPiKeepsItsFilesAndFindsThem() throws java.io.IOException {

        // Prevents the question never being asked: Porelo asks no agent that declares no directory.
        assertThat(agent.definition().configDirectory())
                .as("the directory Porelo passes to the findings")
                .isEqualTo("~/.omp/agent");
        assertThat(new OmpAgent().finder())
                .as("the finder that answers instead of the agent API's default")
                .isInstanceOf(OmpFindings.class);
    }

    @Test
    void namesNoLoginOfItsOwnThoughItNamesWhereItKeepsItsFiles() {

        // Prevents 'vault login' starting a container that leaves nothing Porelo can collect.
        assertThat(agent.definition().loginArguments())
                .as("a login section holding only its flow and grants")
                .isNull();
    }

    @Test
    void isDiscoveredThroughTheServiceLoader() {

        // Nothing names OmpAgent for this to work: it is found through META-INF/services, which
        // is what lets Porelo stay ignorant of it.
        final AgentRegistry registry = AgentRegistry.discover();

        assertThat(registry.names()).contains("omp");
        assertThat(registry.require("omp").definition().binary()).isEqualTo("omp");
    }

    @Test
    void readsItsOwnDefinition() {

        assertThat(agent.definition().label()).isEqualTo("Oh My Pi");
        assertThat(agent.definition().gitIdentity().email()).isEqualTo("noreply@omp.sh");
    }

    @Test
    void isNotTheOtherPi() {

        // The whole reason this repository exists. porelo-pi adapts earendil-works/pi, invoked as
        // 'pi'; this adapts can1357/oh-my-pi, invoked as 'omp'. Nothing about either may drift
        // into the other's names.
        assertThat(agent.definition().name()).isEqualTo("omp");
        assertThat(agent.definition().binary()).isEqualTo("omp");
        assertThat(agent.definition().artifacts())
                .allSatisfy(artifact -> assertThat(artifact.url()).contains("can1357/oh-my-pi"));
    }

    @Test
    void needsNoDomainOfItsOwn() {

        // Measured on three runs against a stub resolver: everything it asks for beyond the
        // provider is refused and the run still completes, so nothing belongs in the allowance.
        assertThat(agent.definition().allowedDomains()).isEmpty();
        assertThat(agent.definition().refusedDomains()).contains("catalog.stencil.so");
    }

    @Test
    void declaresHowItMustBePointedAtAProvider() {

        assertThat(agent.definition().provider()).isNotNull();
        // 'native': it speaks whichever dialect its provider does, rather than one fixed format.
        assertThat(agent.definition().provider().dialect()).isEqualTo("native");
        assertThat(agent.definition().provider().defaultProvider()).isEqualTo("openrouter");
        // A URL, because a base URL in a file is the only way omp can be redirected at all.
        assertThat(agent.definition().provider().endpoint().name()).isEqualTo("URL");
    }

    @Test
    void buildsAHeadlessCommandWithThePromptLast() {

        // The prompt is positional, so it has to come after the flags rather than behind one.
        assertThat(
                        agent.headlessCommand(
                                new RunRequest(
                                        "fix the bug", "z-ai/glm-4.6", null, null, false, true)))
                .containsExactly(
                        "omp",
                        "--auto-approve",
                        "--model",
                        "z-ai/glm-4.6",
                        "--print",
                        "--mode",
                        "json",
                        "fix the bug");
    }

    @Test
    void resumesWithTheFlagOmpItselfUses() {

        // '--resume', which 'omp --help' names; 18.4.1 has no '--session' and refuses it as
        // unknown.
        assertThat(
                        agent.headlessCommand(
                                new RunRequest("carry on", null, null, "01a07a41", false, false)))
                .containsExactly("omp", "--auto-approve", "--resume", "01a07a41", "carry on");
    }

    @Test
    void installsAPinnedAndVerifiedBinary() {

        // Not 'curl | bash'. Upstream publishes SHA256SUMS.txt beside each release, so the digest
        // here is the publisher's rather than one computed from whatever was served today.
        final var definition = agent.definition();

        // Not the version itself: a literal here made every automated bump fail.
        assertThat(definition.version()).matches("[0-9]+\\.[0-9]+\\.[0-9]+");
        assertThat(definition.artifacts())
                .singleElement()
                .satisfies(
                        artifact -> {
                            assertThat(artifact.url())
                                    .contains("/releases/download/v" + definition.version() + "/");
                            // The glibc builds; PinAgreementTest holds which of them.
                            assertThat(artifact.url()).containsPattern("/omp-linux-(x64|arm64)$");
                            assertThat(artifact.sha256()).matches("[a-f0-9]{64}");
                            assertThat(artifact.unverified()).isFalse();
                            // Root's, so the agent in a task cannot replace what the next start
                            // runs, and `omp update` fails to write over it.
                            assertThat(artifact.rootOwned())
                                    .as("the binary is installed by root")
                                    .isTrue();
                            assertThat(artifact.target())
                                    .as("root's directory on the task's path")
                                    .isEqualTo("/usr/local/bin/omp");
                        });
        assertThat(definition.unverifiedArtifacts()).isEmpty();
    }

    @Test
    void contributesAnImageLayerThatChecksBeforeItInstalls() {

        final List<String> lines = agent.imageLayer().asRoot();

        assertThat(agent.imageLayer().isEmpty()).isFalse();

        final int check = indexOf(lines, "sha256sum -c -");
        final int install = indexOf(lines, "install -D");
        assertThat(check).isNotNegative();
        assertThat(install).isGreaterThan(check);
        assertThat(lines.get(install))
                .as("root installs the binary on the task's path")
                .contains("install -D -m 0755 ")
                .endsWith(" /usr/local/bin/omp; \\");
    }

    @Test
    void writesNothingTheAgentStartsAsTheAgent() {

        // What the agent's user writes, the agent in a task can write again.
        assertThat(agent.imageLayer().asAgent())
                .as("no fetch or install as the agent")
                .noneMatch(line -> line.contains("curl ") || line.contains("install -D"))
                .noneMatch(line -> line.contains("/usr/local/bin/"));
    }

    @Test
    void rendersItsLogWithItsOwnFormatter() {

        // Without the override a task's log is the raw event stream; agent_end is a line only omp's
        // formatter turns into an ending.
        assertThat(
                        agent.logFormatter()
                                .format(
                                        "{\"type\":\"agent_end\",\"messages\":[{\"role\":\"assistant\",\"content\":[],\"stopReason\":\"stop\"}]}"))
                .isEqualTo("-- done, 1 turn");
    }

    @Test
    void silencesTheCostEventsOnlyOmpSends() {

        // The family's formatter tests live with it in the agent support library; what is omp's own
        // is
        // the event it adds to the silent ones. One that carries an error field would show
        // otherwise.
        final String cost = "{\"type\":\"advisor_cost_changed\",\"error\":\"marker\"}";
        assertThat(new PiFamilyJsonFormatter().format(cost))
                .as("the family's formatter alone shows it")
                .isNotNull();
        assertThat(agent.logFormatter().format(cost)).as("omp's formatter leaves it out").isNull();
    }

    private static int indexOf(List<String> lines, String text) {
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).contains(text)) {
                return i;
            }
        }
        return -1;
    }

    @Test
    void isToldWhatPoreloPutsInItsTaskThroughItsSystemPrompt() {

        // Porelo puts these behind the sandboxed arguments in every task Porelo makes, {file}
        // standing for the
        // path of its guide to the task; the CLI reads the file, so the text never rides on the
        // command line.
        assertThat(agent.definition().instructionArguments())
                .containsExactly("--append-system-prompt", "{file}");
    }

    @Test
    void saysWhenItIsAtRestAsMeasuredAtATerminal() {

        // Porelo types its wake line only where this matches the last lines of the screen. The
        // screens are cut from ones measured on the VM: after an answer, and during a 'sleep 90'
        // tool call.
        final var atRest = agent.definition().atRest();
        assertThat(atRest).isNotNull();
        assertThat(atRest.shows()).containsExactly("π > ", "📁 /workspace");
        assertThat(atRest.lacks()).containsExactly("╭─ Ask ─");
        assertThat(
                        atRest.matches(
                                "Reply with Single Word PONG\nπ > ◉ GLM 5.3 Flash > 📁 /workspace > ⑂ master > $0.00 ▶─0.8%─"))
                .isTrue();
        // A start tip that stays on the screen does not hide that it rests.
        assertThat(
                        atRest.matches(
                                "Tip: `omp cleanse` hunts project diagnostics and fixes them with parallel subagents — ⎋ cancels\n"
                                        + "π > ◉ GLM 5.3 Flash > 📁 /workspace > ⑂ master > $0.00 ▶─0.8%─"))
                .isTrue();
        assertThat(
                        atRest.matches(
                                "  ⎋ Sleeping for 90 seconds as requested\n⠋ 59s > ◉ GLM 5.3 Flash > 📁 /workspace > ⑂ master"))
                .isFalse();
        // A question open: Enter would answer it, so never at rest.
        assertThat(
                        atRest.matches(
                                "╭─ Ask ─────╮\n│ Which color do you prefer? │\n╰────────────╯\nπ > ◉ GLM 5.3 Flash > 📁 /workspace > ⑂ master"))
                .isFalse();
    }

    @Test
    void declaresThatItHoldsATaskToACountOfSubagents() {

        assertThat(new OmpAgent().definition().subagents())
                .isEqualTo(org.fuin.porelo.agent.api.SubagentLimit.COUNT);
    }
}
