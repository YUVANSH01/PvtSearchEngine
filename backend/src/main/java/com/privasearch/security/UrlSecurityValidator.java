package com.privasearch.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.*;
import java.util.Locale;
import java.util.Set;

/**
 * Security validator guarding against Server-Side Request Forgery (SSRF)
 * and malicious internal network access via user-supplied URLs.
 */
@Component
public class UrlSecurityValidator {
    private static final Logger logger = LoggerFactory.getLogger(UrlSecurityValidator.class);

    private static final Set<String> ALLOWED_SCHEMES = Set.of("http", "https");

    private static final Set<String> BLOCKED_HOST_SUFFIXES = Set.of(
            "localhost",
            ".localhost",
            ".internal",
            ".local",
            ".lan",
            "metadata.google.internal",
            "instance-data"
    );

    /**
     * Validates that a user-supplied URL is well-formed, uses http/https,
     * and does NOT resolve to any loopback, private, link-local, cloud metadata, or reserved IP address.
     *
     * @param urlString the raw URL to inspect
     * @return URI object if valid and safe
     * @throws SecurityException if the URL points to a restricted target or violates policy
     * @throws IllegalArgumentException if the URL syntax is invalid
     */
    public URI validateUrl(String urlString) {
        if (urlString == null || urlString.isBlank()) {
            throw new IllegalArgumentException("URL cannot be null or blank.");
        }

        URI uri;
        try {
            uri = new URI(urlString.trim());
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Invalid URL syntax: " + e.getMessage(), e);
        }

        // 1. Validate Scheme
        String scheme = uri.getScheme();
        if (scheme == null || !ALLOWED_SCHEMES.contains(scheme.toLowerCase(Locale.ROOT))) {
            throw new SecurityException("Restricted URL scheme '" + scheme + "'. Only http and https are permitted.");
        }

        // 2. Reject URLs with userinfo (e.g. http://user:pass@evil.com)
        if (uri.getUserInfo() != null) {
            throw new SecurityException("User credentials embedded in URLs are not permitted.");
        }

        // 3. Validate Hostname
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("URL does not contain a valid host.");
        }

        String lowerHost = host.toLowerCase(Locale.ROOT);
        for (String blockedSuffix : BLOCKED_HOST_SUFFIXES) {
            if (lowerHost.equals(blockedSuffix) || lowerHost.endsWith(blockedSuffix)) {
                throw new SecurityException("Access to internal/private domain '" + host + "' is blocked.");
            }
        }

        // 4. DNS Resolution and IP Address Filtering (SSRF Prevention)
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(host);
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException("Cannot resolve host: " + host, e);
        }

        if (addresses == null || addresses.length == 0) {
            throw new IllegalArgumentException("Host could not be resolved: " + host);
        }

        for (InetAddress addr : addresses) {
            if (isRestrictedIp(addr)) {
                logger.warn("SSRF blocked attempt to access host '{}' resolving to restricted IP '{}'",
                        host, addr.getHostAddress());
                throw new SecurityException("Host resolves to a restricted or private network address (SSRF blocked): "
                        + addr.getHostAddress());
            }
        }

        return uri;
    }

    /**
     * Inspects an InetAddress against loopback, private RFC-1918, link-local,
     * cloud metadata (169.254.169.254), carrier-grade NAT, and broadcast/multicast ranges.
     */
    public boolean isRestrictedIp(InetAddress address) {
        if (address.isAnyLocalAddress() ||
            address.isLoopbackAddress() ||
            address.isLinkLocalAddress() ||
            address.isSiteLocalAddress() ||
            address.isMulticastAddress()) {
            return true;
        }

        byte[] ip = address.getAddress();

        // IPv4 check
        if (ip.length == 4) {
            int b0 = ip[0] & 0xFF;
            int b1 = ip[1] & 0xFF;

            // 0.0.0.0/8 (Broadcast/Current network)
            if (b0 == 0) return true;
            // 10.0.0.0/8 (RFC 1918 Private)
            if (b0 == 10) return true;
            // 127.0.0.0/8 (Loopback)
            if (b0 == 127) return true;
            // 169.254.0.0/16 (Link-local & AWS/GCP/Azure Cloud Metadata: 169.254.169.254)
            if (b0 == 169 && b1 == 254) return true;
            // 172.16.0.0/12 (RFC 1918 Private)
            if (b0 == 172 && (b1 >= 16 && b1 <= 31)) return true;
            // 192.168.0.0/16 (RFC 1918 Private)
            if (b0 == 192 && b1 == 168) return true;
            // 100.64.0.0/10 (Carrier Grade NAT RFC 6598)
            if (b0 == 100 && (b1 >= 64 && b1 <= 127)) return true;
            // 192.0.0.0/24 (IETF Assignments)
            if (b0 == 192 && b1 == 0 && ((ip[2] & 0xFF) == 0)) return true;
            // 192.0.2.0/24 (TEST-NET-1)
            if (b0 == 192 && b1 == 0 && ((ip[2] & 0xFF) == 2)) return true;
            // 198.18.0.0/15 (Benchmark testing)
            if (b0 == 198 && (b1 == 18 || b1 == 19)) return true;
            // 198.51.100.0/24 (TEST-NET-2)
            if (b0 == 198 && b1 == 51 && ((ip[2] & 0xFF) == 100)) return true;
            // 203.0.113.0/24 (TEST-NET-3)
            if (b0 == 203 && b1 == 0 && ((ip[2] & 0xFF) == 113)) return true;
            // 240.0.0.0/4 (Class E Reserved)
            if (b0 >= 240) return true;
        }

        // IPv6 check
        if (ip.length == 16) {
            // IPv4-mapped IPv6 address (::ffff:192.0.2.1)
            if (ip[0] == 0 && ip[1] == 0 && ip[2] == 0 && ip[3] == 0 &&
                ip[4] == 0 && ip[5] == 0 && ip[6] == 0 && ip[7] == 0 &&
                ip[8] == 0 && ip[9] == 0 && (ip[10] & 0xFF) == 0xFF && (ip[11] & 0xFF) == 0xFF) {
                byte[] v4 = new byte[]{ip[12], ip[13], ip[14], ip[15]};
                try {
                    return isRestrictedIp(InetAddress.getByAddress(v4));
                } catch (UnknownHostException e) {
                    return true;
                }
            }

            int firstByte = ip[0] & 0xFF;
            // fc00::/7 (Unique Local Address - private)
            if ((firstByte & 0xFE) == 0xFC) return true;
            // fe80::/10 (Link-Local unicast)
            if (firstByte == 0xFE && ((ip[1] & 0xC0) == 0x80)) return true;
        }

        return false;
    }
}

