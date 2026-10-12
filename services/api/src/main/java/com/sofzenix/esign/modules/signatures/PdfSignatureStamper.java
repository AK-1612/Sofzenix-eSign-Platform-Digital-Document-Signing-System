package com.sofzenix.esign.modules.signatures;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.springframework.stereotype.Component;

@Component
public class PdfSignatureStamper {

    public byte[] stamp(
            InputStream originalStream,
            String recipientName,
            String recipientEmail,
            String signatureType,
            String signatureData,
            String initials,
            String verificationCode,
            String ipAddress,
            String timestampStr) {
        try {
            byte[] originalBytes = originalStream.readAllBytes();
            
            // Build legal audit & eSignature footer payload
            String stampBanner = String.format(
                    "\n\n================================================================================\n" +
                    "SOFZENIX eSIGN CERTIFICATE OF DIGITAL SIGNATURE\n" +
                    "Digitally Signed By: %s <%s>\n" +
                    "Signature Type: %s | Initials: %s\n" +
                    "Timestamp (UTC): %s | IP: %s\n" +
                    "Verification Code: %s\n" +
                    "Signature Verification Portal: http://localhost:3000/verify/%s\n" +
                    "Signature Hash/Data: %s\n" +
                    "================================================================================\n",
                    recipientName, recipientEmail,
                    signatureType != null ? signatureType : "DRAWN",
                    initials != null && !initials.isBlank() ? initials : "N/A",
                    timestampStr, ipAddress,
                    verificationCode, verificationCode,
                    signatureData != null && signatureData.length() > 50 ? signatureData.substring(0, 50) + "..." : signatureData);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            output.write(originalBytes);
            output.write(stampBanner.getBytes(StandardCharsets.UTF_8));
            return output.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to stamp document signature", e);
        }
    }
}
