package com.dev.configuration.application.service;

import com.dev.configuration.domain.RequestContext;
import com.dev.configuration.domain.VersionId;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;

@Service
public class EtagCalculator {

    private static final String SHA_1 = "SHA-1";

    public String calculate(VersionId versionId, RequestContext context) {
        Objects.requireNonNull(versionId, "versionId must not be null");
        RequestContext effectiveContext = context == null ? RequestContext.empty() : context;

        MessageDigest digest = createSha1Digest();
        digest.update(versionId.getValue().getBytes(StandardCharsets.UTF_8));

        effectiveContext.getValues().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> digest.update(
                        ("\n" + entry.getKey() + "\n" + entry.getValue()).getBytes(StandardCharsets.UTF_8)));

        return HexFormat.of().formatHex(digest.digest());
    }

    public boolean matches(String calculatedEtag, String ifNoneMatch) {
        if (calculatedEtag == null || ifNoneMatch == null || ifNoneMatch.isBlank()) {
            return false;
        }
        String normalized = ifNoneMatch.trim();
        if (normalized.startsWith("\"") && normalized.endsWith("\"") && normalized.length() >= 2) {
            normalized = normalized.substring(1, normalized.length() - 1);
        }
        return calculatedEtag.equals(normalized);
    }

    private MessageDigest createSha1Digest() {
        try {
            return MessageDigest.getInstance(SHA_1);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 algorithm not available", e);
        }
    }
}
