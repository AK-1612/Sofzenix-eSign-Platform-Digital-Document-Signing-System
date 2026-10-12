package com.sofzenix.esign.modules.templates;

import java.util.List;
import java.util.UUID;

import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.templates.TemplateService.CreateTemplateCommand;
import com.sofzenix.esign.modules.templates.TemplateService.TemplateSummary;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/templates")
public class TemplateController {

    private final TemplateService templateService;

    public TemplateController(TemplateService templateService) {
        this.templateService = templateService;
    }

    @GetMapping
    public List<TemplateSummary> list(@AuthenticationPrincipal AuthenticatedUser actor) {
        return templateService.list(actor);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TemplateSummary create(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @Valid @RequestBody TemplateRequest request) {
        return templateService.create(actor, new CreateTemplateCommand(request.name(), request.description(), request.category()));
    }

    @PutMapping("/{id}")
    public TemplateSummary update(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID id,
            @Valid @RequestBody TemplateRequest request) {
        return templateService.update(actor, id, new CreateTemplateCommand(request.name(), request.description(), request.category()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archive(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID id) {
        templateService.archive(actor, id);
    }

    public record TemplateRequest(
            @NotBlank @Size(max = 300) String name,
            @Size(max = 2000) String description,
            @Size(max = 100) String category) {
    }
}
