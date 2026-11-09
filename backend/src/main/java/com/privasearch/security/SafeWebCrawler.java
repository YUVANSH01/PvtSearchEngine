package com.privasearch.security;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hardened web crawler fetching documents safely with SSRF protection,
 * redirect validation, response-size bounds, content-type checks, and per-host rate limiting.
 */
@Component
public class SafeWebCrawler {
    private static final Logger logger = LoggerFactory.getLogger(SafeWebCrawler.class);

    private static final int MAX_REDIRECTS = 3;
    private static final int TIMEOUT_MS = 5000;
    private static final int MAX_BODY_BYTES = 512 * 1024; // 512 KB limit
    private static final long MIN_PER_HOST_INTERVAL_MS = 1000; // 1 second cooldown per host

    private final UrlSecurityValidator securityValidator;
    private final Map<String, Long> lastHostAccessMap = new ConcurrentHashMap<>();

    public SafeWebCrawler(UrlSecurityValidator securityValidator) {
        this.securityValidator = securityValidator;
    }

    /**
     * Crawls an external URL and returns the parsed HTML Document.
     * Guarantees that the initial host and all intermediate redirect destinations are
     * checked against SSRF and private IP boundaries.
     *
     * @param initialUrl target URL to crawl
     * @return parsed Jsoup Document
     * @throws IOException on network or protocol error
     * @throws SecurityException if any URL or redirect target is restricted
     */
    public Document crawl(String initialUrl) throws IOException {
        String currentUrl = initialUrl;
        int redirectCount = 0;

        while (true) {
            // 1. SSRF and IP validation
            URI uri = securityValidator.validateUrl(currentUrl);
            String host = uri.getHost().toLowerCase(Locale.ROOT);

            // 2. Per-host rate limiting cooldown
            applyRateLimit(host);

            // 3. Connect with redirects disabled so every redirect hop is intercepted and validated
            Connection.Response response = Jsoup.connect(currentUrl)
                    .userAgent("PrivaSearch/2.0 (+https://privasearch.dev; privacy-first academic engine)")
                    .timeout(TIMEOUT_MS)
                    .maxBodySize(MAX_BODY_BYTES)
                    .followRedirects(false)
                    .execute();

            int statusCode = response.statusCode();

            // 4. Handle HTTP Redirects (301, 302, 303, 307, 308)
            if (statusCode >= 300 && statusCode < 400) {
                if (redirectCount >= MAX_REDIRECTS) {
                    throw new IOException("Exceeded maximum allowed redirect hops (" + MAX_REDIRECTS + ")");
                }

                String locationHeader = response.header("Location");
                if (locationHeader == null || locationHeader.isBlank()) {
                    throw new IOException("Redirect response missing 'Location' header.");
                }

                // Resolve relative redirects against current URL
                URI resolved = uri.resolve(locationHeader.trim());
                currentUrl = resolved.toString();
                redirectCount++;
                logger.debug("Following safe redirect #{}: {}", redirectCount, currentUrl);
                continue;
            }

            // 5. Status code check
            if (statusCode != 200) {
                throw new IOException("HTTP request failed with status code " + statusCode + " (" + response.statusMessage() + ")");
            }

            // 6. Content-Type validation
            String contentType = response.contentType();
            if (contentType == null || (!contentType.toLowerCase(Locale.ROOT).contains("text/html") &&
                                        !contentType.toLowerCase(Locale.ROOT).contains("application/xhtml+xml"))) {
                throw new SecurityException("Unsupported content type '" + contentType + "'. Only text/html and xhtml are accepted.");
            }

            return response.parse();
        }
    }

    private void applyRateLimit(String host) {
        long now = System.currentTimeMillis();
        Long lastAccess = lastHostAccessMap.put(host, now);
        if (lastAccess != null) {
            long elapsed = now - lastAccess;
            if (elapsed < MIN_PER_HOST_INTERVAL_MS) {
                try {
                    Thread.sleep(MIN_PER_HOST_INTERVAL_MS - elapsed);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }
}

