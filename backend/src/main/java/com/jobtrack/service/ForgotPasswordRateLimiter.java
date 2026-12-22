package com.jobtrack.service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;

@Component
public class ForgotPasswordRateLimiter {

    private static final int CAPACITY = 3;
    private static final int REFILL_MINUTES = 15;
    private static final long BUCKET_EXPIRY_MINUTES = 30;

    private final ConcurrentMap<String, BucketEntry> buckets =
            new ConcurrentHashMap<>();

    public boolean isAllowed(String ipAddress) {

        String key = normalizeIpAddress(ipAddress);

        BucketEntry entry = buckets.computeIfAbsent(
                key,
                ignored -> new BucketEntry(createBucket())
        );

        entry.updateLastAccess();

        return entry.getBucket().tryConsume(1);
    }

    private String normalizeIpAddress(String ipAddress) {

        if (ipAddress == null || ipAddress.isBlank()) {
            return "UNKNOWN";
        }

        return ipAddress.trim();
    }

    private Bucket createBucket() {

        Bandwidth limit = Bandwidth.builder()
                .capacity(CAPACITY)
                .refillGreedy(CAPACITY, Duration.ofMinutes(REFILL_MINUTES))
                .build();

        return Bucket.builder()
                .addLimit(limit)
                .build();
    }

    @Scheduled(fixedDelay = 900000)
    public void cleanupExpiredBuckets() {

        Instant cutoff = Instant.now()
                .minus(Duration.ofMinutes(BUCKET_EXPIRY_MINUTES));

        buckets.entrySet().removeIf(entry ->
                entry.getValue().getLastAccess().isBefore(cutoff)
        );
    }

    private static class BucketEntry {

        private final Bucket bucket;
        private volatile Instant lastAccess;

        private BucketEntry(Bucket bucket) {
            this.bucket = bucket;
            this.lastAccess = Instant.now();
        }

        private Bucket getBucket() {
            return bucket;
        }

        private Instant getLastAccess() {
            return lastAccess;
        }

        private void updateLastAccess() {
            lastAccess = Instant.now();
        }
    }
}