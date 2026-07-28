package com.monocloud.backend.shared;

import jakarta.servlet.http.HttpServletRequest;
import java.io.ByteArrayInputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Base64;

@FunctionalInterface
public interface CertificateRetriever {

    X509Certificate getCertificate(HttpServletRequest request);

    class ServletAttribute implements CertificateRetriever {
        public static final String SERVLET_CERT_ATTRIBUTE = "jakarta.servlet.request.X509Certificate";

        @Override
        public X509Certificate getCertificate(HttpServletRequest request) {
            if (request == null) return null;
            X509Certificate[] certs = (X509Certificate[]) request.getAttribute(SERVLET_CERT_ATTRIBUTE);
            return (certs != null && certs.length > 0) ? certs[0] : null;
        }
    }

    class EnvoyXfcc implements CertificateRetriever {
        public static final String XFCC_HEADER = "X-Forwarded-Client-Cert";

        @Override
        public X509Certificate getCertificate(HttpServletRequest request) {
            if (request == null) return null;
            String xfccHeader = request.getHeader(XFCC_HEADER);
            if (xfccHeader == null || xfccHeader.isBlank()) return null;

            String[] directives = xfccHeader.split(";");
            for (String directive : directives) {
                String[] pair = directive.trim().split("=", 2);
                if (pair.length == 2 && "Cert".equalsIgnoreCase(pair[0].trim())) {
                    String certVal = pair[1].trim();
                    if (certVal.startsWith("\"") && certVal.endsWith("\"")) {
                        certVal = certVal.substring(1, certVal.length() - 1);
                    }
                    try {
                        String decodedPem = URLDecoder.decode(certVal, StandardCharsets.UTF_8);
                        CertificateFactory factory = CertificateFactory.getInstance("X.509");
                        return (X509Certificate) factory.generateCertificate(
                            new ByteArrayInputStream(decodedPem.getBytes(StandardCharsets.UTF_8))
                        );
                    } catch (Exception ignored) {
                    }
                }
            }
            return null;
        }
    }

    class Rfc9440 implements CertificateRetriever {
        public static final String CLIENT_CERT_HEADER = "Client-Cert";

        @Override
        public X509Certificate getCertificate(HttpServletRequest request) {
            if (request == null) return null;
            String header = request.getHeader(CLIENT_CERT_HEADER);
            if (header == null || header.isBlank()) return null;

            String b64 = header.trim();
            if (b64.startsWith(":") && b64.endsWith(":")) {
                b64 = b64.substring(1, b64.length() - 1);
            }

            try {
                byte[] derBytes = Base64.getDecoder().decode(b64);
                CertificateFactory factory = CertificateFactory.getInstance("X.509");
                return (X509Certificate) factory.generateCertificate(new ByteArrayInputStream(derBytes));
            } catch (Exception ignored) {
                return null;
            }
        }
    }
}
