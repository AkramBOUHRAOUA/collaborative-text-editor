# Collaborative Text Editor

A real-time collaborative text editor in **Java 21 + JavaFX**, built over raw TCP sockets. Several users edit the same document at the same time. Every change is propagated to all connected clients and kept in sync across several replicated servers.

> Networking project, 3rd year Computer Science degree (Licence 3), Aix-Marseille University.
> Authors: **Akram Bouhraoua** and **Redha Chabour**. The initial project skeleton (Gradle setup, JavaFX view) was provided by the course.

## Architecture

The project was built in stages, each one a different server architecture:

| Class | Role |
|---|---|
| `ServerCentral` | Single server. Clients pull the document (`GETD`) and send edits. |
| `ServerCentralPush` | Single server that **pushes** every edit to all connected clients. |
| `ServerFederated` | Several peer servers that forward edits to each other. |
| `ServerNode` | Master / peer replication: peers send writes to the master, which orders them and broadcasts them. New peers sync the full document on startup. |
| `ServerDispatch` | Entry point on port 7000. It gives each client a server address chosen **round-robin**, which spreads the load. |
| `RobotClient` | Load-testing client: N robots each send M random edits. |
| `GUIClient` / `ClientController` | JavaFX client. |

### Text protocol

| Command | Meaning |
|---|---|
| `GETD` | Get the whole document (answered by `LINE …` lines, then `DONE`) |
| `ADDL <i> <text>` | Insert a line at index *i* |
| `MDFL <i> <text>` | Replace line *i* |
| `RMVL <i>` | Remove line *i* |

The topology (one master and its peers) is read from `peers.cfg`:

```
master 127.0.0.1 8080
peer 127.0.0.1 8081
peer 127.0.0.1 8082
```

## Run it

Requires JDK 21. Gradle and JavaFX are downloaded automatically.

```bash
./start_servers.sh        # dispatcher (7000), master (8080), peers (8081, 8082)
./start_clients.sh 3      # opens 3 GUI clients
./test_charge.sh 5 100    # load test: 5 robots x 100 edits
```

## What I learned

- Socket programming and designing a line-based protocol
- Concurrency in the server: one thread per connection, `CopyOnWriteArrayList`
- Consistency of replicated state: a single master orders the writes
- Load balancing and load testing
