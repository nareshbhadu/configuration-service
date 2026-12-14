package com.dev.configuration.adapter.in.web;

import com.dev.configuration.adapter.in.web.dto.request.CreateConfigurationVersionRequest;
import com.dev.configuration.adapter.in.web.dto.request.PromoteVersionRequest;
import com.dev.configuration.adapter.in.web.dto.request.UpdatePathValueRequest;
import com.dev.configuration.adapter.in.web.dto.response.ConfigurationVersionResponse;
import com.dev.configuration.adapter.in.web.dto.response.PagedResponse;
import com.dev.configuration.adapter.in.web.dto.response.SpecOverviewResponse;
import com.dev.configuration.adapter.in.web.dto.response.SpecSummaryResponse;
import com.dev.configuration.adapter.in.web.dto.response.TimelineEntryResponse;
import com.dev.configuration.adapter.in.web.dto.response.VersionIdResponse;
import com.dev.configuration.adapter.in.web.dto.response.VersionOverviewResponse;
import com.dev.configuration.adapter.in.web.security.SecurityPrincipalResolver;
import com.dev.configuration.application.model.PagedResult;
import com.dev.configuration.application.model.SpecOverviewResult;
import com.dev.configuration.application.model.SpecSummary;
import com.dev.configuration.application.model.VersionOverview;
import com.dev.configuration.application.usecases.command.CreateConfigurationVersionUseCase;
import com.dev.configuration.application.usecases.query.dto.EvaluateVersionQuery;
import com.dev.configuration.application.usecases.query.EvaluateVersionUseCase;
import com.dev.configuration.application.usecases.query.dto.GetSpecOverviewQuery;
import com.dev.configuration.application.usecases.query.GetSpecOverviewUseCase;
import com.dev.configuration.application.usecases.query.dto.GetTimelineQuery;
import com.dev.configuration.application.usecases.query.GetTimelineUseCase;
import com.dev.configuration.application.usecases.query.dto.GetVersionQuery;
import com.dev.configuration.application.usecases.query.GetVersionUseCase;
import com.dev.configuration.application.usecases.query.dto.ListSpecsQuery;
import com.dev.configuration.application.usecases.query.ListSpecsUseCase;
import com.dev.configuration.application.usecases.query.dto.ListVersionsQuery;
import com.dev.configuration.application.usecases.query.ListVersionsUseCase;
import com.dev.configuration.application.usecases.command.dto.PromoteVersionCommand;
import com.dev.configuration.application.usecases.command.PromoteVersionUseCase;
import com.dev.configuration.application.usecases.command.dto.TombstoneConfigurationCommand;
import com.dev.configuration.application.usecases.command.TombstoneConfigurationUseCase;
import com.dev.configuration.application.usecases.command.dto.UpdatePathValueCommand;
import com.dev.configuration.application.usecases.command.UpdatePathValueUseCase;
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
    private final SecurityPrincipalResolver principalResolver;
    private final CreateConfigurationVersionUseCase createVersionUseCase;
    private final UpdatePathValueUseCase updatePathValueUseCase;
    private final PromoteVersionUseCase promoteVersionUseCase;
    private final TombstoneConfigurationUseCase tombstoneUseCase;
    private final ListSpecsUseCase listSpecsUseCase;
    private final GetSpecOverviewUseCase getSpecOverviewUseCase;
    private final GetTimelineUseCase getTimelineUseCase;
    private final ListVersionsUseCase listVersionsUseCase;
    private final GetVersionUseCase getVersionUseCase;
    private final EvaluateVersionUseCase evaluateVersionUseCase;

    public InternalConfigurationController(
            ContextFactory contextFactory,
            JsonMapper jsonMapper,
            SecurityPrincipalResolver principalResolver,
            CreateConfigurationVersionUseCase createVersionUseCase,
            UpdatePathValueUseCase updatePathValueUseCase,
            PromoteVersionUseCase promoteVersionUseCase,
            TombstoneConfigurationUseCase tombstoneUseCase,
            ListSpecsUseCase listSpecsUseCase,
            GetSpecOverviewUseCase getSpecOverviewUseCase,
            GetTimelineUseCase getTimelineUseCase,
            ListVersionsUseCase listVersionsUseCase,
            GetVersionUseCase getVersionUseCase,
            EvaluateVersionUseCase evaluateVersionUseCase
    ) {
        this.contextFactory = contextFactory;
        this.jsonMapper = jsonMapper;
        this.principalResolver = principalResolver;
        this.createVersionUseCase = createVersionUseCase;
        this.updatePathValueUseCase = updatePathValueUseCase;
        this.promoteVersionUseCase = promoteVersionUseCase;
        this.tombstoneUseCase = tombstoneUseCase;
        this.listSpecsUseCase = listSpecsUseCase;
        this.getSpecOverviewUseCase = getSpecOverviewUseCase;
        this.getTimelineUseCase = getTimelineUseCase;
        this.listVersionsUseCase = listVersionsUseCase;
        this.getVersionUseCase = getVersionUseCase;
        this.evaluateVersionUseCase = evaluateVersionUseCase;
    }

    @GetMapping("/configuration-specs")
    public ResponseEntity<PagedResponse<SpecSummaryResponse>> listSpecs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sortBy
    ) {
        PagedResult<SpecSummary> result = listSpecsUseCase.execute(new ListSpecsQuery(page, size, sortBy));
        return ResponseEntity.ok(PagedResponse.from(result, SpecSummaryResponse::from));
    }

    @GetMapping("/configuration-spec/{name}")
    public ResponseEntity<SpecOverviewResponse> getSpecOverview(@PathVariable String name) {
        SpecOverviewResult result = getSpecOverviewUseCase.execute(new GetSpecOverviewQuery(name));
        return ResponseEntity.ok(SpecOverviewResponse.from(result, jsonMapper));
    }

    @GetMapping("/configuration-spec/{name}/timeline")
    public ResponseEntity<PagedResponse<TimelineEntryResponse>> getTimeline(
            @PathVariable String name,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sortBy
    ) {
        PagedResult<TimelineEntry> result = getTimelineUseCase.execute(new GetTimelineQuery(name, page, size, sortBy));
        return ResponseEntity.ok(PagedResponse.from(result, TimelineEntryResponse::from));
    }

    @GetMapping("/configuration-spec/{name}/versions")
    public ResponseEntity<PagedResponse<VersionOverviewResponse>> listVersions(
            @PathVariable String name,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sortBy
    ) {
        PagedResult<VersionOverview> result = listVersionsUseCase.execute(new ListVersionsQuery(name, page, size, sortBy));
        return ResponseEntity.ok(PagedResponse.from(result, VersionOverviewResponse::from));
    }

    @GetMapping("/configuration-spec/{name}/version/{versionId}")
    public ResponseEntity<ConfigurationVersionResponse> getVersion(
            @PathVariable String name,
            @PathVariable String versionId
    ) {
        ConfigurationVersion version = getVersionUseCase.execute(new GetVersionQuery(name, VersionId.of(versionId)));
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
        JsonNode evaluated = evaluateVersionUseCase.execute(
                new EvaluateVersionQuery(name, VersionId.of(versionId), context)
        );
        return ResponseEntity.ok(evaluated);
    }

    @PostMapping("/configuration-spec")
    public ResponseEntity<VersionIdResponse> createVersion(
            @Valid @RequestBody CreateConfigurationVersionRequest request
    ) {
        String creator = principalResolver.resolveCurrentPrincipal();
        VersionId versionId = createVersionUseCase.execute(request.toCommand(creator));
        return ResponseEntity.status(HttpStatus.CREATED).body(VersionIdResponse.from(versionId));
    }

    @PutMapping("/configuration-spec/{name}/current")
    public ResponseEntity<Void> promoteVersion(
            @PathVariable String name,
            @Valid @RequestBody PromoteVersionRequest request
    ) {
        String promoter = principalResolver.resolveCurrentPrincipal();
        promoteVersionUseCase.execute(
                new PromoteVersionCommand(name, VersionId.of(request.versionId()), promoter)
        );
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/configuration-spec/{name}")
    public ResponseEntity<VersionIdResponse> updatePathValue(
            @PathVariable String name,
            @Valid @RequestBody UpdatePathValueRequest request
    ) {
        String actor = principalResolver.resolveCurrentPrincipal();
        VersionId versionId = updatePathValueUseCase.execute(
                new UpdatePathValueCommand(
                        name,
                        request.path(),
                        request.value(),
                        request.siteCode(),
                        actor,
                        request.description()
                )
        );
        return ResponseEntity.ok(VersionIdResponse.from(versionId));
    }

    @DeleteMapping("/configuration-spec/{name}")
    public ResponseEntity<Void> tombstoneConfiguration(@PathVariable String name) {
        String actor = principalResolver.resolveCurrentPrincipal();
        tombstoneUseCase.execute(new TombstoneConfigurationCommand(name, actor));
        return ResponseEntity.noContent().build();
    }
}
