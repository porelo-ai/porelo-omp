package org.fuin.porelo.agent.impl.omp;

import java.util.List;
import java.util.Map;
import org.fuin.porelo.agent.api.AgentContracts;
import org.fuin.porelo.agent.api.AgentEnd;
import org.fuin.porelo.agent.api.AgentMain;
import org.fuin.porelo.agent.api.AnswerUsage;
import org.fuin.porelo.agent.api.ContainerSetup;
import org.fuin.porelo.agent.api.CredentialExtractor;
import org.fuin.porelo.agent.api.Finder;
import org.fuin.porelo.agent.api.HeadlessCommandBuilder;
import org.fuin.porelo.agent.api.HeadlessFlags;
import org.fuin.porelo.agent.api.ImageLayer;
import org.fuin.porelo.agent.api.LogFormatter;
import org.fuin.porelo.agent.api.RunRequest;
import org.fuin.porelo.agent.api.ToolEvent;
import org.fuin.porelo.agent.api.YamlAgent;
import org.fuin.porelo.agent.support.PiFamilyJsonFormatter;
import org.fuin.porelo.agent.wire.UsageReaders;
import org.fuin.porelo.wire.LimitFactors;
import org.fuin.porelo.wire.adapter.AdapterDescription;
import org.jspecify.annotations.Nullable;

/**
 * Oh My Pi.
 *
 * <p>The endpoint and the token go into the models file omp reads at start-up, because it has no
 * variable for either; its JSON events provide readable lines and tool calls; and what it finds of
 * itself on the host, and the sign-in its extractor reads, come from its database. The usage of a
 * run is read from the provider's answers its proxy saw. Everything else is {@code omp.yaml}. Its
 * describe names every function this class answers; a function not named there is never called by
 * Porelo.
 */
public final class OmpAgent extends YamlAgent {

    private final LimitFactors limits;

    /** Loads the packaged Oh My Pi definition, every time limit at its default. */
    public OmpAgent() {
        this(LimitFactors.DEFAULT);
    }

    private OmpAgent(LimitFactors limits) {
        super("omp", UsageReaders.declaration());
        this.limits = limits;
    }

    /** {@inheritDoc} */
    @Override
    public AdapterDescription describe() {
        return AdapterDescription.of(
                "omp",
                List.of(),
                AdapterDescription.Service.of(
                        AgentContracts.AGENT,
                        List.of(
                                OmpCredentialExtractor.API_KEY,
                                OmpCredentialExtractor.OAUTH,
                                OmpCredentialExtractor.ACCESS_TOKEN),
                        "definition",
                        "build-command",
                        "extract-credential",
                        "find",
                        "container-setup",
                        "format-log",
                        "ended",
                        "tool-events",
                        "image-layer",
                        "headless",
                        "read-usage"));
    }

    /** {@inheritDoc} */
    @Override
    public List<String> headlessCommand(RunRequest request) {
        return HeadlessCommandBuilder.build(definition(), request);
    }

    /** {@inheritDoc} */
    @Override
    public @Nullable AnswerUsage readUsage(
            String target,
            String request,
            boolean stream,
            List<String> events,
            int status,
            Map<String, String> headers) {
        return UsageReaders.read(target, request, stream, events, status, headers);
    }

    /** {@inheritDoc} */
    @Override
    public ImageLayer imageLayer() {
        return definition().imageLayer();
    }

    /** {@inheritDoc} */
    @Override
    public HeadlessFlags headless() {
        return definition().headless();
    }

    /** {@inheritDoc} */
    @Override
    public OmpAgent withLimits(LimitFactors limits) {
        return new OmpAgent(limits);
    }

    /**
     * Says what Oh My Pi finds of itself on the host; overrides the agent API's default once Porelo
     * publishes it.
     *
     * @return Finder looking for Oh My Pi's database.
     */
    @Override
    public Finder finder() {
        return new OmpFindings(limits);
    }

    /**
     * Takes a sign-in out of Oh My Pi's database, for {@code porelo vault import}, which keeps a
     * key and refuses a subscription.
     *
     * @return Extractor reading the database read-only.
     */
    @Override
    public CredentialExtractor credentialExtractor() {
        return new OmpCredentialExtractor(limits);
    }

    @Override
    public ContainerSetup containerSetup() {
        return new OmpContainerSetup();
    }

    @Override
    public LogFormatter logFormatter() {
        return new PiFamilyJsonFormatter(List.of("advisor_cost_changed"));
    }

    @Override
    public @Nullable AgentEnd ended(String line) {
        return PiFamilyJsonFormatter.ended(line);
    }

    /**
     * Reads tool calls from Oh My Pi's unattended JSON output.
     *
     * @param line One raw output line.
     * @return Tool events for Porelo to join, or none for an unrelated line.
     */
    @Override
    public List<ToolEvent> toolEvents(String line) {
        return OmpToolEvents.read(line);
    }

    /**
     * Entry point of the {@code adapter} binary.
     *
     * @param args Command line arguments.
     */
    public static void main(String[] args) {
        AgentMain.run(new OmpAgent(), args);
    }
}
