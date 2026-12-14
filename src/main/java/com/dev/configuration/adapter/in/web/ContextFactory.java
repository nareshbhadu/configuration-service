package com.dev.configuration.adapter.in.web;

import com.dev.configuration.domain.RequestContext;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ContextFactory {

    public static final int MAX_QUERY_PARAMS = 50;
    public static final String CONTEXT_PARAM_PREFIX = "context_";
    public static final String DEFAULT_CLIENT_ID = "Web";
    public static final String DEFAULT_CLIENT_VERSION = "*";

    public static final String KEY_CLIENT_ID = "client-id";
    public static final String KEY_CLIENT_VERSION = "client-version";
    public static final String KEY_PLATFORM = "platform";
    public static final String KEY_SITECODE = "sitecode";
    public static final String KEY_LANGUAGE = "language";

    private static final Map<String, String> HEADER_TO_CONTEXT_KEY = Map.of(
            "x-client-id", KEY_CLIENT_ID,
            "x-client-version", KEY_CLIENT_VERSION,
            "x-platform", KEY_PLATFORM,
            "x-sitecode", KEY_SITECODE,
            "accept-language", KEY_LANGUAGE
    );

    private static final Pattern UA_PLATFORM_WITH_VERSION = Pattern.compile(
            "(?i)\\b(ios|iphone|android)(?:\\s+os)?[/\\s_-]+(\\d+(?:[._]\\d+)*)"
    );

    private static final Pattern UA_PLATFORM_ONLY = Pattern.compile(
            "(?i)\\b(ios|iphone|android)\\b"
    );

    public RequestContext fromRequest(Map<String, String> queryParams, Map<String, String> headers) {
        Map<String, String> safeParams = queryParams == null ? Map.of() : queryParams;
        if (safeParams.size() >= MAX_QUERY_PARAMS) {
            throw new IllegalArgumentException(
                    "Too many query parameters: %d (must be fewer than %d)".formatted(safeParams.size(), MAX_QUERY_PARAMS)
            );
        }

        Map<String, String> normalizedHeaders = normalizeHeaders(headers);
        Map<String, String> context = new LinkedHashMap<>();

        for (Map.Entry<String, String> mapping : HEADER_TO_CONTEXT_KEY.entrySet()) {
            String value = normalizedHeaders.get(mapping.getKey());
            if (isNonBlank(value)) {
                context.put(mapping.getValue(), value.trim());
            }
        }

        for (Map.Entry<String, String> entry : safeParams.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            if (key != null && key.startsWith(CONTEXT_PARAM_PREFIX) && isNonBlank(value)) {
                String strippedKey = key.substring(CONTEXT_PARAM_PREFIX.length());
                if (isNonBlank(strippedKey)) {
                    context.put(strippedKey, value.trim());
                }
            }
        }

        applyClientFallbacks(context, safeParams, normalizedHeaders.get("user-agent"));

        return RequestContext.of(context);
    }

    private void applyClientFallbacks(
            Map<String, String> context,
            Map<String, String> params,
            String userAgent
    ) {
        if (!isNonBlank(context.get(KEY_CLIENT_ID))) {
            String clientIdParam = params.get("clientId");
            if (isNonBlank(clientIdParam)) {
                context.put(KEY_CLIENT_ID, clientIdParam.trim());
            }
        }

        if (!isNonBlank(context.get(KEY_CLIENT_VERSION))) {
            String clientVersionParam = params.get("clientVersion");
            if (isNonBlank(clientVersionParam)) {
                context.put(KEY_CLIENT_VERSION, clientVersionParam.trim());
            }
        }

        boolean missingClientId = !isNonBlank(context.get(KEY_CLIENT_ID));
        boolean missingClientVersion = !isNonBlank(context.get(KEY_CLIENT_VERSION));

        if ((missingClientId || missingClientVersion) && isNonBlank(userAgent)) {
            Matcher versionedMatcher = UA_PLATFORM_WITH_VERSION.matcher(userAgent);
            if (versionedMatcher.find()) {
                if (missingClientId) {
                    context.put(KEY_CLIENT_ID, normalizePlatform(versionedMatcher.group(1)));
                }
                if (missingClientVersion) {
                    context.put(KEY_CLIENT_VERSION, versionedMatcher.group(2).replace('_', '.'));
                }
            } else if (missingClientId) {
                Matcher platformMatcher = UA_PLATFORM_ONLY.matcher(userAgent);
                if (platformMatcher.find()) {
                    context.put(KEY_CLIENT_ID, normalizePlatform(platformMatcher.group(1)));
                }
            }
        }

        if (!isNonBlank(context.get(KEY_CLIENT_ID))) {
            context.put(KEY_CLIENT_ID, DEFAULT_CLIENT_ID);
        }
        if (!isNonBlank(context.get(KEY_CLIENT_VERSION))) {
            context.put(KEY_CLIENT_VERSION, DEFAULT_CLIENT_VERSION);
        }
    }

    private static Map<String, String> normalizeHeaders(Map<String, String> headers) {
        if (headers == null || headers.isEmpty()) {
            return Map.of();
        }
        Map<String, String> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                normalized.put(entry.getKey().toLowerCase(Locale.ROOT), entry.getValue());
            }
        }
        return normalized;
    }

    private static String normalizePlatform(String rawPlatform) {
        String lower = rawPlatform.toLowerCase(Locale.ROOT);
        return "iphone".equals(lower) ? "ios" : lower;
    }

    private static boolean isNonBlank(String value) {
        return value != null && !value.isBlank();
    }
}
