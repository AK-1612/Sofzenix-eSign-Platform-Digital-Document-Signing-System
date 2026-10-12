package com.sofzenix.esign.modules.audit;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import com.sofzenix.esign.modules.auth.Organization;
import com.sofzenix.esign.modules.auth.PlatformUser;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditEventRepository auditEventRepository;

    public AuditService(AuditEventRepository auditEventRepository) {
        this.auditEventRepository = auditEventRepository;
    }

    /** Convenience overload — no IP / UA (internal system events). */
    @Transactional
    public AuditEventRecord record(
            Organization organization,
            PlatformUser actor,
            AuditEventType eventType,
            String resourceType,
            UUID resourceId) {
        return record(organization, actor, eventType, resourceType, resourceId, null, null);
    }

    /** Full overload — used by HTTP-facing controllers that can supply request metadata. */
    @Transactional
    public AuditEventRecord record(
            Organization organization,
            PlatformUser actor,
            AuditEventType eventType,
            String resourceType,
            UUID resourceId,
            String ipAddress,
            String userAgent) {
        String previousHash = auditEventRepository.findTopByOrderByCreatedAtDesc()
                .map(AuditEventRecord::getEventHash)
                .orElse(null);
        Instant eventTime = Instant.now();
        String eventHash = hash(organization, actor, eventType, resourceType, resourceId, previousHash, eventTime);
        return auditEventRepository.save(new AuditEventRecord(
                organization,
                actor,
                eventType,
                resourceType,
                resourceId,
                ipAddress,
                userAgent,
                previousHash,
                eventHash,
                eventTime));
    }

    @Transactional(readOnly = true)
    public List<AuditEventSummary> findForDocument(UUID documentId) {
        return auditEventRepository.findByResourceTypeAndResourceIdOrderByCreatedAtAsc("document", documentId)
                .stream()
                .map(AuditEventSummary::from)
                .toList();
    }

    private String hash(
            Organization organization,
            PlatformUser actor,
            AuditEventType eventType,
            String resourceType,
            UUID resourceId,
            String previousHash,
            Instant eventTime) {
        try {
            String material = String.join("|",
                    organization == null ? "" : organization.getId().toString(),
                    actor == null ? "" : actor.getId().toString(),
                    eventType.name(),
                    resourceType,
                    resourceId == null ? "" : resourceId.toString(),
                    previousHash == null ? "" : previousHash,
                    eventTime.toString());
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(material.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to hash audit event", ex);
        }
    }

    public record AuditEventSummary(
            UUID id,
            AuditEventType eventType,
            String resourceType,
            UUID resourceId,
            String ipAddress,
            String userAgent,
            String eventHash,
            String previousEventHash,
            Instant createdAt) {

        static AuditEventSummary from(AuditEventRecord event) {
            return new AuditEventSummary(
                    event.getId(),
                    event.getEventType(),
                    event.getResourceType(),
                    event.getResourceId(),
                    event.getIpAddress(),
                    event.getUserAgent(),
                    event.getEventHash(),
                    event.getPreviousEventHash(),
                    event.getCreatedAt());
        }
    }
}
