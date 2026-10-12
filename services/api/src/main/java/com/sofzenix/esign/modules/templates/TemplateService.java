package com.sofzenix.esign.modules.templates;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.auth.PlatformUser;
import com.sofzenix.esign.modules.auth.PlatformUserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TemplateService {

    private final TemplateRepository templateRepository;
    private final PlatformUserRepository userRepository;

    public TemplateService(TemplateRepository templateRepository, PlatformUserRepository userRepository) {
        this.templateRepository = templateRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<TemplateSummary> list(AuthenticatedUser actor) {
        return templateRepository
                .findByOrganization_IdAndStatusOrderByCreatedAtDesc(actor.organizationId(), TemplateStatus.ACTIVE)
                .stream()
                .map(TemplateSummary::from)
                .toList();
    }

    @Transactional
    public TemplateSummary create(AuthenticatedUser actor, CreateTemplateCommand command) {
        PlatformUser user = userRepository.findById(actor.userId())
                .orElseThrow(() -> new IllegalStateException("Authenticated user was not found"));
        TemplateRecord template = templateRepository.save(
                new TemplateRecord(user.getOrganization(), user, command.name(), command.description(), command.category()));
        return TemplateSummary.from(template);
    }

    @Transactional
    public TemplateSummary update(AuthenticatedUser actor, UUID templateId, CreateTemplateCommand command) {
        TemplateRecord template = templateRepository.findById(templateId)
                .filter(t -> t.getOrganization().getId().equals(actor.organizationId()))
                .orElseThrow(TemplateNotFoundException::new);
        template.update(command.name(), command.description(), command.category());
        return TemplateSummary.from(template);
    }

    @Transactional
    public void archive(AuthenticatedUser actor, UUID templateId) {
        TemplateRecord template = templateRepository.findById(templateId)
                .filter(t -> t.getOrganization().getId().equals(actor.organizationId()))
                .orElseThrow(TemplateNotFoundException::new);
        template.archive();
    }

    public record CreateTemplateCommand(String name, String description, String category) {}

    public record TemplateSummary(
            UUID id,
            String name,
            String description,
            String category,
            TemplateStatus status,
            Instant createdAt,
            Instant updatedAt) {

        static TemplateSummary from(TemplateRecord record) {
            return new TemplateSummary(
                    record.getId(),
                    record.getName(),
                    record.getDescription(),
                    record.getCategory(),
                    record.getStatus(),
                    record.getCreatedAt(),
                    record.getUpdatedAt());
        }
    }
}
