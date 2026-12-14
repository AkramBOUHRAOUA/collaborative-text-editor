# Collaborative text editor

A text editor where several people can edit the same document at the same time, written in Java 21 and JavaFX on top of plain TCP sockets. Every change shows up on every connected client, and the document stays in sync across several replicated servers.

I built it with Redha Chabour for the networking course in our third year of the computer science degree at Aix-Marseille University. The course gave us the starting point (the Gradle setup and the JavaFX view); everything on the server side is ours.

## How it grew

We built it in stages, and each stage is a different server architecture that's still in the code:

- `ServerCentral` is a single server. Clients ask for the document with `GETD` and send their edits.
- `ServerCentralPush` is the same server, except it pushes every edit to all clients instead of waiting for them to ask.
- `ServerFederated` has several peer servers that forward edits to each other.
- `ServerNode` is where we ended up: one master and some peers. Peers send writes to the master, the master puts them in order and broadcasts them, and a new peer downloads the whole document when it starts.
- `ServerDispatch` listens on port 7000 and hands each new client a server address, round-robin, so the load is spread out.
- `RobotClient` is a load tester: N robots each send M random edits.

The clients talk to the servers with a small line-based protocol:

```
GETD              get the whole document (answered with LINE ... lines, then DONE)
ADDL <i> <text>   insert a line at index i
MDFL <i> <text>   replace line i
RMVL <i>          remove line i
```

The master and its peers are listed in `peers.cfg`:

```
master 127.0.0.1 8080
peer 127.0.0.1 8081
peer 127.0.0.1 8082
```

## Running it

You need JDK 21. Gradle and JavaFX are downloaded on the first run.

```bash
./start_servers.sh        # dispatcher on 7000, master on 8080, peers on 8081 and 8082
./start_clients.sh 3      # opens 3 editor windows
./test_charge.sh 5 100    # 5 robots sending 100 edits each
```

The tricky part is keeping the copies consistent. In the final version every write goes through one master, which decides the order, so all replicas apply the same edits in the same order.
