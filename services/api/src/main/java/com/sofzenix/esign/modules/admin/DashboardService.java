package com.sofzenix.esign.modules.admin;

import java.util.List;

import com.sofzenix.esign.modules.audit.AuditEventRepository;
import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.documents.DocumentRepository;
import com.sofzenix.esign.modules.documents.DocumentStatus;
import com.sofzenix.esign.modules.signatures.SignatureRequestRepository;
import com.sofzenix.esign.modules.signatures.SignatureRequestStatus;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private final DocumentRepository documentRepository;
    private final SignatureRequestRepository signatureRequestRepository;
    private final AuditEventRepository auditEventRepository;

    public DashboardService(
            DocumentRepository documentRepository,
            SignatureRequestRepository signatureRequestRepository,
            AuditEventRepository auditEventRepository) {
        this.documentRepository = documentRepository;
        this.signatureRequestRepository = signatureRequestRepository;
        this.auditEventRepository = auditEventRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummary summarize(AuthenticatedUser actor) {
        long totalDocuments = documentRepository.countByOrganization_Id(actor.organizationId());
        long completedDocuments = documentRepository.countByOrganization_IdAndStatus(actor.organizationId(), DocumentStatus.COMPLETED);
        long expiredRequests = signatureRequestRepository.countByOrganization_IdAndStatus(actor.organizationId(), SignatureRequestStatus.EXPIRED);
        long pendingSignatures = signatureRequestRepository.countByOrganization_IdAndStatus(actor.organizationId(), SignatureRequestStatus.DRAFT)
                + signatureRequestRepository.countByOrganization_IdAndStatus(actor.organizationId(), SignatureRequestStatus.SENT)
                + signatureRequestRepository.countByOrganization_IdAndStatus(actor.organizationId(), SignatureRequestStatus.VIEWED)
                + signatureRequestRepository.countByOrganization_IdAndStatus(actor.organizationId(), SignatureRequestStatus.PARTIALLY_SIGNED);
        long sizeBytes = documentRepository.sumSizeBytesByOrganizationId(actor.organizationId());
        List<String> recentActivities = auditEventRepository.findTop5ByOrganization_IdOrderByCreatedAtDesc(actor.organizationId())
                .stream()
                .map(event -> event.getEventType().name() + " at " + event.getCreatedAt())
                .toList();

        return new DashboardSummary(
                totalDocuments,
                pendingSignatures,
                completedDocuments,
                expiredRequests,
                formatBytes(sizeBytes),
                recentActivities);
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        double kib = bytes / 1024.0;
        if (kib < 1024) {
            return String.format("%.1f KB", kib);
        }
        double mib = kib / 1024.0;
        if (mib < 1024) {
            return String.format("%.1f MB", mib);
        }
        return String.format("%.1f GB", mib / 1024.0);
    }

    public record DashboardSummary(
            long totalDocuments,
            long pendingSignatures,
            long completedDocuments,
            long expiredRequests,
            String storageUsage,
            List<String> recentActivities) {
    }
}
