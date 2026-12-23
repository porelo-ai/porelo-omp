package org.fuin.porelo.agent.impl.omp;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.fuin.porelo.agent.api.ContainerFile;
import org.fuin.porelo.agent.api.McpServer;
import org.fuin.porelo.contracts.base.Json;

/**
 * The file Oh My Pi reads its MCP servers from.
 *
 * <p>Every server has the gateway's address; the token alone says which one is meant.
 */
final class OmpMcpFile {

    /** Where Oh My Pi reads it. */
    static final String PATH = "/home/agent/.omp/agent/mcp.json";

    private OmpMcpFile() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Returns the file that names each server with the task's token for it.
     *
     * @param servers MCP servers the task may use, checked and at least one.
     * @return The file, readable by the agent alone, since it holds tokens.
     */
    static ContainerFile of(List<McpServer> servers) {
        final Map<String, Object> entries = new LinkedHashMap<>();
        for (final McpServer server : servers) {
            final Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("type", "http");
            entry.put("url", server.address());
            entry.put("headers", Map.of("Authorization", "Bearer " + server.token()));
            entries.put(server.name(), entry);
        }
        return ContainerFile.secret(PATH, Json.write(Map.of("mcpServers", entries)));
    }
}
