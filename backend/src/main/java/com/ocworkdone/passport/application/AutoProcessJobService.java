package com.ocworkdone.passport.application;

import com.ocworkdone.passport.api.AutoProcessJobStatusResponse;
import com.ocworkdone.passport.api.AutoProcessRequest;
import com.ocworkdone.passport.api.AutoProcessJobAcceptedResponse;
import com.ocworkdone.passport.api.ProcessingStepResponse;
import com.ocworkdone.shared.exceptions.ApiException;
import jakarta.annotation.PreDestroy;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.ocworkdone.passport.application.PassportPhotoApiService.AutoProcessOutcome;

/** Bounded, in-memory processing jobs. Job identifiers are bearer secrets; no database or photo files are used. */
@Service
public final class AutoProcessJobService {
    private static final Duration RESULT_TTL = Duration.ofMinutes(5);
    private static final long MAX_RETAINED_RESULT_BYTES = 40L * 1024 * 1024;
    private final PassportPhotoApiService photoService;
    private final Map<String, Job> jobs = new ConcurrentHashMap<>();
    private final Semaphore processingSlot = new Semaphore(1);
    private final ExecutorService worker = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "ocwd-passport-processing");
        thread.setDaemon(true);
        return thread;
    });
    private final ScheduledExecutorService cleanup = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "ocwd-passport-job-cleanup");
        thread.setDaemon(true);
        return thread;
    });
    private final SecureRandom random = new SecureRandom();

    public AutoProcessJobService(PassportPhotoApiService photoService) {
        this.photoService = photoService;
        cleanup.scheduleAtFixedRate(this::removeExpiredJobs, 1, 1, TimeUnit.MINUTES);
    }

    public AutoProcessJobAcceptedResponse start(MultipartFile upload, AutoProcessRequest options) {
        if (upload == null || upload.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "A non-empty image file is required.");
        }
        if (!processingSlot.tryAcquire()) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "PROCESSING_BUSY", "Another photo is being processed. Try again shortly.");
        }
        final byte[] bytes;
        try { bytes = upload.getBytes(); }
        catch (java.io.IOException exception) {
            processingSlot.release();
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "The uploaded image could not be read.");
        } catch (RuntimeException exception) {
            processingSlot.release();
            throw exception;
        }
        removeExpiredJobs();
        jobs.values().removeIf(job -> {
            if (!job.isTerminal()) return false;
            job.destroy();
            return true;
        });
        byte[] token = new byte[32];
        random.nextBytes(token);
        String id = Base64.getUrlEncoder().withoutPadding().encodeToString(token);
        Job job = new Job(id, new InMemoryMultipartFile("file", safeFilename(upload.getOriginalFilename()), "application/octet-stream", bytes), options);
        jobs.put(id, job);
        try {
            Future<?> task = worker.submit(() -> run(job));
            job.setTask(task);
        } catch (RuntimeException exception) {
            jobs.remove(id);
            job.releaseSlot();
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "PROCESSING_UNAVAILABLE", "Photo processing could not be started.");
        }
        return new AutoProcessJobAcceptedResponse(id);
    }

    private void run(Job job) {
        job.setWorker(Thread.currentThread());
        try {
            if (job.isCancelled()) return;
            AutoProcessOutcome outcome = photoService.autoProcess(job.upload(), job.options(), job::update);
            if (job.isCancelled()) return;
            if (outcome.successful()) job.complete(outcome);
            else {
                var failure = outcome.failure();
                job.fail(failure);
            }
        } catch (CancellationException ignored) {
            job.cancelled();
        } catch (ApiException exception) {
            job.fail(exception.code(), exception.getMessage());
        } catch (RuntimeException exception) {
            job.fail("PROCESSING_FAILED", "Photo processing failed. Retry or adjust the photo.");
        } finally {
            job.releaseUpload();
            job.releaseSlot();
        }
    }

    public AutoProcessJobStatusResponse status(String id) {
        Job job = requireJob(id);
        return job.snapshot();
    }

    public AutoProcessOutcome result(String id) {
        Job job = requireJob(id);
        return job.result();
    }

    public void cancel(String id) {
        Job job = requireJob(id);
        job.cancel();
    }

    private Job requireJob(String id) {
        removeExpiredJobs();
        Job job = jobs.get(id);
        if (job == null) throw new ApiException(HttpStatus.NOT_FOUND, "PROCESSING_JOB_NOT_FOUND", "The processing result expired or does not exist.");
        return job;
    }

    private void removeExpiredJobs() {
        long cutoff = System.nanoTime() - RESULT_TTL.toNanos();
        jobs.values().removeIf(job -> {
            if (!job.isTerminal() || job.finishedAt() >= cutoff) return false;
            job.destroy();
            return true;
        });
    }

    private static String safeFilename(String original) {
        if (original == null || original.isBlank()) return "photo-upload";
        return original.substring(Math.max(0, original.lastIndexOf('/') + 1)).substring(Math.max(0, original.lastIndexOf('\\') + 1));
    }

    @PreDestroy public void close() {
        cleanup.shutdownNow();
        worker.shutdownNow();
        jobs.values().forEach(Job::destroy);
        jobs.clear();
    }

    private final class Job {
        private final String id;
        private final AutoProcessRequest options;
        private final Map<ProcessingStage, Step> steps = new EnumMap<>(ProcessingStage.class);
        private InMemoryMultipartFile upload;
        private AutoProcessOutcome result;
        private String state = "QUEUED";
        private String errorCode;
        private String message;
        private com.ocworkdone.passport.api.CropFailureResponse cropFailure;
        private long finishedAt = Long.MAX_VALUE;
        private boolean cancelled;
        private boolean slotReleased;
        private ProcessingStage currentStage;
        private Thread runner;
        private Future<?> task;

        Job(String id, InMemoryMultipartFile upload, AutoProcessRequest options) {
            this.id = id; this.upload = upload; this.options = options;
            for (ProcessingStage stage : ProcessingStage.values()) steps.put(stage, new Step(ProcessingStepState.PENDING, null));
        }

        synchronized void setTask(Future<?> task) { this.task = task; }
        synchronized void setWorker(Thread thread) { runner = thread; }
        synchronized boolean isCancelled() { return cancelled; }
        synchronized boolean isTerminal() { return state.equals("COMPLETED") || state.equals("FAILED") || state.equals("CANCELLED"); }
        synchronized long finishedAt() { return finishedAt; }
        synchronized MultipartFile upload() { return upload; }
        AutoProcessRequest options() { return options; }
        synchronized void releaseUpload() { if (upload != null) upload.clear(); upload = null; }

        synchronized void destroy() {
            releaseUpload();
            if (result != null) {
                clearBytes(result.cropJpeg());
                clearBytes(result.foregroundPng());
                clearBytes(result.photoPng());
                clearBytes(result.sheetPng());
                clearBytes(result.pdf());
                result = null;
            }
        }

        synchronized void update(ProcessingStage stage, ProcessingStepState status, String code) {
            if (cancelled) throw new CancellationException("Photo processing was cancelled.");
            if (state.equals("FAILED")) return;
            if (status == ProcessingStepState.RUNNING) { state = "RUNNING"; currentStage = stage; }
            if (status == ProcessingStepState.COMPLETED && currentStage == stage) currentStage = null;
            steps.put(stage, new Step(status, code));
            if (status == ProcessingStepState.FAILED) fail(code == null ? "PROCESSING_FAILED" : code, "Photo processing could not continue at " + stage.name().toLowerCase().replace('_', ' ') + ".");
        }

        synchronized void complete(AutoProcessOutcome outcome) {
            if (cancelled || state.equals("FAILED")) return;
            long resultBytes = length(outcome.cropJpeg()) + length(outcome.foregroundPng()) + length(outcome.photoPng()) + length(outcome.sheetPng()) + length(outcome.pdf());
            if (resultBytes > MAX_RETAINED_RESULT_BYTES) {
                clearBytes(outcome.cropJpeg()); clearBytes(outcome.foregroundPng()); clearBytes(outcome.photoPng());
                clearBytes(outcome.sheetPng()); clearBytes(outcome.pdf());
                steps.put(ProcessingStage.PREPARE_PREVIEW, new Step(ProcessingStepState.FAILED, "RESULT_TOO_LARGE"));
                fail("RESULT_TOO_LARGE", "The generated photo, A4 sheet, and PDF exceed the bounded result limit.");
                return;
            }
            result = outcome;
            state = "COMPLETED";
            finish();
        }

        synchronized void fail(String code, String detail) {
            if (cancelled || state.equals("FAILED")) return;
            if (currentStage != null && steps.get(currentStage).status() == ProcessingStepState.RUNNING)
                steps.put(currentStage, new Step(ProcessingStepState.FAILED, code));
            state = "FAILED";
            errorCode = code;
            message = detail;
            for (ProcessingStage stage : ProcessingStage.values()) {
                if (steps.get(stage).status() == ProcessingStepState.PENDING) steps.put(stage, new Step(ProcessingStepState.SKIPPED, null));
            }
            finish();
        }

        synchronized void fail(com.ocworkdone.passport.api.CropFailureResponse failure) {
            cropFailure = failure;
            fail(failure.code(), failure.message());
        }

        synchronized void cancel() {
            boolean wasActive = state.equals("RUNNING") || state.equals("QUEUED");
            cancelled = true;
            state = "CANCELLED";
            message = "Processing was cancelled.";
            if (wasActive && runner != null) runner.interrupt();
            else destroy();
            if (task != null && runner == null) {
                task.cancel(false);
                releaseSlot();
            }
            finish();
        }

        synchronized void cancelled() {
            cancelled = true;
            state = "CANCELLED";
            message = "Processing was cancelled.";
            destroy();
            finish();
        }

        synchronized AutoProcessJobStatusResponse snapshot() {
            List<ProcessingStepResponse> views = new ArrayList<>();
            for (ProcessingStage stage : ProcessingStage.values()) {
                Step step = steps.get(stage);
                views.add(new ProcessingStepResponse(stage.name(), step.status().name(), step.errorCode()));
            }
            return new AutoProcessJobStatusResponse(id, state, List.copyOf(views), errorCode, message, cropFailure);
        }

        synchronized AutoProcessOutcome result() {
            if (!state.equals("COMPLETED") || result == null)
                throw new ApiException(HttpStatus.CONFLICT, "PROCESSING_JOB_NOT_COMPLETE", "The final photo and A4 output are not ready.");
            return result;
        }

        private void finish() { if (isTerminal()) finishedAt = System.nanoTime(); }
        private static long length(byte[] bytes) { return bytes == null ? 0 : bytes.length; }
        private static void clearBytes(byte[] bytes) { if (bytes != null) java.util.Arrays.fill(bytes, (byte) 0); }
        synchronized void releaseSlot() {
            if (!slotReleased) { slotReleased = true; processingSlot.release(); }
        }
        private record Step(ProcessingStepState status, String errorCode) { }
    }
}
