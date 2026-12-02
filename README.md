# GymQueue

Client-server app for booking people on gym workouts.
If workout is full, user goes to the waiting list. When somebody cancels,
first person from waiting list goes to the hall automatically.
Last action can be undone (Undo).

## Project structure

Maven multi-module project:

```
Grija/
├── pom.xml          parent pom
├── common/          shared models: User, Workout, UndoAction
├── server/          socket server + business logic + MySQL
│   └── src/main/java/grija/com/
│       ├── dao/                 DatabaseConnection (HikariCP pool)
│       │   └── daoIMPL/         GymRepository (all SQL queries)
│       ├── service/             GymService (enroll, cancel, waiting list, undo)
│       └── network/             Server (main class, port 8080)
└── client/          JavaFX desktop client
    └── src/main/java/grija/com/
        ├── app/                 GymFxApp, Launcher (main class)
        ├── GymSocketClient
        └── WorkoutRow
```

## Used patterns and structures

- **Builder** – `User`, `Workout`
- **Singleton** – `GymService` (one shared queue and undo stack for all clients),
  `DatabaseConnection` (one connection pool)
- **Queue (FIFO)** – waiting list, `ArrayDeque<User>` for every workout
- **Stack (LIFO)** – undo history, `ArrayDeque<UndoAction>`

## Requirements

- Java 17 or newer
- Maven 3.8+
- MySQL 8

## Setup

1. Clone the repo

   ```bash
   git clone https://github.com/YOUR_NAME/gym-queue.git
   cd gym-queue
   ```

2. Create database (tables + some test workouts)

   ```bash
   mysql -u root -p < server/src/main/resources/schema.sql
   ```

3. Put your MySQL login and password in
   `server/src/main/java/grija/com/dao/DatabaseConnection.java`

   ```java
   private static final String USER = "root";
   private static final String PASSWORD = "your_password";
   ```

## Build

From the root folder:

```bash
mvn clean install
```

## Run

Start server first, then client.

**Server**

```bash
mvn -pl server exec:java -Dexec.mainClass=grija.com.network.Server
```

or in IntelliJ: run `main` in `server/.../network/Server.java`

**Client**

In IntelliJ run `main` in `client/.../app/Launcher.java`.
You can start several clients at the same time.

## Server commands

Client talks with server by text commands over socket (port 8080).
You can also test it without client: `telnet localhost 8080` or `nc localhost 8080`

| Command | What it does |
|---|---|
| `HELP` | list of commands |
| `REGISTER <name> <email> <pass>` | add new user |
| `USERS` | all users |
| `LIST` | all workouts with free places and waiting count |
| `DETAILS <workoutId>` | who is in hall and who is waiting |
| `ENROLL <userId> <workoutId>` | book user on workout (or waiting list if full) |
| `CANCEL <userId> <workoutId>` | cancel booking |
| `UNDO` | undo last enroll or cancel |
| `EXIT` | close connection |