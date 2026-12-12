package com.dev.configuration.adapter.out.audit;

import com.dev.configuration.application.port.IdGenerator;
import com.dev.configuration.domain.VersionId;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class RandomVersionIdGenerator implements IdGenerator {

    private static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final int LENGTH = 32;

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public VersionId generateVersionId() {
        StringBuilder sb = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            sb.append(ALPHABET.charAt(secureRandom.nextInt(ALPHABET.length())));
        }
        return VersionId.of(sb.toString());
    }
}
