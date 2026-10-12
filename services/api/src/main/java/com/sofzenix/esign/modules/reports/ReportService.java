package com.sofzenix.esign.modules.reports;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.documents.DocumentRepository;
import com.sofzenix.esign.modules.documents.DocumentStatus;
import com.sofzenix.esign.modules.signatures.SignatureRequestRepository;
import com.sofzenix.esign.modules.signatures.SignatureRequestStatus;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private final DocumentRepository documentRepository;
    private final SignatureRequestRepository signatureRequestRepository;

    public ReportService(
            DocumentRepository documentRepository,
            SignatureRequestRepository signatureRequestRepository) {
        this.documentRepository = documentRepository;
        this.signatureRequestRepository = signatureRequestRepository;
    }

    @Transactional(readOnly = true)
    public ReportSummary buildSummary(AuthenticatedUser actor) {
        long total = documentRepository.countByOrganization_Id(actor.organizationId());
        long completed = signatureRequestRepository.countByOrganization_IdAndStatus(
                actor.organizationId(), SignatureRequestStatus.COMPLETED);
        long pending = signatureRequestRepository.countByOrganization_IdAndStatus(
                actor.organizationId(), SignatureRequestStatus.DRAFT)
                + signatureRequestRepository.countByOrganization_IdAndStatus(
                actor.organizationId(), SignatureRequestStatus.SENT)
                + signatureRequestRepository.countByOrganization_IdAndStatus(
                actor.organizationId(), SignatureRequestStatus.VIEWED)
                + signatureRequestRepository.countByOrganization_IdAndStatus(
                actor.organizationId(), SignatureRequestStatus.PARTIALLY_SIGNED);
        long rejected = signatureRequestRepository.countByOrganization_IdAndStatus(
                actor.organizationId(), SignatureRequestStatus.REJECTED);

        double rate = total > 0 ? (completed * 100.0 / total) : 0.0;

        List<MonthlyMetric> monthly = buildMonthlyMetrics(actor);

        return new ReportSummary((int) total, (int) completed, (int) pending, (int) rejected,
                Math.round(rate * 10.0) / 10.0, monthly);
    }

    private List<MonthlyMetric> buildMonthlyMetrics(AuthenticatedUser actor) {
        List<MonthlyMetric> result = new ArrayList<>();
        YearMonth now = YearMonth.now(ZoneOffset.UTC);
        for (int i = 5; i >= 0; i--) {
            YearMonth month = now.minusMonths(i);
            Instant start = month.atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
            Instant end = month.atEndOfMonth().atTime(23, 59, 59).toInstant(ZoneOffset.UTC);
            int monthTotal = (int) documentRepository.countByOrganization_IdAndUploadedAtBetween(
                    actor.organizationId(), start, end);
            int monthCompleted = (int) signatureRequestRepository
                    .countByOrganization_IdAndStatusAndCreatedAtBetween(
                            actor.organizationId(), SignatureRequestStatus.COMPLETED, start, end);
            String label = month.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            result.add(new MonthlyMetric(label, monthTotal, monthCompleted));
        }
        return result;
    }

    public byte[] exportCsv(AuthenticatedUser actor) {
        ReportSummary summary = buildSummary(actor);
        StringBuilder sb = new StringBuilder();
        sb.append("Month,Total Documents,Completed,Pending\n");
        for (MonthlyMetric m : summary.monthlyMetrics()) {
            sb.append(m.month()).append(",")
              .append(m.total()).append(",")
              .append(m.completed()).append(",")
              .append(m.total() - m.completed()).append("\n");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public record MonthlyMetric(String month, int total, int completed) {}

    public record ReportSummary(
            int totalDocuments,
            int completedSignatures,
            int pendingSignatures,
            int rejectedRequests,
            double completionRatePercent,
            List<MonthlyMetric> monthlyMetrics) {}
}
