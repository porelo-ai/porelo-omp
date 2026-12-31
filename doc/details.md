# Oh My Pi for Porelo in detail

## What the agent describes

Oh My Pi describes its agent service under the Agent contract, version 8.0, naming every function it
answers and the credential kinds it takes (`api-key`, `oauth`, `access-token`), so Porelo calls only
supported functions and lends only credentials the adapter accepts.

The functions are `definition`, `build-command`, `extract-credential`, `find`, `container-setup`,
`format-log`, `ended`, `tool-events`, `image-layer`, `headless` and `read-usage`. The definition is read through
`definition`; the describe names the adapter, its services, their contract versions, credential kinds
and functions.

Both packages depend, beside `porelo`, on `porelo-agent-protocol` 8, the major of the Agent contract
this adapter describes: Porelo refuses a major it does not speak, older or newer.

## The GitHub Copilot grant

- **Whose app you grant:** the one Oh My Pi itself signs in with on github.com, `Ov23li8tweQw6odWQebz`,
  which its source calls the OpenCode OAuth app, chosen for its narrow `read:user` consent. That is the
  source's word, not verified with GitHub.
- **A GitHub Enterprise host is not offered:** Oh My Pi uses another app there, GitHub's own Copilot CLI
  client, and Porelo grants only what the adapter declares.
- **Withdrawing it:** on GitHub under Settings → Applications → Authorized OAuth Apps.
- **Oh My Pi's other `/login` services are not brokered.**

## Importing an API key

- **`porelo vault import omp --provider <provider>` copies the API key Oh My Pi holds for one provider** as that
  provider's `api-key` record; the key an OpenRouter sign-in ends in is one too.
- **An Anthropic subscription or a GitHub Copilot sign-in is not copied:** it stays Oh My Pi's own session, and a copy
  of it could not be renewed. The import stores nothing and names the way to sign in.
- **For GitHub Copilot** that is `porelo vault authorize github-copilot`; **for Anthropic** the login of an installed
  agent that signs in to it, such as `porelo vault login claude`. The record is the provider's, so Oh My Pi uses it too.

## Models

- **`z-ai/glm-4.6` cannot send a message with Oh My Pi:** the JSON a `write` call carries arrives cut off at
  its first `":`, and the model tries again until the task ends.
- **`z-ai/glm-5.3-flash` sends it whole.**

## Stopping a task

- **Oh My Pi draws its answer before its turn ends and writes the session only at the turn's end**:
  measured on 18.11.0, up to 6 s later.
- **A task stopped in between has no conversation to continue:** `porelo task status` shows no session
  line, and the next start begins a new conversation.
- **That is Oh My Pi's own timing**, not something Porelo dropped.

## What the task holds

- **Not your credential.** The container gets a token that works for this task only, in
  `.omp/agent/models.yml` in the home.
- **Porelo's broker swaps the real credential in** on the way out.

## What the task reaches

- **Reachable:** the task's provider only (`openrouter.ai`, or `api.githubcopilot.com` with
  `--provider github-copilot`). Oh My Pi needs no host of its own to start.
- **Refused on purpose:** its model catalogue, model lists of providers the task has no credential for,
  and `registry.npmjs.org`. It works without them.
- **Nothing else resolves.**

`porelo agents --verbose` shows all of it for the installed version.

## Python eval

- **It needs `python3` in the task's image.** The image Porelo builds has it, where the base has a package
  manager.
- **`omp setup python --check`** in the task says "Python execution is ready".
- **A project whose own image lacks it** gets Oh My Pi's notice at start, and eval runs JavaScript only.

## The task's usage

Porelo's broker sees every request the task sends its provider and every answer, and counts what each answer
reports, with the model and the tools called. It reads no provider's format itself. The adapter declares which
requests generate, and reads each answer with `read-usage`, from what the broker saw, never from the agent's own
output. Oh My Pi speaks Responses, and Chat Completions, Messages or Gemini's generateContent where its
provider takes no other. Messages report input, cache reads and writes, and output, with no reasoning count; the other three report input, cache reads,
output and reasoning, with no cache writes.
`porelo task status <task>` shows the sums.

## The broker's log

`vault.log` in `/run/user/<uid>/porelo/<container>/` logs every request of the task that reached the broker;
one that never arrived leaves no line there, and only Oh My Pi's own output says why. A `401 from the
provider` means the request reached the provider, which refused the credential. Every message and what to do
about it: [when it does not work](using.md#when-it-does-not-work).

Why it works the way it does:
[the decisions](https://github.com/porelo-ai/porelo-omp/blob/main/doc/decisions.md).
