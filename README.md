# Custom Redis Server (Java)

A concurrent, in-memory key-value store built from scratch in Java, implementing the Redis Serialization Protocol (RESP).

## Features
- **TCP Server Architecture:** Handles concurrent client connections using multi-threading.
- **RESP Protocol Support:** Custom parser handling RESP arrays, simple strings, bulk strings, and null responses.
- **In-Memory Store:** Thread-safe key-value store backed by `ConcurrentHashMap`.
- **Key Expiration (TTL):** Millisecond-level TTL support via `SET key value PX <ms>` with lazy eviction.
- **Inspection & Config:** Supports `CONFIG GET` parameters and wildcard key lookups (`KEYS *`).

## Supported Commands
- `PING`
- `ECHO <message>`
- `SET <key> <value> [PX <milliseconds>]`
- `GET <key>`
- `CONFIG GET <dir|dbfilename>`
- `KEYS *`