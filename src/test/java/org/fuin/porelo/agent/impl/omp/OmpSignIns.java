package org.fuin.porelo.agent.impl.omp;

import java.sql.SQLException;

/** One sign-in of Oh My Pi for each kind of credential, so every test reads the same ones. */
enum OmpSignIns {

    /** An API key. */
    API_KEY("openrouter", "api_key", "{\"key\":\"" + OmpSignIns.KEY + "\"}"),

    /** An Anthropic subscription. */
    ANTHROPIC(
            "anthropic",
            "oauth",
            "{\"access\":\"sk-ant-oat-test\",\"refresh\":\"sk-ant-ort-test\","
                    + "\"expires\":1767225600000,\"email\":\"a@example.org\"}"),

    /** A Copilot sign-in. */
    COPILOT(
            "github-copilot",
            "oauth",
            "{\"access\":\"tid-short\",\"refresh\":\"gho_github\",\"expires\":1}");

    static final String KEY = "sk-or-v1-test";

    private final String provider;
    private final String type;
    private final String data;

    OmpSignIns(final String provider, final String type, final String data) {
        this.provider = provider;
        this.type = type;
        this.data = data;
    }

    /** Oh My Pi's id of the provider signed in to. */
    String provider() {
        return provider;
    }

    /**
     * Adds this sign-in as a row.
     *
     * @param database The database it goes into.
     * @throws SQLException If it cannot be written.
     */
    void addTo(final AuthDatabaseFixture database) throws SQLException {
        database.add(provider, type, data);
    }
}
