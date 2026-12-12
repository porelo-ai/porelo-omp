package org.fuin.porelo.agent.impl.omp;

import static org.assertj.core.api.Assertions.assertThat;

import org.fuin.porelo.agent.api.Waiting;
import org.junit.jupiter.api.Test;

/**
 * The waiting declaration read against the screens it was written from.
 *
 * <p>Each screen is what the attached agent drew, captured at a terminal - so a change to the
 * declaration that stops fitting what was measured fails here. Whether the agent still draws these
 * at the version it pins is the acceptance suite's question, not this one's.
 */
class WaitingDeclarationTest {

    /**
     * Asked to put a question, 19.4.6 opens its ask box, with the line it works under and its
     * status line below it: the screen measured on the VM, its blank lines left out.
     */
    private static final String ASKING =
            """
             Use your ask tool to ask me whether I prefer red or blue. Do nothing else.
             The user wants me to use the ask tool to ask whether they prefer red or blue. Nothing else.
            ╭─ Ask ────────────────────────────────────────────────────────────────────────────────────────────╮
            │ Which color do you prefer?                                                                       │
            │ ❯ ◉ Red                                                                                          │
            │   ○ Blue                                                                                         │
            │   ○ Other: type your own                                                                         │
            │                                                                                                  │
            │   Submit                                                                                         │
            ╰──────────────────────────────────────────────────────────────────────────────────────────────────╯
              ⎋ Asking color preference                                       🎨 CLR: Ask red or blue preference
             ❓ 30s > ◒ DeepSeek V4.1 Flash > 📁 /workspace > ⑂ main > $0.01 ▶─2%─────────────────┃──────────1M─
            ╰─
            """;

    /** The ask form 18.20.2 drew, which this release no longer draws. */
    private static final String OLD_ASK_BOX =
            """
            ╭─── Ask ────────────────────────────────────────────────────────────────────╮
            │ Which color do you prefer?                                                 │
            ├────────────────────────────────────────────────────────────────────────────┤
            │ ❯ ○ Red                                                                    │
            │   ○ Blue                                                                   │
            │   ○ Other (type your own)                                                  │
            ├────────────────────────────────────────────────────────────────────────────┤
            │ ⏎ choose · n note · ↑/↓ move · ⇥ next field · ⎋ cancel                     │
            ╰────────────────────────────────────────────────────────────────────────────╯
            """;

    /** At its prompt, having asked nothing - what the ready marker waits for. */
    private static final String AT_REST =
            """
            ╰──────────────────────────┴─────────────────────────────────────────────────╯
             Tip: `/force read` pins the next turn to one specific tool when the model keeps reaching for the
                  wrong one
             π > ◒ GPT-5.5 > 📁 /workspace > ⑂ master ▶─0.6%──────────────────────────────┃────1.1M─
            ╰─
            """;

    /** At work: its working line starts with the same escape symbol the ask box cancels with. */
    private static final String WORKING =
            """
             π > ◒ GPT-5.5 > 📁 /workspace > ⑂ master ▶─0.6%──────────────────────────────┃────1.1M─
              ⎋ Asking color preference                                  Ask Preference Between Red or Blue
            """;

    private Waiting waiting() {
        final Waiting waiting = new OmpAgent().definition().waiting();
        assertThat(waiting).as("omp.yaml declares what waiting looks like").isNotNull();
        return waiting;
    }

    @Test
    void readsItsAskBoxAsWaitingForAnAnswer() {

        final Waiting.Reading reading = waiting().read(ASKING);

        assertThat(reading.seen()).isEqualTo(Waiting.Seen.WAITING);
        assertThat(reading.waitingFor()).isEqualTo("an answer to its question");
    }

    @Test
    void readsItsPromptAsNotWaiting() {

        // The other half: a rule that matched everything would pass the test above.
        assertThat(waiting().read(AT_REST).seen()).isEqualTo(Waiting.Seen.NOT_WAITING);
    }

    @Test
    void readsOnlyTheFormOfThePinnedRelease() {

        // One form is kept: the rule follows the release the package pins.
        assertThat(waiting().read(OLD_ASK_BOX).seen()).isEqualTo(Waiting.Seen.NOT_WAITING);
    }

    @Test
    void readsItsWorkingLineAsNotWaiting() {

        // Why the rule is not the escape symbol alone.
        assertThat(waiting().read(WORKING).seen()).isEqualTo(Waiting.Seen.NOT_WAITING);
    }
}
