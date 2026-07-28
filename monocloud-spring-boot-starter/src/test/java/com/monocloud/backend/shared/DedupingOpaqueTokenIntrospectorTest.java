package com.monocloud.backend.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;

class DedupingOpaqueTokenIntrospectorTest {

    @Test
    void testDeduplicatesConcurrentRequests() throws Exception {
        OpaqueTokenIntrospector delegate = mock(OpaqueTokenIntrospector.class);
        OAuth2AuthenticatedPrincipal principal = mock(OAuth2AuthenticatedPrincipal.class);
        AtomicInteger calls = new AtomicInteger(0);

        when(delegate.introspect("same_token")).thenAnswer(invocation -> {
            calls.incrementAndGet();
            Thread.sleep(100);
            return principal;
        });

        DedupingOpaqueTokenIntrospector introspector = new DedupingOpaqueTokenIntrospector(delegate);

        int threads = 5;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threads);

        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                try {
                    startLatch.await();
                    OAuth2AuthenticatedPrincipal res = introspector.introspect("same_token");
                    assertThat(res).isEqualTo(principal);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        boolean completed = doneLatch.await(5, TimeUnit.SECONDS);
        executor.shutdown();

        assertThat(completed).isTrue();
        assertThat(calls.get()).isEqualTo(1);
        verify(delegate, times(1)).introspect("same_token");
    }
}
