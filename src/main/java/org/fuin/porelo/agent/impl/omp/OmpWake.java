package org.fuin.porelo.agent.impl.omp;

/**
 * The command Porelo runs in the container to hand Oh My Pi one line without typing it.
 *
 * <p>The line goes into a file an extension takes. Exit 0 only once it is gone; a line nobody took
 * is taken back, so Porelo's next try hands it over once. Its {@code sh} runs in any image.
 */
final class OmpWake {

    /**
     * The script {@code omp.yaml} names as the wake command; the setup writes it without a mode.
     */
    static final String COMMAND = "/home/agent/.omp/agent/porelo-wake-line";

    /** Auto-discovered by omp; the name only has to be unique and end in {@code .ts}. */
    static final String EXTENSION = "/home/agent/.omp/agent/extensions/porelo-wake.ts";

    private static final String SCRIPT =
            """
            #!/bin/sh
            # Written by Porelo. Hands one line to the running Oh My Pi: exit 0 once it took it, otherwise the line
            # is taken back, so Porelo can try again later.
            set -eu
            umask 077
            dir=/home/agent/.omp/agent/porelo-wake
            mkdir -p "$dir"
            # A name of its own: of two commands at once, neither replaces nor takes back the other's line.
            line=$dir/line.$$
            printf '%s\\n' "$1" >"$dir/new.$$"
            # Renamed into place, so the reader never sees half a line.
            mv "$dir/new.$$" "$line"
            tries=0
            while [ -e "$line" ]; do
                if [ "$tries" -ge 20 ]; then
                    if rm "$line" 2>/dev/null; then
                        echo "Oh My Pi did not take the line within 5 seconds: it works, asks something, or does not run" >&2
                        exit 1
                    fi
                    exit 0
                fi
                tries=$((tries + 1))
                sleep 0.25
            done
            """;

    private static final String TYPESCRIPT =
            """
            // Written by Porelo. Takes the line porelo-wake hands over and starts a turn with it, so nothing is
            // typed into the input, where a person may have half a request.
            import { existsSync, readFileSync, readdirSync, rmSync } from "node:fs";

            const DIR = "/home/agent/.omp/agent/porelo-wake";

            const text = (content) =>
                typeof content === "string" ? content : (content ?? []).map((part) => part.text ?? "").join("");

            export default function (pi) {
                let timer;
                // Sent, but not yet seen to be taken: sending answers nothing, and is refused while it compacts.
                let sent;
                const stop = () => {
                    clearInterval(timer);
                    timer = undefined;
                    sent = undefined;
                };
                const taken = () => {
                    rmSync(sent.file, { force: true });
                    sent = undefined;
                };
                pi.on("message_start", (event) => {
                    if (sent && event.message.role === "user" && text(event.message.content).trim() === sent.line) {
                        taken();
                    }
                });
                pi.on("session_start", (event, ctx) => {
                    stop();
                    // Without a person's screen it is a sub-agent or an unattended run, which must not take the line.
                    if (!ctx || !ctx.hasUI) {
                        return;
                    }
                    timer = setInterval(() => {
                        if (sent) {
                            if (!existsSync(sent.file)) {
                                // porelo-wake took it back.
                                sent = undefined;
                            }
                            return;
                        }
                        try {
                            const name = readdirSync(DIR).find((each) => each.startsWith("line."));
                            // At work it would be queued, and Esc puts what is queued into the input, before a person's draft.
                            if (!name || !ctx.isIdle()) {
                                return;
                            }
                            const file = DIR + "/" + name;
                            sent = { file, line: readFileSync(file, "utf8").trim() };
                            pi.sendUserMessage(sent.line);
                        } catch {
                            // Left where it is: porelo-wake takes it back and says so.
                        }
                    }, 250);
                    timer.unref?.();
                });
                pi.on("session_shutdown", stop);
            }
            """;

    private OmpWake() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Returns the command's script.
     *
     * @return File content.
     */
    static String script() {
        return SCRIPT;
    }

    /**
     * Returns the extension that takes the line and starts a turn with it.
     *
     * @return File content.
     */
    static String extension() {
        return TYPESCRIPT;
    }
}
