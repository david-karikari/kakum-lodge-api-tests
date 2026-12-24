package com.kakum.lodge.apitests.tests.bookings;

import static org.assertj.core.api.Assertions.assertThat;

import io.restassured.response.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Sends requests at the same moment. */
final class ConcurrentRequests {

    private static final int START_SECONDS = 10;
    private static final int TOTAL_SECONDS = 60;

    private ConcurrentRequests() {
    }

    /**
     * Holds every request until all threads are ready, then releases them together. Fails if a request fails or takes
     * too long, and shows every cause. No thread is left running.
     *
     * @return the responses, in the order of the requests
     */
    static List<Response> sendTogether(List<Callable<Response>> requests) throws Exception {
        CyclicBarrier start = new CyclicBarrier(requests.size());
        List<Callable<Response>> heldRequests = new ArrayList<>();
        for (Callable<Response> request : requests) {
            heldRequests.add(() -> {
                start.await(START_SECONDS, TimeUnit.SECONDS);
                return request.call();
            });
        }

        List<Future<Response>> results;
        boolean stopped;
        ExecutorService executor = Executors.newFixedThreadPool(requests.size());
        try {
            results = executor.invokeAll(heldRequests, TOTAL_SECONDS, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
            // A late request could otherwise create a booking after the test has cleaned up.
            stopped = executor.awaitTermination(TOTAL_SECONDS, TimeUnit.SECONDS);
        }
        assertThat(stopped).as("all request threads have stopped").isTrue();
        return responses(results);
    }

    private static List<Response> responses(List<Future<Response>> results) throws InterruptedException {
        List<Response> responses = new ArrayList<>();
        List<Throwable> failures = new ArrayList<>();
        for (Future<Response> result : results) {
            try {
                responses.add(result.get());
            } catch (ExecutionException e) {
                failures.add(e.getCause());
            } catch (CancellationException e) {
                failures.add(new TimeoutException("No response within " + TOTAL_SECONDS + " seconds"));
            }
        }
        if (!failures.isEmpty()) {
            AssertionError error = new AssertionError(
                    failures.size() + " of " + results.size() + " simultaneous requests failed: " + failures);
            failures.forEach(error::addSuppressed);
            throw error;
        }
        return responses;
    }
}
