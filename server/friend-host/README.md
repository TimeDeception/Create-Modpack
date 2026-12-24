# Hosting the Codex for Knowledge playtest server

This runs the server in Docker on a Linux machine. It builds itself from the
same `.mrpack` file the players import, so the server and players always have
the same mods. Friends connect over the internet through a free playit.gg tunnel:
no router changes needed.

You need:
- **RAM:** 8 GB or more. The server uses 4 GB; set `MEMORY=3G` on an 8 GB laptop.
- **Disk:** about 2 GB free.
- **Files:** `CodexForKnowledge-1.0.0-beta.2-client.mrpack` and this kit (this README, `compose.yaml`, `env.example`, an empty `modpack/` folder).

## 1. Install Docker (once)

Follow https://docs.docker.com/engine/install/ for your distro. You need Docker and its
`docker compose` plugin; Docker Desktop includes both. Check with:

```sh
docker compose version
```

If `docker` says "permission denied", either put `sudo` in front of each command, or run
`sudo usermod -aG docker $USER` once, then log out and back in.

## 2. Set up the server (once)

1. Unzip the kit, for example to `~/codex-server`, and `cd` into it.
2. Put the `.mrpack` file into the `modpack/` folder. Don't unzip it.
3. Create your settings file:
   ```sh
   cp env.example .env
   nano .env
   ```
   - **`EULA`:** read https://aka.ms/MinecraftEULA. If you agree, set `EULA=TRUE`. The server won't start without it.
   - **`MODPACK`:** the exact file name of the `.mrpack` in `modpack/`.
   - **`MEMORY`:** `4G`, or `3G` on an 8 GB laptop.
   - **`OPS`:** your Minecraft name. Ops can use the admin commands.
   - **`WHITELIST`:** everyone's Minecraft names, comma-separated, e.g. `Alex,Steve`. Keep the whitelist on: the playit address is public.

## 3. Start it

```sh
docker compose up -d
docker compose logs -f
```

The first start downloads the server and about 180 mods. That takes a few minutes.
The server is ready when the log shows `Done (…s)! For help, type "help"`. Press
**Ctrl+C** to stop watching the log; the server keeps running.

- **Stop:** `docker compose down`.
- **Start again:** `docker compose up -d`. After a reboot it starts by itself (unless you ran `down`).
- **Console** (whitelist, op, say): `docker attach codex-for-knowledge`, type commands with no `/`, then press **Ctrl+P, Ctrl+Q** to leave. **Ctrl+C** here would stop the server.
- **The world, configs and logs** are in `./data`. Back up that folder to keep the world.

## 4. Let friends in with playit.gg

1. Make a free account at https://playit.gg and install the agent for Linux from
   https://playit.gg/download.
2. Run `playit` in a terminal. It prints a link: open it and sign in to claim this machine.
3. On the playit.gg website, add a tunnel:
   - **Type:** **Minecraft Java**
   - **Local address:** `127.0.0.1`
   - **Local port:** `25565`
4. playit shows an address like `something.joinmc.link`. Send that to the players.
5. Keep `playit` running while people play. The download page also explains how to run it
   as a background service.

You can join on the same laptop with `localhost`, or from your local network with the laptop's IP.

## 5. Updating to a new build

1. Put the new `.mrpack` in `modpack/`.
2. Change `MODPACK` in `.env` to the new file name.
3. Run `docker compose up -d`.

The mods are swapped automatically, and the world in `./data` is kept. Every player must
import the same new `.mrpack`.

## If something goes wrong

- **"Read https://aka.ms/MinecraftEULA then set EULA=TRUE":** set it in `.env` (step 2).
- **The server stops during the first start:** run `docker compose logs | tail -50` and send the output to the pack author.
- **A player gets "mod mismatch" when joining:** they're on a different build than the server. Everyone needs the same `.mrpack`.
- **Lag or "Can't keep up!":** lower `VIEW_DISTANCE` in `compose.yaml` (8 → 6), then run `docker compose up -d`.
