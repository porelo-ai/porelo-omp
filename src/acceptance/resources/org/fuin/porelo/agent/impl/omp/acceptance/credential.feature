@credential
Feature: A task authenticates without ever holding the credential

    The half only a real credential can answer, done as a person does it: typed at a terminal, never
    on a command line. Without PORELO_E2E_OPENROUTER_API_KEY and PORELO_E2E_MODEL in the environment of
    the machine running this suite, every scenario here is skipped - and shows as skipped, so a green
    run says what it proved and not more.

    Background:
        Given the suite runs as an unprivileged user
        And the environment variable "PORELO_E2E_OPENROUTER_API_KEY" is set
        And the environment variable "PORELO_E2E_MODEL" is set
        # omp marks a tool call that failed with a cross; three of them is the agent retrying, and stops a wait.
        And a tool failure on the screen looks like "✘ "

    Scenario: a person unlocks the vault and the passphrase is not echoed
        # A vault made for this scenario alone, so whatever vault the account holds is never touched.
        # Porelo refuses to unlock a vault that does not exist, so it is created first, asked twice,
        # and locked again: what is measured is the unlock a person does every day.
        Given a terminal on the machine
        When I run "export PORELO_VAULT=$(mktemp -d)/vault.bin"
        And I run "porelo vault init; echo porelo-exit-$?"
        Then the terminal shows "New vault passphrase:"
        When I type "porelo-acceptance-passphrase"
        Then the terminal shows "New vault passphrase again:"
        When I type "porelo-acceptance-passphrase"
        Then the terminal shows "porelo-exit-0"
        When I run "porelo vault unlock --forget; porelo vault status; echo porelo-vault-status-$?"
        Then the terminal shows "porelo-vault-status-3"
        When I run "porelo vault unlock"
        Then the terminal shows "Vault passphrase:"
        When I type "porelo-acceptance-passphrase"
        # Only the unlock says "kernel keyring"; the init above says "this account's keyring".
        Then the terminal shows "kernel keyring"
        And the terminal does not show "porelo-acceptance-passphrase"
        When I run "porelo vault unlock --forget && rm -r ${PORELO_VAULT%/vault.bin}"

    Scenario: a person stores the key, and it is echoed nowhere
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And a terminal on the machine
        When I run "porelo vault put openrouter --type api-key; echo porelo-exit-$?"
        Then the terminal shows "Value for 'openrouter'"
        When I type the value of "PORELO_E2E_OPENROUTER_API_KEY"
        Then the terminal shows "porelo-exit-0"
        And the terminal does not show the value of "PORELO_E2E_OPENROUTER_API_KEY"
        When I run "porelo vault list --json | python3 -c 'import json, sys; [print(\"vault-entry\", e[\"name\"]) for e in json.load(sys.stdin)]'"
        Then the terminal shows "vault-entry openrouter"
        And the terminal does not show the value of "PORELO_E2E_OPENROUTER_API_KEY"

    Scenario: the credential is not recoverable from the vault file
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And the vault holds the value of "PORELO_E2E_OPENROUTER_API_KEY" as "openrouter" of kind "api-key"
        When the vault file is read as it lies on disk
        Then it exits zero
        And its output does not contain the value of "PORELO_E2E_OPENROUTER_API_KEY"

    @slow
    Scenario: a person starts a task with the agent, and the model answers through the broker
        # The real credential stays in the vault; the task gets a token minted for it and nothing
        # else. Only a real credential makes the leak searchable, which is why this needs one.
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And the vault holds the value of "PORELO_E2E_OPENROUTER_API_KEY" as "openrouter" of kind "api-key"
        And a project called "live" of class "guarded" with a file in it
        And a terminal on the machine
        When I run "porelo task start shell --project live --repository live --agent omp --provider openrouter --attach shell --clearance deny"
        And I wait for the shell inside the container
        Then the terminal shows "token"
        And the terminal does not show the value of "PORELO_E2E_OPENROUTER_API_KEY"
        When I run "omp --print --mode json --model ${PORELO_E2E_MODEL} 'Reply with exactly the word PORELOLIVE and nothing else.'"
        Then within 240 seconds the terminal shows "PORELOLIVE"
        When I run "env"
        Then the terminal shows "OPENROUTER_API_KEY="
        And the terminal does not show the value of "PORELO_E2E_OPENROUTER_API_KEY"
        When I run "exit"
        Then the terminal shows "ready$"
        # The start names its container; the task is removed by its own name, never one built from that rule.
        And the terminal shows "container porelo-"
        When a script runs "porelo task remove shell --force"
        Then it exits zero

    @slow
    Scenario: a task nobody attaches to answers through the broker, and the credential is nowhere in it
        # What a script sees rather than a person: the prompt goes in as the task's own command, and
        # the environment, the logs and the broker are asked afterwards rather than looked at. Oh My Pi
        # starts without a provider named; the model argument picks OpenRouter.
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And the vault holds the value of "PORELO_E2E_OPENROUTER_API_KEY" as "openrouter" of kind "api-key"
        And a project called "broker" of class "guarded" with a file in it
        When a task is started in "broker" for the "omp" agent and left running
        And the task's container runs:
            """
            timeout 240 omp --print --mode json --model "${PORELO_E2E_MODEL}" "Reply with exactly the word PORELOLIVE and nothing else."
            """
        Then its output contains "PORELOLIVE"
        And the task's container environment does not contain the value of "PORELO_E2E_OPENROUTER_API_KEY"
        And no log the task left contains the value of "PORELO_E2E_OPENROUTER_API_KEY"
        And the task's broker saw a request
        When a script runs "porelo project remove broker --force"
        Then it exits zero

    @slow
    Scenario: a person's fresh task reaches work without being asked anything
        # "Reached work, and nothing came first" rather than "the dialogs we know about are absent": a
        # release that adds a question fails this the day it arrives. The agent declares what being at
        # work looks like; the kit types nothing and waits for it.
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And the vault holds the value of "PORELO_E2E_OPENROUTER_API_KEY" as "openrouter" of kind "api-key"
        And a project called "ready" of class "guarded" with a file in it
        And a terminal on the machine
        When I run "porelo task start ready --project ready --repository ready --agent omp --provider openrouter --clearance deny"
        Then the "omp" agent in task "ready" of "ready" reaches work without being asked anything
        When a script runs "porelo project remove ready --force"
        Then it exits zero

    @slow
    Scenario: a task nobody is watching ends rather than waiting on a question
        # A question in a run nobody watches is a run that never ends. The kit stops it at the bound
        # and fails, instead of letting the suite hang with nothing to report.
        # The bound measures the unattended run, not the download of the agent's CLI: the task "warm" builds the
        # project's image first, and a shell task gives the agent no prompt. A start killed while it
        # builds leaves its task behind, which would refuse the project's removal in the next take, so both are
        # cleared first.
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And the vault holds the value of "PORELO_E2E_OPENROUTER_API_KEY" as "openrouter" of kind "api-key"
        When a script runs "porelo task remove porelo-unwatched_unwatched --force && porelo task remove porelo-unwatched_warm --force"
        Then it exits zero
        Given a project called "unwatched" of class "guarded" with a file in it
        When a script runs "timeout -k 10 600 porelo task start warm --project unwatched --repository unwatched --agent omp --provider openrouter --attach shell --detach --clearance deny"
        Then it exits zero
        When a script runs "porelo task remove porelo-unwatched_warm --force"
        Then it exits zero
        When a task nobody is watching is started in "unwatched" for the "omp" agent and ends within 120 seconds
        And a script runs "porelo project remove unwatched --force"
        Then it exits zero

    @slow
    Scenario: a task whose provider refuses its key says it ended with an error
        # The agent reads its own end and Porelo's task status says it. A key OpenRouter does not know is
        # refused, so the run stops before its end; the key is fixed in the pom, so it is never a real one.
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And the vault holds the value of "PORELO_E2E_REFUSED_KEY" as "openrouter" of kind "api-key"
        And a project called "refused" of class "guarded" with a file in it
        When a script runs "timeout 300 porelo task start refused --project refused --repository refused --agent omp --provider openrouter --model ${PORELO_E2E_MODEL} --prompt 'Reply with OK only.'"
        # The start returns while the agent still runs; its end shows once the agent has written it.
        And a script runs "for i in $(seq 60); do porelo task status refused --json | python3 -c 'import json, sys; sys.exit(0 if \"agentEnded\" in json.load(sys.stdin) else 1)' && break; sleep 5; done"
        When a script runs "porelo task status refused --json"
        Then its JSON answer has "agentEnded.finished" equal to "false"
        And its JSON answer has "agentEnded.source" equal to "provider"
        When a script runs "porelo project remove refused --force"
        Then it exits zero

    @slow
    Scenario: a task's agent is told how its mailbox works
        # Porelo puts the agent's declared instructions arguments on its start, with the guide's path. Asked
        # without a tool, only the guide in its system prompt can say where its new messages arrive. The
        # answer is read from the text of the agent's own messages in its log, never from a tool's result
        # or its thinking, and a run in which any tool ran prints no answer at all.
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And the vault holds the value of "PORELO_E2E_OPENROUTER_API_KEY" as "openrouter" of kind "api-key"
        And a project called "mailbox" of class "guarded" with a file in it
        When a script runs "timeout 300 porelo task start mailbox --project mailbox --repository mailbox --agent omp --provider openrouter --model ${PORELO_E2E_MODEL} --prompt 'Without using any tool: in which directory do new messages for you arrive? Reply with its absolute path only.'"
        And a script runs "for i in $(seq 60); do porelo task status mailbox --json | python3 -c 'import json, sys; sys.exit(0 if \"agentEnded\" in json.load(sys.stdin) else 1)' && break; sleep 5; done; LOG=/run/user/$(id -u)/porelo/\"$(porelo task status mailbox --json | python3 -c 'import json, sys; print(json.load(sys.stdin)[\"container\"])')\"/task.log; if grep -q '\"type\":\"tool_execution_start\"' \"$LOG\"; then echo 'a tool ran, so the answer is not the guide alone'; else grep '\"type\":\"message_end\"' \"$LOG\" | grep '\"role\":\"assistant\"' | grep -o '\"type\":\"text\",\"text\":\"[^\"]*'; fi"
        Then its output contains "/run/porelo/mail/inbox/new"
        When a script runs "porelo project remove mailbox --force"
        Then it exits zero

    @slow
    Scenario: of what Oh My Pi holds only an API key is taken over, and a task answers with it
        # A copy of a sign-in shares it with Oh My Pi's own session and could not be renewed, so Porelo takes over keys only
        # and names the way to sign in. The OpenRouter key is the real one, so a task proves the imported record is
        # lent; the two sign-ins are stand-ins that reach no provider.
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And a project called "imported" of class "guarded" with a file in it
        When a script runs:
            """
            mkdir -p "$PORELO_VAULT.omp-import"
            cat > "$PORELO_VAULT.omp-import/write.py" <<'PY'
            import json, os, pathlib, sqlite3, sys
            path = pathlib.Path(sys.argv[1]) / "agent.db"
            db = sqlite3.connect(path)
            db.executescript('''
            CREATE TABLE auth_credentials (id INTEGER PRIMARY KEY AUTOINCREMENT, provider TEXT NOT NULL,
                credential_type TEXT NOT NULL, data TEXT NOT NULL, disabled_cause TEXT DEFAULT NULL,
                identity_key TEXT DEFAULT NULL,
                created_at INTEGER NOT NULL DEFAULT (CAST(strftime('%s','now') AS INTEGER)),
                updated_at INTEGER NOT NULL DEFAULT (CAST(strftime('%s','now') AS INTEGER)));
            CREATE TABLE auth_schema_version (id INTEGER PRIMARY KEY CHECK (id = 1), version INTEGER NOT NULL);
            INSERT INTO auth_schema_version(id, version) VALUES (1, 8);
            ''')
            rows = [("openrouter", "api_key", {"key": sys.stdin.read().strip()}),
                    ("anthropic", "oauth", {"access": "stand-in-access-token", "refresh": "stand-in-refresh-token",
                                            "expires": 4102444800000}),
                    ("github-copilot", "oauth", {"access": "stand-in-session-token", "refresh": "stand-in-github-token",
                                                 "expires": 4102444800000})]
            db.executemany("INSERT INTO auth_credentials(provider, credential_type, data) VALUES (?, ?, ?)",
                           [(p, t, json.dumps(d)) for p, t, d in rows])
            db.commit()
            db.close()
            PY
            cat > "$PORELO_VAULT.omp-import/import.sh" <<'SH'
            umask 077
            dir="$PORELO_VAULT.omp-import"
            trap 'rm -r "$dir"' EXIT
            python3 "$dir/write.py" "$dir" || exit 1
            porelo vault import omp --config-dir "$dir" --provider openrouter || exit 1
            before=$(porelo credentials list --json) || exit 1
            for provider in anthropic github-copilot; do
                code=0; said=$(porelo vault import omp --config-dir "$dir" --provider "$provider" 2>&1) || code=$?
                # Joined to one line, so a fold in the refusal does not matter.
                said=$(printf %s "$said" | tr -s '[:space:]' ' ')
                echo "$provider exit $code: $said"
                [ "$provider" = anthropic ] && anthropic=$said
            done
            after=$(porelo credentials list --json) || exit 1
            [ "$after" = "$before" ] && echo "no sign-in was stored" || echo "a sign-in was stored"
            # Which way there is depends on the machine: only Claude Code's adapter signs in to Anthropic.
            agents=$(porelo agents --json) || exit 1
            if printf %s "$agents" | python3 -c 'import json, sys; sys.exit(not any(a["name"] == "claude" for a in json.load(sys.stdin)["agents"]))'; then
                way="porelo vault login claude"
            else
                way="no installed agent signs in to"
            fi
            case "$anthropic" in *"$way"*) echo "the way to Anthropic is named" ;; *) echo "expected for Anthropic: $way" ;; esac
            SH
            """
        And a script runs "bash \"$PORELO_VAULT.omp-import/import.sh\"" with the value of "PORELO_E2E_OPENROUTER_API_KEY" on standard input
        Then it exits zero
        And its output does not contain the value of "PORELO_E2E_OPENROUTER_API_KEY"
        And its output has a line matching "anthropic exit [1-9][0-9]*: .*cannot be renewed.*"
        And its output contains "the way to Anthropic is named"
        And its output has a line matching "github-copilot exit [1-9][0-9]*: (?=.*cannot be renewed)(?=.*porelo vault authorize github-copilot).*"
        And its output contains "no sign-in was stored"
        And its output does not contain "stand-in-access-token"
        And its output does not contain "stand-in-refresh-token"
        And its output does not contain "stand-in-session-token"
        And its output does not contain "stand-in-github-token"
        And its output does not contain "api.anthropic.com/v1/oauth"
        And its output does not contain "9d1c250a-e61b-44d9-88ed-5944d1962f5e"
        And its output does not contain "--force"
        When a script runs "test ! -e \"$PORELO_VAULT.omp-import\" && porelo credentials list --json | python3 -c 'import json, sys; text = sys.stdin.read(); print(text); [print(\"record\", e[\"name\"], e[\"type\"], e[\"for\"][\"adapter\"]) for e in json.loads(text)]'"
        Then it exits zero
        And its output has a line matching "record openrouter-api-key api-key openrouter"
        And its output does not contain the value of "PORELO_E2E_OPENROUTER_API_KEY"
        When a task is started in "imported" for the "omp" agent and left running
        And the task's container runs:
            """
            timeout 240 omp --print --mode json --model "${PORELO_E2E_MODEL}" "Reply with exactly the word PORELOLIVE and nothing else."
            """
        Then its output contains "PORELOLIVE"
        And the task's container environment does not contain the value of "PORELO_E2E_OPENROUTER_API_KEY"
        And the task's broker saw a request
        When a script runs "porelo project remove imported --force"
        Then it exits zero
