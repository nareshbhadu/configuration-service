package com.dev.configuration.application.port;

import java.time.Instant;

public interface ClockPort {

    Instant now();
}
