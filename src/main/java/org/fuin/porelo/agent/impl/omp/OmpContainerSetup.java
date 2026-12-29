package org.fuin.porelo.agent.impl.omp;

import java.util.ArrayList;
import java.util.List;
import org.fuin.porelo.agent.api.AgentException;
import org.fuin.porelo.agent.api.ContainerFile;
import org.fuin.porelo.agent.api.ContainerSetup;
import org.fuin.porelo.agent.api.McpServer;
import org.fuin.porelo.agent.api.SetupContext;
import org.fuin.porelo.agent.support.ContainerSetupChecks;

/**
 * What Oh My Pi needs in a fresh container before it will run unattended.
 *
 * <p>The models file carries both halves of the wiring: where to send requests, and what to
 * present. Neither can be an environment variable here - omp has no variable for an endpoint, and
 * this agent's broker starts after the container exists, so its environment is already fixed. The
 * settings file beside it and the two files Porelo wakes it through go into every container,
 * brokered or not, and the file of MCP servers into every one whose task may use some.
 */
public final class OmpContainerSetup implements ContainerSetup {

    private static final ContainerSetupChecks CHECKS = new ContainerSetupChecks("Oh My Pi");

    @Override
    public List<ContainerFile> files(SetupContext context) {

        final List<ContainerFile> files = new ArrayList<>();
        files.add(
                ContainerFile.of(
                        OmpConfigFile.PATH,
                        OmpConfigFile.document(context.provider(), context.subagents())));
        files.add(ContainerFile.of(OmpWake.COMMAND, OmpWake.script()));
        files.add(ContainerFile.of(OmpWake.EXTENSION, OmpWake.extension()));
        final List<McpServer> servers = CHECKS.mcpServers(context.mcpServers());
        if (!servers.isEmpty()) {
            files.add(OmpMcpFile.of(servers));
        }
        if (!context.brokered() || !credentialed(context)) {
            // The models file carries both halves, so with either missing it names an endpoint or
            // a token that is not there, and omp fails looking like a wrong credential.
            return List.copyOf(files);
        }
        if (context.provider().isBlank()) {
            // Porelo sends a provider with every endpoint; a blank one is a regression on that
            // side, and a file naming "" would override nothing and fail as a wrong credential.
            throw new AgentException(
                    "Porelo sent an empty provider for a brokered task - a bug in"
                            + " Porelo, not in the operator's setup: no routing file can be written");
        }
        files.add(
                ContainerFile.secret(
                        OmpModelsFile.PATH,
                        OmpModelsFile.document(
                                context.provider(), context.endpoint(), context.token())));
        return List.copyOf(files);
    }

    /**
     * Returns whether this task was given a token to present.
     *
     * @param context What the agent was told about the task.
     * @return {@code true} when there is a token to write.
     */
    private static boolean credentialed(final SetupContext context) {
        return !context.token().isBlank();
    }
}
