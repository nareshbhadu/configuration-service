package com.dev.configuration.application.port;

import com.dev.configuration.domain.VersionId;

public interface IdGenerator {

    VersionId generateVersionId();
}
