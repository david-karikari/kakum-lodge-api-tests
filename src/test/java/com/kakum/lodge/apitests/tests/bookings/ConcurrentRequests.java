package com.kakum.lodge.apitests.tests.bookings;

import io.restassured.response.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Sends requests at the same moment. */
final class ConcurrentRequests {

    private static final int START_SECONDS = 10;
    private static final int TOTAL_SECONDS = 60;

    private ConcurrentRequests() {
    }

    /**
     * Holds every request until all threads are ready, then releases them together. Fails if a request fails or takes
     * too long.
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

        ExecutorService executor = Executors.newFixedThreadPool(requests.size());
        try {
            List<Response> responses = new ArrayList<>();
            for (Future<Response> result : executor.invokeAll(heldRequests, TOTAL_SECONDS, TimeUnit.SECONDS)) {
                responses.add(result.get());
            }
            return responses;
        } finally {
            executor.shutdownNow();
            // A late request could otherwise create a booking after the test has cleaned up.
            executor.awaitTermination(TOTAL_SECONDS, TimeUnit.SECONDS);
        }
    }
}
