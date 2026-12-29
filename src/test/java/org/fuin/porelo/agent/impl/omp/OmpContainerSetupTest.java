package org.fuin.porelo.agent.impl.omp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.fuin.porelo.agent.api.AgentException;
import org.fuin.porelo.agent.api.ContainerFile;
import org.fuin.porelo.agent.api.McpServer;
import org.fuin.porelo.agent.api.SetupContext;
import org.fuin.porelo.contracts.base.Json;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/** Tests for {@link OmpContainerSetup}. */
class OmpContainerSetupTest {

    private static final String TOKEN = "porelo_pt_example";

    private List<ContainerFile> files(String endpoint) {
        return new OmpContainerSetup()
                .files(new SetupContext(TOKEN, "api-key", "/workspace", endpoint, "openrouter"));
    }

    private static List<String> paths(List<ContainerFile> files) {
        return files.stream().map(ContainerFile::path).toList();
    }

    private static ContainerFile named(List<ContainerFile> files, String path) {
        return files.stream().filter(f -> f.path().equals(path)).findFirst().orElseThrow();
    }

    private ContainerFile models(String endpoint) {
        return named(files(endpoint), OmpModelsFile.PATH);
    }

    @Test
    void writesTheModelsFileOmpReadsAtStartUp() {

        // ~/.omp/agent, not ~/.pi/agent: the fork moved its configuration directory, and the two
        // are installed side by side.
        assertThat(paths(files("http://127.0.0.1:9419/api/v1")))
                .containsExactlyInAnyOrder(
                        "/home/agent/.omp/agent/models.yml",
                        "/home/agent/.omp/agent/config.yml",
                        OmpWake.COMMAND,
                        OmpWake.EXTENSION);
    }

    @Test
    void writesTheEndpointAndProviderItWasGiven() {

        // Neither is this agent's to decide. The dialect's path is already on the endpoint -
        // OpenRouter serves the OpenAI dialect under /api/v1, and omp appends /responses to it -
        // and the provider's name arrives with the task.
        assertThat(models("http://127.0.0.1:9419/api/v1").content())
                .contains("\"http://127.0.0.1:9419/api/v1\"")
                .contains("\"openrouter\":");
    }

    @Test
    void carriesTheTaskTokenRatherThanACredential() {

        assertThat(models("http://127.0.0.1:9419").content()).contains(TOKEN);
        assertThat(models("http://127.0.0.1:9419").ownerOnly())
                .as("it holds a token, so it is not world readable")
                .isTrue();
    }

    @Test
    void writesNoModelsFileWhenNothingWasBrokered() {

        // An agent pointed at nothing would otherwise get a models file naming an endpoint that
        // does not exist, which fails later and further away.
        assertThat(paths(files("")))
                .containsExactly(OmpConfigFile.PATH, OmpWake.COMMAND, OmpWake.EXTENSION);
    }

    @Test
    void survivesATokenWithCharactersThatWouldBreakTheFile() {

        final List<ContainerFile> files =
                new OmpContainerSetup()
                        .files(
                                new SetupContext(
                                        "tok\"en\\with\nquotes",
                                        "api-key",
                                        "/workspace",
                                        "http://127.0.0.1:9419",
                                        "openrouter"));

        // Read back as a YAML reader reads it: the claim is that the token arrives intact, not that
        // some escape appears in the text.
        final Map<?, ?> providers =
                (Map<?, ?>)
                        new Yaml()
                                .<Map<?, ?>>load(named(files, OmpModelsFile.PATH).content())
                                .get("providers");
        assertThat(((Map<?, ?>) providers.get("openrouter")).get("apiKey"))
                .isEqualTo("tok\"en\\with\nquotes");
    }

    @Test
    void writesNoModelsFileWhenThereIsNoTokenToPresent() {

        // The endpoint alone is half a wiring: the models file would carry an empty token, which
        // omp rejects looking exactly like a wrong one.
        assertThat(
                        paths(
                                new OmpContainerSetup()
                                        .files(
                                                new SetupContext(
                                                        "  ",
                                                        "api-key",
                                                        "/workspace",
                                                        "http://127.0.0.1:9419",
                                                        "openrouter"))))
                .containsExactly(OmpConfigFile.PATH, OmpWake.COMMAND, OmpWake.EXTENSION);
    }

    private static String settingsAllowing(int subagents) {
        return named(
                        new OmpContainerSetup()
                                .files(
                                        new SetupContext(
                                                TOKEN,
                                                "api-key",
                                                "/workspace",
                                                "",
                                                "openrouter",
                                                subagents)),
                        OmpConfigFile.PATH)
                .content();
    }

    @Test
    void switchesSubagentsOffForATaskThatAllowsNone() {

        // Measured on 18.12.1: omp's default of 2 lets them start, and a depth of 0 also refuses
        // agent() in the eval tool, which denying the task tool leaves open.
        assertThat(settingsAllowing(0)).contains("task:\n  maxRecursionDepth: 0\n");
        // omp reads a concurrency of 0 as unlimited.
        assertThat(settingsAllowing(0)).doesNotContain("maxConcurrency");
    }

    @Test
    void holdsATaskToTheSubagentsItAllowsAtOnceAndNoneOfTheirOwn() {

        assertThat(settingsAllowing(2))
                .contains("task:\n  maxRecursionDepth: 1\n  maxConcurrency: 2\n");
    }

    @Test
    void leavesATaskNoSkillsAtAnyCountOfSubagents() {

        // Measured on 18.14.2: without this a skill placed in the home is read through skill://;
        // with it the read fails with "Unknown skill".
        for (final int subagents : new int[] {0, 2}) {
            final Map<?, ?> settings = new Yaml().load(settingsAllowing(subagents));
            assertThat(settings.get("skills"))
                    .as("a task has its skills switched off, whatever subagents it allows")
                    .isEqualTo(Map.of("enabled", Boolean.FALSE));
        }
    }

    @Test
    void turnsTheStartupUpdateCheckOff() {

        // Measured on 18.1.13: with this file 'omp config get startup.checkUpdate' answers false,
        // without it true. The check only shows a notice, and in a task it cannot reach its hosts.
        assertThat(named(files("http://127.0.0.1:9419"), OmpConfigFile.PATH).content())
                .contains("startup:\n  checkUpdate: false\n");
    }

    @Test
    void marksTheSetupWizardDone() {

        // The version omp 18.18.1 writes when every setup step is skipped; below it, an attended
        // task opens at the wizard (OmpConfigFile says what was measured).
        assertThat(named(files(""), OmpConfigFile.PATH).content()).contains("setupVersion: 3\n");
    }

    @Test
    void ranksTheTasksProviderFirstForABareModelId() {

        // Measured on 18.4.1 with 'porelo task start --provider github-copilot --model gpt-4.1':
        // without this omp took gpt-4.1 to be openai's, which the task has no key for. Read back as
        // a YAML reader reads it, since the claim is the list omp gets, not some text in the file.
        final Map<?, ?> settings =
                new Yaml()
                        .load(
                                named(
                                                new OmpContainerSetup()
                                                        .files(
                                                                new SetupContext(
                                                                        TOKEN,
                                                                        "oauth-device",
                                                                        "/workspace",
                                                                        "http://127.0.0.1:9419",
                                                                        "github-copilot")),
                                                OmpConfigFile.PATH)
                                        .content());
        assertThat(settings.get("modelProviderOrder")).isEqualTo(List.of("github-copilot"));
    }

    @Test
    void ranksNoProviderWhenTheTaskNamesNone() {

        // An unbrokered task can come without a provider; an entry naming "" would rank nothing
        // and only look like configuration.
        final Map<?, ?> settings =
                new Yaml()
                        .load(
                                named(
                                                new OmpContainerSetup()
                                                        .files(
                                                                new SetupContext(
                                                                        "",
                                                                        "",
                                                                        "/workspace",
                                                                        "",
                                                                        "")),
                                                OmpConfigFile.PATH)
                                        .content());
        assertThat(settings.containsKey("modelProviderOrder")).isFalse();
    }

    @Test
    void writesTheSettingsWhetherOrNotTheTaskIsBrokered() {

        // Configuration, not a credential: it holds nothing worth hiding, and it applies to an
        // agent that was given no endpoint as much as to one that was.
        assertThat(named(files(""), OmpConfigFile.PATH).ownerOnly()).isFalse();
        assertThat(named(files("http://127.0.0.1:9419"), OmpConfigFile.PATH).ownerOnly()).isFalse();
    }

    @Test
    void refusesABrokeredTaskWithoutAProvider() {

        // Porelo never sends one: no provider chosen means no endpoint either. A file naming the
        // provider "" would override nothing and fail as a wrong credential, so a blank one is
        // Porelo's regression, and saying so is what would find it.
        assertThatThrownBy(
                        () ->
                                new OmpContainerSetup()
                                        .files(
                                                new SetupContext(
                                                        "porelo_pt_x",
                                                        "api-key",
                                                        "/workspace",
                                                        "http://127.0.0.1:9419",
                                                        " ")))
                .isInstanceOf(AgentException.class)
                .hasMessageContaining("empty provider");
    }

    private static final String GATEWAY = "http://127.0.0.1:9420/mcp";

    private static final List<McpServer> SERVERS =
            List.of(
                    new McpServer("tickets", GATEWAY, "porelo_pt_tickets"),
                    new McpServer("wiki", GATEWAY, "porelo_pt_wiki"));

    private static List<ContainerFile> withServers(
            String token, String endpoint, List<McpServer> servers) {
        return new OmpContainerSetup()
                .files(
                        new SetupContext(
                                token,
                                "api-key",
                                "/workspace",
                                endpoint,
                                "openrouter",
                                0,
                                servers));
    }

    // Harm: a server the task may use is missing, or one is asked with the other's token.
    @Test
    void namesEachServerWithItsOwnTokenWhateverModelProviderTheTaskHas() {
        for (final List<ContainerFile> files :
                List.of(
                        withServers("", "", SERVERS),
                        withServers("porelo_pt_model", "http://127.0.0.1:9419/v1", SERVERS))) {
            final ContainerFile file =
                    files.stream()
                            .filter(f -> f.path().equals("/home/agent/.omp/agent/mcp.json"))
                            .findFirst()
                            .orElseThrow();
            assertThat(file.ownerOnly()).as("it holds the task's tokens").isTrue();
            final Map<?, ?> servers =
                    (Map<?, ?>) ((Map<?, ?>) Json.parse(file.content())).get("mcpServers");
            assertThat(servers).hasSize(2);
            assertServer(servers.get("tickets"), "porelo_pt_tickets");
            assertServer(servers.get("wiki"), "porelo_pt_wiki");
        }
    }

    private static void assertServer(Object entry, String token) {
        final Map<?, ?> server = (Map<?, ?>) entry;
        assertThat(server.get("url")).isEqualTo(GATEWAY);
        assertThat(server.get("type")).isEqualTo("http");
        assertThat(((Map<?, ?>) server.get("headers")).get("Authorization"))
                .isEqualTo("Bearer " + token);
    }

    @Test
    void writesNoServerFileForATaskWithoutServers() {
        assertThat(withServers("", "", List.of()))
                .extracting(ContainerFile::path)
                .doesNotContain("/home/agent/.omp/agent/mcp.json");
    }

    // Harm: a value that leaves its place in the file, or a token repeated in an error.
    @Test
    void refusesAServersBadAddressOrTokenWithoutRepeatingIt() {
        for (final McpServer bad :
                List.of(
                        new McpServer("tickets", "ftp://marker.example/mcp", "porelo_pt_x"),
                        new McpServer("tickets", GATEWAY, "marker\"\nx"))) {
            assertThatThrownBy(() -> withServers("", "", List.of(bad)))
                    .as("the refused value must not be in the message")
                    .isInstanceOf(AgentException.class)
                    .hasMessageNotContaining("marker");
        }
    }
}
