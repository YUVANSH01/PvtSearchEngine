package com.privasearch.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;

import static org.junit.jupiter.api.Assertions.*;

public class UrlSecurityValidatorTest {

    private UrlSecurityValidator validator;

    @BeforeEach
    public void setUp() {
        validator = new UrlSecurityValidator();
    }

    @Test
    public void testRejectsLoopbackAddresses() throws UnknownHostException {
        InetAddress loopback = InetAddress.getByName("127.0.0.1");
        assertTrue(validator.isRestrictedIp(loopback), "127.0.0.1 must be restricted");

        assertThrows(SecurityException.class, () -> validator.validateUrl("http://127.0.0.1:8080/admin"));
        assertThrows(SecurityException.class, () -> validator.validateUrl("http://localhost:5173/"));
    }

    @Test
    public void testRejectsPrivateIpRanges() throws UnknownHostException {
        assertTrue(validator.isRestrictedIp(InetAddress.getByName("10.0.0.1")), "10.0.0.0/8 must be restricted");
        assertTrue(validator.isRestrictedIp(InetAddress.getByName("172.16.0.5")), "172.16.0.0/12 must be restricted");
        assertTrue(validator.isRestrictedIp(InetAddress.getByName("192.168.1.100")), "192.168.0.0/16 must be restricted");
    }

    @Test
    public void testRejectsCloudMetadataService() throws UnknownHostException {
        InetAddress metadataIp = InetAddress.getByName("169.254.169.254");
        assertTrue(validator.isRestrictedIp(metadataIp), "169.254.169.254 AWS/GCP/Azure metadata must be restricted");
        assertThrows(SecurityException.class, () -> validator.validateUrl("http://169.254.169.254/latest/meta-data/"));
    }

    @Test
    public void testRejectsDisallowedSchemes() {
        assertThrows(SecurityException.class, () -> validator.validateUrl("file:///etc/passwd"));
        assertThrows(SecurityException.class, () -> validator.validateUrl("ftp://files.example.com/archive.zip"));
        assertThrows(SecurityException.class, () -> validator.validateUrl("gopher://gopher.example.com/"));
    }

    @Test
    public void testRejectsUrlsWithEmbeddedCredentials() {
        assertThrows(SecurityException.class, () -> validator.validateUrl("http://admin:secret@example.com/data"));
    }

    @Test
    public void testRejectsBlockedHostSuffixes() {
        assertThrows(SecurityException.class, () -> validator.validateUrl("http://internal.service.local/"));
        assertThrows(SecurityException.class, () -> validator.validateUrl("http://metadata.google.internal/"));
    }
}

