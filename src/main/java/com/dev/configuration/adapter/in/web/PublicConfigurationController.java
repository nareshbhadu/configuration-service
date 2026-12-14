package com.dev.configuration.adapter.in.web;

import com.dev.configuration.application.model.PublicConfigResult;
import com.dev.configuration.application.usecases.query.dto.GetPublicConfigQuery;
import com.dev.configuration.application.usecases.query.GetPublicConfigUseCase;
import com.dev.configuration.domain.RequestContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/config")
public class PublicConfigurationController {

    private final ContextFactory contextFactory;
    private final GetPublicConfigUseCase getPublicConfigUseCase;

    public PublicConfigurationController(
            ContextFactory contextFactory,
            GetPublicConfigUseCase getPublicConfigUseCase
    ) {
        this.contextFactory = contextFactory;
        this.getPublicConfigUseCase = getPublicConfigUseCase;
    }

    @GetMapping("/{name}")
    public ResponseEntity<JsonNode> getPublicConfiguration(
            @PathVariable String name,
            @RequestParam Map<String, String> params,
            @RequestHeader Map<String, String> headers,
            @RequestHeader(value = "If-None-Match", required = false) String ifNoneMatch
    ) {
        RequestContext context = contextFactory.fromRequest(params, headers);
        PublicConfigResult result = getPublicConfigUseCase.execute(
                new GetPublicConfigQuery(name, context, ifNoneMatch)
        );

        if (!result.modified()) {
            ResponseEntity.BodyBuilder notModified = ResponseEntity.status(HttpStatus.NOT_MODIFIED);
            if (result.etag() != null) {
                notModified.header(HttpHeaders.ETAG, result.etag());
            }
            return notModified.build();
        }

        ResponseEntity.BodyBuilder ok = ResponseEntity.ok();
        if (result.etag() != null) {
            ok.header(HttpHeaders.ETAG, result.etag());
        }
        return ok.body(result.body());
    }
}
