package com.dev.configuration.adapter.in.web;

import com.dev.configuration.adapter.in.web.dto.ConfigurationVersionResponse;
import com.dev.configuration.adapter.in.web.dto.CreateConfigurationVersionRequest;
import com.dev.configuration.adapter.in.web.dto.PagedResponse;
import com.dev.configuration.adapter.in.web.dto.PromoteVersionRequest;
import com.dev.configuration.adapter.in.web.dto.SpecOverviewResponse;
import com.dev.configuration.adapter.in.web.dto.SpecSummaryResponse;
import com.dev.configuration.adapter.in.web.dto.TimelineEntryResponse;
import com.dev.configuration.adapter.in.web.dto.UpdatePathValueRequest;
import com.dev.configuration.adapter.in.web.dto.VersionIdResponse;
import com.dev.configuration.adapter.in.web.dto.VersionOverviewResponse;
import com.dev.configuration.application.command.CreateConfigurationVersionCommandHandler;
import com.dev.configuration.application.command.PromoteVersionCommand;
import com.dev.configuration.application.command.PromoteVersionCommandHandler;
import com.dev.configuration.application.command.TombstoneConfigurationCommand;
import com.dev.configuration.application.command.TombstoneConfigurationCommandHandler;
import com.dev.configuration.application.command.UpdatePathValueCommand;
import com.dev.configuration.application.command.UpdatePathValueCommandHandler;
import com.dev.configuration.application.query.EvaluateVersionQuery;
import com.dev.configuration.application.query.EvaluateVersionQueryHandler;
import com.dev.configuration.application.query.GetSpecOverviewQuery;
import com.dev.configuration.application.query.GetSpecOverviewQueryHandler;
import com.dev.configuration.application.query.GetTimelineQuery;
import com.dev.configuration.application.query.GetTimelineQueryHandler;
import com.dev.configuration.application.query.GetVersionQuery;
import com.dev.configuration.application.query.GetVersionQueryHandler;
import com.dev.configuration.application.query.ListSpecsQuery;
import com.dev.configuration.application.query.ListSpecsQueryHandler;
import com.dev.configuration.application.query.ListVersionsQuery;
import com.dev.configuration.application.query.ListVersionsQueryHandler;
import com.dev.configuration.application.query.PagedResult;
import com.dev.configuration.application.query.SpecOverviewResult;
import com.dev.configuration.application.query.SpecSummary;
import com.dev.configuration.application.query.VersionOverview;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.RequestContext;
import com.dev.configuration.domain.TimelineEntry;
import com.dev.configuration.domain.VersionId;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/internal")
public class InternalConfigurationController {

    private final ContextFactory contextFactory;
    private final JsonMapper jsonMapper;
    private final CreateConfigurationVersionCommandHandler createVersionHandler;
    private final UpdatePathValueCommandHandler updatePathValueHandler;
    private final PromoteVersionCommandHandler promoteVersionHandler;
    private final TombstoneConfigurationCommandHandler tombstoneHandler;
    private final ListSpecsQueryHandler listSpecsHandler;
    private final GetSpecOverviewQueryHandler getSpecOverviewHandler;
    private final GetTimelineQueryHandler getTimelineHandler;
    private final ListVersionsQueryHandler listVersionsHandler;
    private final GetVersionQueryHandler getVersionHandler;
    private final EvaluateVersionQueryHandler evaluateVersionHandler;

    public InternalConfigurationController(
            ContextFactory contextFactory,
            JsonMapper jsonMapper,
            CreateConfigurationVersionCommandHandler createVersionHandler,
            UpdatePathValueCommandHandler updatePathValueHandler,
            PromoteVersionCommandHandler promoteVersionHandler,
            TombstoneConfigurationCommandHandler tombstoneHandler,
            ListSpecsQueryHandler listSpecsHandler,
            GetSpecOverviewQueryHandler getSpecOverviewHandler,
            GetTimelineQueryHandler getTimelineHandler,
            ListVersionsQueryHandler listVersionsHandler,
            GetVersionQueryHandler getVersionHandler,
            EvaluateVersionQueryHandler evaluateVersionHandler
    ) {
        this.contextFactory = contextFactory;
        this.jsonMapper = jsonMapper;
        this.createVersionHandler = createVersionHandler;
        this.updatePathValueHandler = updatePathValueHandler;
        this.promoteVersionHandler = promoteVersionHandler;
        this.tombstoneHandler = tombstoneHandler;
        this.listSpecsHandler = listSpecsHandler;
        this.getSpecOverviewHandler = getSpecOverviewHandler;
        this.getTimelineHandler = getTimelineHandler;
        this.listVersionsHandler = listVersionsHandler;
        this.getVersionHandler = getVersionHandler;
        this.evaluateVersionHandler = evaluateVersionHandler;
    }

    @GetMapping("/configuration-specs")
    public ResponseEntity<PagedResponse<SpecSummaryResponse>> listSpecs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sortBy
    ) {
        PagedResult<SpecSummary> result = listSpecsHandler.handle(new ListSpecsQuery(page, size, sortBy));
        return ResponseEntity.ok(PagedResponse.from(result, SpecSummaryResponse::from));
    }

    @GetMapping("/configuration-spec/{name}")
    public ResponseEntity<SpecOverviewResponse> getSpecOverview(@PathVariable String name) {
        SpecOverviewResult result = getSpecOverviewHandler.handle(new GetSpecOverviewQuery(name));
        return ResponseEntity.ok(SpecOverviewResponse.from(result, jsonMapper));
    }

    @GetMapping("/configuration-spec/{name}/timeline")
    public ResponseEntity<PagedResponse<TimelineEntryResponse>> getTimeline(
            @PathVariable String name,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sortBy
    ) {
        PagedResult<TimelineEntry> result = getTimelineHandler.handle(new GetTimelineQuery(name, page, size, sortBy));
        return ResponseEntity.ok(PagedResponse.from(result, TimelineEntryResponse::from));
    }

    @GetMapping("/configuration-spec/{name}/versions")
    public ResponseEntity<PagedResponse<VersionOverviewResponse>> listVersions(
            @PathVariable String name,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sortBy
    ) {
        PagedResult<VersionOverview> result = listVersionsHandler.handle(new ListVersionsQuery(name, page, size, sortBy));
        return ResponseEntity.ok(PagedResponse.from(result, VersionOverviewResponse::from));
    }

    @GetMapping("/configuration-spec/{name}/version/{versionId}")
    public ResponseEntity<ConfigurationVersionResponse> getVersion(
            @PathVariable String name,
            @PathVariable String versionId
    ) {
        ConfigurationVersion version = getVersionHandler.handle(new GetVersionQuery(name, VersionId.of(versionId)));
        return ResponseEntity.ok(ConfigurationVersionResponse.from(version, jsonMapper));
    }

    @GetMapping("/configuration-spec/{name}/version/{versionId}/evaluation")
    public ResponseEntity<JsonNode> evaluateVersion(
            @PathVariable String name,
            @PathVariable String versionId,
            @RequestParam Map<String, String> params,
            @RequestHeader Map<String, String> headers
    ) {
        RequestContext context = contextFactory.fromRequest(params, headers);
        JsonNode evaluated = evaluateVersionHandler.handle(
                new EvaluateVersionQuery(name, VersionId.of(versionId), context)
        );
        return ResponseEntity.ok(evaluated);
    }

    @PostMapping("/configuration-spec")
    public ResponseEntity<VersionIdResponse> createVersion(
            @Valid @RequestBody CreateConfigurationVersionRequest request
    ) {
        VersionId versionId = createVersionHandler.handle(request.toCommand());
        return ResponseEntity.status(HttpStatus.CREATED).body(VersionIdResponse.from(versionId));
    }

    @PutMapping("/configuration-spec/{name}/current")
    public ResponseEntity<Void> promoteVersion(
            @PathVariable String name,
            @Valid @RequestBody PromoteVersionRequest request
    ) {
        promoteVersionHandler.handle(
                new PromoteVersionCommand(name, VersionId.of(request.versionId()), request.promoter())
        );
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/configuration-spec/{name}")
    public ResponseEntity<VersionIdResponse> updatePathValue(
            @PathVariable String name,
            @Valid @RequestBody UpdatePathValueRequest request
    ) {
        VersionId versionId = updatePathValueHandler.handle(
                new UpdatePathValueCommand(
                        name,
                        request.path(),
                        request.value(),
                        request.siteCode(),
                        request.actor(),
                        request.description()
                )
        );
        return ResponseEntity.ok(VersionIdResponse.from(versionId));
    }

    @DeleteMapping("/configuration-spec/{name}")
    public ResponseEntity<Void> tombstoneConfiguration(
            @PathVariable String name,
            @RequestParam(required = false) String actor,
            @RequestHeader(value = "X-Actor", required = false) String actorHeader
    ) {
        String resolvedActor = (actor != null && !actor.isBlank())
                ? actor
                : (actorHeader != null && !actorHeader.isBlank() ? actorHeader : "system");
        tombstoneHandler.handle(new TombstoneConfigurationCommand(name, resolvedActor));
        return ResponseEntity.noContent().build();
    }
}
