package com.futshadow.api.shared.http.config;

import java.time.Duration;

public record TimeoutConfiguration(
        Duration ttl, // maximum lifetime of a connection, independent of idle time
        Duration connect, // time to establish a new connection
        Duration connectionRequest, // time to wait for a free connection on the pool
        Duration response, // max wait for response/data during the HTTP exchange; not a total request deadline
        Duration idleTimeout, // time for an idle connection to become no longer eligible for reuse
        Duration idleEviction // proactively removes idle connections from the pool
) {
}
