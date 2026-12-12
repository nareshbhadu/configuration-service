package com.dev.configuration.adapter.in.web;

import com.dev.configuration.domain.RequestContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ContextFactoryTest {

    private ContextFactory contextFactory;

    @BeforeEach
    void setUp() {
        contextFactory = new ContextFactory();
    }

    @Test
    void mapsNeutralHeadersCaseInsensitively() {
        Map<String, String> headers = Map.of(
                "X-Client-Id", "ios",
                "x-CLIENT-version", "4.2.1",
                "X-Platform", "mobile",
                "x-sitecode", "in",
                "Accept-Language", "en-US"
        );

        RequestContext context = contextFactory.fromRequest(Map.of(), headers);

        assertThat(context.get("client-id")).contains("ios");
        assertThat(context.get("client-version")).contains("4.2.1");
        assertThat(context.get("platform")).contains("mobile");
        assertThat(context.get("sitecode")).contains("in");
        assertThat(context.get("language")).contains("en-US");
    }

    @Test
    void stripsContextPrefixFromQueryParamsAndIgnoresNonContextParams() {
        Map<String, String> params = Map.of(
                "context_sitecode", "us",
                "context_experiment", "beta",
                "context_", "ignored",
                "unrelated", "value"
        );

        RequestContext context = contextFactory.fromRequest(params, Map.of());

        assertThat(context.get("sitecode")).contains("us");
        assertThat(context.get("experiment")).contains("beta");
        assertThat(context.containsKey("")).isFalse();
        assertThat(context.containsKey("unrelated")).isFalse();
        assertThat(context.get("client-id")).contains("Web");
        assertThat(context.get("client-version")).contains("*");
    }

    @Test
    void fallsBackToClientIdAndClientVersionQueryParamsWhenHeadersMissing() {
        Map<String, String> params = Map.of(
                "clientId", "android",
                "clientVersion", "2.5.0"
        );

        RequestContext context = contextFactory.fromRequest(params, Map.of());

        assertThat(context.get("client-id")).contains("android");
        assertThat(context.get("client-version")).contains("2.5.0");
    }

    @Test
    void fallsBackToUserAgentForIphoneAndNormalizesToIos() {
        Map<String, String> headers = Map.of(
                "User-Agent", "Mozilla/5.0 (iPhone; CPU iPhone OS 16_4 like Mac OS X)"
        );

        RequestContext context = contextFactory.fromRequest(Map.of(), headers);

        assertThat(context.get("client-id")).contains("ios");
        assertThat(context.get("client-version")).contains("16.4");
    }

    @Test
    void fallsBackToUserAgentForAndroid() {
        Map<String, String> headers = Map.of(
                "User-Agent", "MyApp/1.0 (Android 14.2.0; Pixel 8)"
        );

        RequestContext context = contextFactory.fromRequest(Map.of(), headers);

        assertThat(context.get("client-id")).contains("android");
        assertThat(context.get("client-version")).contains("14.2.0");
    }

    @Test
    void fallsBackToUserAgentForIosSlashVersion() {
        Map<String, String> headers = Map.of(
                "user-agent", "iOS/3.8.1"
        );

        RequestContext context = contextFactory.fromRequest(Map.of(), headers);

        assertThat(context.get("client-id")).contains("ios");
        assertThat(context.get("client-version")).contains("3.8.1");
    }

    @Test
    void defaultsToWebAndWildcardWhenNoClientInfoPresent() {
        Map<String, String> headers = Map.of(
                "User-Agent", "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7)"
        );

        RequestContext context = contextFactory.fromRequest(Map.of(), headers);

        assertThat(context.get("client-id")).contains("Web");
        assertThat(context.get("client-version")).contains("*");
    }

    @Test
    void rejectsFiftyOrMoreQueryParams() {
        Map<String, String> params = new LinkedHashMap<>();
        for (int i = 0; i < 50; i++) {
            params.put("context_k" + i, "v" + i);
        }

        assertThatThrownBy(() -> contextFactory.fromRequest(params, Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("50");
    }

    @Test
    void allowsFortyNineQueryParams() {
        Map<String, String> params = new LinkedHashMap<>();
        for (int i = 0; i < 49; i++) {
            params.put("context_k" + i, "v" + i);
        }

        RequestContext context = contextFactory.fromRequest(params, Map.of());

        assertThat(context.get("k0")).contains("v0");
        assertThat(context.get("k48")).contains("v48");
    }
}
