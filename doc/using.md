# Using Oh My Pi

## Sign in with an OpenRouter API key

You want Oh My Pi to work through OpenRouter, its default provider.

1. Run `porelo vault put openrouter --type api-key`.
2. Type the key. It is not shown.

Another agent that reaches OpenRouter uses the same entry.

## Sign in with GitHub Copilot

You want Oh My Pi to work with your GitHub Copilot subscription.

1. Run `porelo vault authorize github-copilot`.
2. Open the link it shows in any browser.
3. Enter the code it shows.
4. Start tasks with `--provider github-copilot`.

You grant it once on this machine. Which app you grant, and how to withdraw the grant:
[in detail](details.md#the-github-copilot-grant).

## Start a task

You want Oh My Pi to work on one of your repositories.

```
porelo project default add <address>
porelo task start <name> -p default -r <repository> --agent omp
```

- **The address** is where the repository is cloned from and where its approved work goes.
- **The name after `-r`** is shown by `porelo project default list`.
- **Inside a checkout**, `porelo task start` adds that checkout's repository by itself.
- **A bare `--model`** goes to the task's provider.
- **No project file is needed.** A project of your own, with a `project.yml`, is for settings beyond that.

## Stop a task

You want to stop a task and continue the conversation later.

1. Wait until Oh My Pi's prompt is back, or the status line's spinner has gone.
2. Run `porelo task stop`.

Stopped sooner, the next start may begin a new conversation. Why: [in detail](details.md#stopping-a-task).

## See what a task may reach

You want to know which hosts Oh My Pi can reach from its task.

```
porelo agents --verbose
```

It lists them for the installed version.

## When it does not work

You want to know why Oh My Pi gets no answer.

1. Open `vault.log` in `/run/user/<uid>/porelo/<container>/`. It logs every request of the task.
2. Find the message in this table:

| What it says | What to do |
|---|---|
| `401 from the provider` | The provider refused the credential: it is wrong, out of credit, or a Copilot grant was revoked at GitHub. Store or grant it again. |
| `401 token not accepted` | A request came without this task's token. |
| `401 this task's token expired at …` | The task outlived `--token-hours`. Start it with a longer one. |
| `503` | The vault is locked or the entry was removed. Run `porelo vault unlock`. |
| no `request` line at all | Oh My Pi never reached the broker. Check that `upstream` at the top of the log names the provider you meant, and read what Oh My Pi itself printed. |

A model that keeps trying to send the same message: see [models](details.md#models).

In detail: [the Copilot grant, models and what a task reaches](details.md).
