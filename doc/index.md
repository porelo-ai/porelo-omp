# Oh My Pi for Porelo

Runs [Oh My Pi](https://github.com/can1357/oh-my-pi) (`omp`) inside
[Porelo](https://github.com/porelo-ai/porelo).

- **A hardened container per task**, reaching only what it needs.
- **Your credential stays on the machine**; the task never holds it.
- **Its work waits for your review.**
- **Oh My Pi, not [Pi](https://github.com/earendil-works/pi)**, which
  [porelo-pi](https://github.com/porelo-ai/porelo-pi) adapts.

Store your OpenRouter API key once, then give Oh My Pi a repository to work on:

```
porelo vault put openrouter --type api-key
porelo project default add <address>
porelo task start <name> -p default -r <repository> --agent omp
```

## Install

Set Porelo's package repository up once, as Porelo's
[getting started](https://github.com/porelo-ai/porelo/blob/main/doc/getting-started.md) describes,
then:

```
sudo apt install porelo-agent-omp      # or: sudo dnf install porelo-agent-omp
```

Setting a machine up from Porelo's interface offers it too. `porelo agents` lists it at once; nothing
has to be registered. It installs beside `porelo-agent-pi` without a shared file.

## How it works

- **The package is the adapter only:** Oh My Pi itself, one 200 MB binary, is fetched into the task's
  image at a pinned version and checked against its digest.
- **The task never holds your credential:** it gets a token that works for this task only, and
  Porelo's broker swaps the real credential in on the way out.
- **The task reaches its provider only**; nothing else resolves.

- Using it: [sign in, start a task and more](using.md).
- In detail: [how it works inside](details.md).
- Why it works the way it does: [the decisions](https://github.com/porelo-ai/porelo-omp/blob/main/doc/decisions.md).
