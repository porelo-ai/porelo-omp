package org.fuin.porelo.agent.impl.omp;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.fuin.porelo.agent.api.InstalledAgent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Whether the native binary reads Oh My Pi's database.
 *
 * <p>The reader loads SQLite as a JNI library at run time, which porelo-release's {@code
 * check-linkage} cannot see in the binary's {@code NEEDED}; only the binary itself shows that it
 * loads and reads. So this starts it as Porelo does, on a socket, and asks it what the unit tests
 * ask the classes: what it finds, and the credential an import takes, from a database written as Oh
 * My Pi 18.18.1 writes one, its connection still open.
 *
 * <p>Not a unit test: the binary exists only after native-image. The {@code dist} profile runs this
 * class through failsafe, by name, beside {@link NativeCpuCheck}.
 */
class NativeDatabaseCheck {

    private static final String KEY = "sk-or-v1-native-check";

    @TempDir Path dir;

    @Test
    void theBinaryReadsTheSignInsInOhMyPisDatabase() throws Exception {

        final Path binary = Path.of(System.getProperty("porelo.native.binary", ""));
        assertThat(Files.isRegularFile(binary)).as("%s - built by -Pnative", binary).isTrue();
        final Path home = Files.createDirectory(dir.resolve("agent"));

        try (AuthDatabaseFixture db = AuthDatabaseFixture.create(home.resolve("agent.db"), 8)) {
            db.add("openrouter", "api_key", "{\"key\":\"" + KEY + "\"}");
            try (InstalledAgent agent = new InstalledAgent(binary, dir.resolve("s"))) {

                assertThat(agent.find(home).toString())
                        .as("what the binary finds")
                        .contains("openrouter")
                        .doesNotContain(KEY);

                assertThat(agent.extractCredential(home, "openrouter"))
                        .as("the credential the binary takes")
                        .hasValueSatisfying(
                                credential -> {
                                    assertThat(credential.type()).isEqualTo("api-key");
                                    assertThat(credential.secret()).isEqualTo(KEY);
                                    assertThat(credential.provider()).isEqualTo("openrouter");
                                });
            }
        }
        assertThat(listed(home))
                .as("files beside the database after the read")
                .doesNotContain("agent.db-journal");
    }

    private static List<String> listed(final Path directory) throws IOException {
        try (var files = Files.list(directory)) {
            return files.map(file -> file.getFileName().toString()).toList();
        }
    }
}
