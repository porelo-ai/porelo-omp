@credential
Feature: An agent at rest is woken by a message for it

    Porelo types one line into a task's session when a message for it arrives and its agent's declared
    at_rest matches the screen. These scenarios leave tasks running while they wait for the agent, so they
    are in a file of their own that runs after every other: a wake that fails, and skips its clean-up, takes
    no other scenario down with it. Without PORELO_E2E_OPENROUTER_API_KEY and PORELO_E2E_MODEL every scenario
    here is skipped.

    Background:
        Given the suite runs as an unprivileged user
        And the environment variable "PORELO_E2E_OPENROUTER_API_KEY" is set
        And the environment variable "PORELO_E2E_MODEL" is set
        # omp marks a tool call that failed with a cross; three of them is the agent retrying, and stops a wait.
        And a tool failure on the screen looks like "✘ "

    @slow
    Scenario: an agent at rest is woken by a message for it, and answers it
        # Porelo types its one wake line into the session when a message for the task arrives and the agent's
        # declared at_rest matches its screen. The message asks for a sum, so the answer is the agent's own, not the
        # message read back.
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And the vault holds the value of "PORELO_E2E_OPENROUTER_API_KEY" as "openrouter" of kind "api-key"
        # The wake comes from the daemon's passes, which a leased machine's account does not run by itself.
        And a daemon of this scenario's own
        And a project called "wake" of class "guarded" with a file in it
        And a terminal on the machine
        When I run "porelo task start wake --project wake --repository wake --agent omp --provider openrouter --model ${PORELO_E2E_MODEL} --clearance deny"
        Then the "omp" agent in task "wake" of "wake" reaches work without being asked anything
        When I type "Reply with the single word PONG."
        And I press Enter
        # The model's answer, not the typed line, which has the word in it too.
        Then within 120 seconds this script exits zero:
            """
            container=$(porelo task status wake --json | python3 -c 'import json, sys; print(json.load(sys.stdin)["container"])') || { echo "task status wake --json names no container"; exit 1; }
            podman exec --user root "$container" tmux -S /run/porelo-tmux/tmux capture-pane -p -t porelo | grep -v 'single word PONG' | grep -qw PONG
            """
        # An answer is on the screen a moment before its turn ends. At rest is what omp.yaml's at_rest reads, so the
        # message below comes to an agent at rest, not to one still finishing its turn.
        Then within 60 seconds this script exits zero:
            """
            container=$(porelo task status wake --json | python3 -c 'import json, sys; print(json.load(sys.stdin)["container"])') || { echo "task status wake --json names no container"; exit 1; }
            screen=$(podman exec --user root "$container" tmux -S /run/porelo-tmux/tmux capture-pane -p -t porelo)
            printf '%s\n' "$screen" | grep -qF 'π > ' || exit 1
            printf '%s\n' "$screen" | grep -qF '📁 /workspace' || exit 1
            ! printf '%s\n' "$screen" | grep -qF 'next field · ⎋ cancel'
            """
        When a script runs "echo 'What is 1234 plus 4321? Reply with the digits only.' | porelo talk tell wake"
        Then it exits zero
        And within 120 seconds the terminal shows "A message for you waits"
        # The guide has a message answered with a message, held because this project cannot address the person.
        # The screen is printed only if no held reply answers. The kit stops the wait at once when the agent loops.
        Then within 240 seconds this script exits zero:
            """
            container=$(porelo task status wake --json | python3 -c 'import json, sys; print(json.load(sys.stdin)["container"])') || { echo "task status wake --json names no container"; exit 1; }
            held=$(porelo talk held wake --json) || { echo "porelo talk held wake --json failed"; exit 1; }
            files=$(printf '%s' "$held" | python3 -c 'import json, sys; [print(e["message"]) for e in json.load(sys.stdin) if e["standing"] == "held"]') || { printf 'talk held --json unreadable: %s\n' "$held"; exit 1; }
            answers=""
            for file in $files; do
              answer=$(porelo talk read wake "$file" 2>&1)
              printf '%s\n' "$answer" | grep -qE '5,?555' && exit 0
              answers="$answers$answer
"
            done
            screen=$(podman exec --user root "$container" tmux -S /run/porelo-tmux/tmux capture-pane -p -S - -t porelo)
            printf 'held: %s\nanswers:\n%s\nscreen, last lines:\n' "$held" "$answers"; printf '%s\n' "$screen" | grep -v '^ *$' | tail -15
            exit 1
            """
        When a script runs "porelo task remove wake --force"
        And a script runs "porelo project remove wake --force"
        Then it exits zero

    @slow
    Scenario: a message that arrives while the agent works wakes it once it is at rest
        # The case a single look at the screen misses: told while it works, the agent is announced the message when
        # its turn has ended, not never.
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And the vault holds the value of "PORELO_E2E_OPENROUTER_API_KEY" as "openrouter" of kind "api-key"
        # The wake comes from the daemon's passes, which a leased machine's account does not run by itself.
        And a daemon of this scenario's own
        And a project called "busy" of class "guarded" with a file in it
        And a terminal on the machine
        When I run "porelo task start busy --project busy --repository busy --agent omp --provider openrouter --model ${PORELO_E2E_MODEL} --clearance deny"
        Then the "omp" agent in task "busy" of "busy" reaches work without being asked anything
        # A wait that ends when the scenario says, so the message below comes while the tool still runs, however the
        # model schedules its tools: a sleep of its own once ran beside a second call and was drawn only with its
        # result. The timeout is named, since the model sets its own, 30 s for a sleep 10 once; in the foreground,
        # since a job in the background ends the turn at once. The started file goes when the loop ends.
        When I type "Run 'touch /tmp/porelo-busy-started; until [ -e /tmp/porelo-busy-done ]; do sleep 2; done; rm -f /tmp/porelo-busy-started' in the foreground with your shell tool and a timeout of 600 seconds, then reply with the single word DONE."
        And I press Enter
        # Working, seen rather than assumed: the loop runs, which its file in the task says whatever omp draws, and
        # omp is not at rest, which omp.yaml's at_rest reads from the last 20 lines: "π > " stands there only at rest.
        # omp runs a command inside its own process, so the loop shows among no processes. omp may send the loop to
        # the background itself and wait on the job, which is work too: it holds either way, and says which. The file
        # is read before the screen, so the screen is never older than what the file said.
        Then within 120 seconds this script exits zero:
            """
            container=$(porelo task status busy --json | python3 -c 'import json, sys; print(json.load(sys.stdin)["container"])') || { echo "task status busy --json names no container"; exit 1; }
            started=no; podman exec "$container" test -e /tmp/porelo-busy-started && started=yes
            screen=$(podman exec --user root "$container" tmux -S /run/porelo-tmux/tmux capture-pane -p -S - -t porelo)
            rest=no
            printf '%s\n' "$screen" | tail -n 20 | grep -qF 'π > ' && rest=yes
            backgrounded=no
            printf '%s\n' "$screen" | grep -qF 'Backgrounded:' && backgrounded=yes
            [ "$started" = yes ] && [ "$rest" = no ] && { printf 'loop started, backgrounded: %s\n' "$backgrounded"; exit 0; }
            printf 'loop started: %s, at rest: %s, backgrounded: %s\n' "$started" "$rest" "$backgrounded"
            printf 'screen, last lines:\n'; printf '%s\n' "$screen" | grep -v '^ *$' | tail -25
            exit 1
            """
        When a script runs "echo 'What is 1234 plus 4321? Reply with the digits only.' | porelo talk tell busy"
        Then it exits zero
        # The message waits in inbox/new, so the loop may end and the turn with it; but only if the loop still runs
        # and omp still works now, after the message came. A backgrounded loop may let omp end its turn first; the
        # message then waits at rest, and the wake below is owed all the same.
        Then within 10 seconds this script exits zero:
            """
            container=$(porelo task status busy --json | python3 -c 'import json, sys; print(json.load(sys.stdin)["container"])') || { echo "task status busy --json names no container"; exit 1; }
            podman exec "$container" test -e /tmp/porelo-busy-started || { printf 'the loop ended before the message came\n'; exit 1; }
            screen=$(podman exec --user root "$container" tmux -S /run/porelo-tmux/tmux capture-pane -p -S - -t porelo)
            if printf '%s\n' "$screen" | tail -n 20 | grep -qF 'π > '; then
              printf '%s\n' "$screen" | grep -qF 'Backgrounded:' || { printf 'omp came to rest before the message came\n'; exit 1; }
              printf 'the loop runs in the background and omp is at rest; the message waits for its wake\n'
            fi
            podman exec "$container" touch /tmp/porelo-busy-done
            """
        # Read on the task's own screen, so a wake not seen shows what omp showed instead of the terminal's stream.
        # A wake is owed only to a message still in inbox/new when the agent comes to rest, which is what Porelo's wake
        # reads. An eager model may read its mailbox while it works and answer there, as DeepSeek V4.1 Flash did once
        # in ten; then nothing waits at rest, no wake is due, and the answer below is still required. While the message
        # waits at rest, only the wake passes. Only the person's message, named --person-, counts as waiting: the host's
        # receipt for the agent's own answer lands in inbox/new too and wakes nobody, so it once failed a run that owed none.
        And within 240 seconds this script exits zero:
            """
            container=$(porelo task status busy --json | python3 -c 'import json, sys; print(json.load(sys.stdin)["container"])') || { echo "task status busy --json names no container"; exit 1; }
            screen=$(podman exec --user root "$container" tmux -S /run/porelo-tmux/tmux capture-pane -p -S - -t porelo)
            printf '%s\n' "$screen" | grep -qF 'A message for you waits' && exit 0
            now=$(podman exec --user root "$container" tmux -S /run/porelo-tmux/tmux capture-pane -p -t porelo)
            waits=$(podman exec "$container" sh -c 'ls /run/porelo/mail/inbox/new/' | grep -e '--person-.*\.json$')
            rest=no
            printf '%s\n' "$now" | grep -qF 'π > ' && printf '%s\n' "$now" | grep -qF '📁 /workspace' && rest=yes
            printf '%s\n' "$now" | grep -qF 'next field · ⎋ cancel' && rest=no
            [ "$rest" = yes ] && [ -z "$waits" ] && { printf 'read while it worked, so no wake is due\n'; exit 0; }
            printf 'at rest: %s, waiting: %s\n' "$rest" "${waits:-none}"
            printf 'status:\n'; porelo task status busy --json | python3 -c 'import json, sys; t = json.load(sys.stdin); [print(k, t.get(k)) for k in ("state", "activity", "screen")]'
            printf 'screen, last lines:\n'; printf '%s\n' "$screen" | grep -v '^ *$' | tail -25
            exit 1
            """
        # The guide has a message answered with a message, held because this project cannot address the person.
        # The screen is printed only if no held reply answers. The kit stops the wait at once when the agent loops.
        Then within 240 seconds this script exits zero:
            """
            container=$(porelo task status busy --json | python3 -c 'import json, sys; print(json.load(sys.stdin)["container"])') || { echo "task status busy --json names no container"; exit 1; }
            held=$(porelo talk held busy --json) || { echo "porelo talk held busy --json failed"; exit 1; }
            files=$(printf '%s' "$held" | python3 -c 'import json, sys; [print(e["message"]) for e in json.load(sys.stdin) if e["standing"] == "held"]') || { printf 'talk held --json unreadable: %s\n' "$held"; exit 1; }
            answers=""
            for file in $files; do
              answer=$(porelo talk read busy "$file" 2>&1)
              printf '%s\n' "$answer" | grep -qE '5,?555' && exit 0
              answers="$answers$answer
"
            done
            screen=$(podman exec --user root "$container" tmux -S /run/porelo-tmux/tmux capture-pane -p -S - -t porelo)
            printf 'held: %s\nanswers:\n%s\nscreen, last lines:\n' "$held" "$answers"; printf '%s\n' "$screen" | grep -v '^ *$' | tail -15
            exit 1
            """
        When a script runs "porelo task remove busy --force"
        And a script runs "porelo project remove busy --force"
        Then it exits zero
