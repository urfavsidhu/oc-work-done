package com.ocworkdone.passport.application;

import com.ocworkdone.passport.api.AutoProcessManifest;
import com.ocworkdone.passport.api.AutoProcessJobStatusResponse;
import com.ocworkdone.passport.api.CropFailureResponse;
import com.ocworkdone.shared.exceptions.ApiException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AutoProcessJobServiceTest {
    private final PassportPhotoApiService processor = mock(PassportPhotoApiService.class);
    private final AutoProcessJobService jobs = new AutoProcessJobService(processor);

    @AfterEach void closeService() { jobs.close(); }

    @Test void reportsActualOrderedBackendStagesAndKeepsResultUntilExpiry() throws Exception {
        when(processor.autoProcess(any(), any(), any())).thenAnswer(invocation -> {
            ProcessingProgress progress = invocation.getArgument(2);
            for (ProcessingStage stage : ProcessingStage.values()) {
                progress.update(stage, ProcessingStepState.RUNNING, null);
                progress.update(stage, ProcessingStepState.COMPLETED, null);
            }
            return successfulOutcome();
        });

        String id = jobs.start(photo(), null).jobId();
        var status = waitForTerminal(id);

        assertEquals("COMPLETED", status.status());
        assertEquals(12, status.steps().size());
        assertTrue(status.steps().stream().allMatch(step -> step.status().equals("COMPLETED")));
        assertTrue(jobs.result(id).successful());
    }

    @Test void preservesFaceFailureAndMarksUnreachedStagesSkipped() throws Exception {
        CropFailureResponse failure = new CropFailureResponse("NO_FACE_DETECTED", "No face detected.",
                "NO_FACE_DETECTED", List.of("MANUAL_ADJUSTMENT_REQUIRED"), List.of());
        when(processor.autoProcess(any(), any(), any())).thenAnswer(invocation -> {
            ProcessingProgress progress = invocation.getArgument(2);
            progress.update(ProcessingStage.VALIDATE_UPLOAD, ProcessingStepState.RUNNING, null);
            progress.update(ProcessingStage.VALIDATE_UPLOAD, ProcessingStepState.COMPLETED, null);
            progress.update(ProcessingStage.DETECT_FACE, ProcessingStepState.RUNNING, null);
            progress.update(ProcessingStage.DETECT_FACE, ProcessingStepState.COMPLETED, null);
            progress.update(ProcessingStage.CALCULATE_FRAMING, ProcessingStepState.FAILED, failure.code());
            return new PassportPhotoApiService.AutoProcessOutcome(null, null, null, null, null, failure);
        });

        String id = jobs.start(photo(), null).jobId();
        var status = waitForTerminal(id);

        assertEquals("FAILED", status.status());
        assertEquals("NO_FACE_DETECTED", status.failure().code());
        assertEquals("FAILED", status.steps().stream().filter(step -> step.code().equals("CALCULATE_FRAMING")).findFirst().orElseThrow().status());
        assertTrue(status.steps().stream().filter(step -> List.of("CROP_PHOTO", "REMOVE_BACKGROUND", "APPLY_BACKGROUND_COLOR", "RENDER_PHOTO", "ARRANGE_A4", "PREPARE_PREVIEW").contains(step.code()))
                .allMatch(step -> step.status().equals("SKIPPED")));
    }

    @Test void boundsProcessingToOneActiveJobAndSupportsCancellation() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        when(processor.autoProcess(any(), any(), any())).thenAnswer(invocation -> {
            started.countDown();
            try { release.await(); }
            catch (InterruptedException exception) { Thread.currentThread().interrupt(); throw new java.util.concurrent.CancellationException(); }
            return successfulOutcome();
        });

        String id = jobs.start(photo(), null).jobId();
        assertTrue(started.await(2, TimeUnit.SECONDS));
        ApiException busy = assertThrows(ApiException.class, () -> jobs.start(photo(), null));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, busy.status());
        jobs.cancel(id);
        release.countDown();
        assertEquals("CANCELLED", waitForTerminal(id).status());
    }

    private AutoProcessJobStatusResponse waitForTerminal(String id) throws InterruptedException {
        AtomicReference<AutoProcessJobStatusResponse> latest = new AtomicReference<>();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (System.nanoTime() < deadline) {
            latest.set(jobs.status(id));
            if (List.of("COMPLETED", "FAILED", "CANCELLED").contains(latest.get().status())) return latest.get();
            Thread.sleep(10);
        }
        fail("Job did not reach a terminal state: " + latest.get());
        return latest.get();
    }

    private static MockMultipartFile photo() {
        return new MockMultipartFile("file", "portrait.png", "image/png", new byte[]{1, 2, 3});
    }

    private static PassportPhotoApiService.AutoProcessOutcome successfulOutcome() {
        return new PassportPhotoApiService.AutoProcessOutcome(
                new AutoProcessManifest("COMPLETED", 413, 531, 2480, 3508, 1,
                        new com.ocworkdone.passport.api.CropBoundsResponse(0, 0, 413, 531), List.of()),
                new byte[]{1}, new byte[]{2}, new byte[]{3}, new byte[]{4});
    }
}
