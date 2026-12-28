package com.ocworkdone.passport.background;

import ai.onnxruntime.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import com.ocworkdone.shared.exceptions.ApiException;

import jakarta.annotation.PreDestroy;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;

/** ONNX Runtime adapter, isolated from crop/layout logic. Loads only an explicitly configured local model. */
@Component
public final class OnnxBackgroundRemover implements BackgroundRemover {
    private static final long MAX_MODEL_BYTES = 100L * 1024 * 1024;
    private static final String MODNET_SHA256 = "07c308cf0fc7e6e8b2065a12ed7fc07e1de8febb7dc7839d7b7f15dd66584df9";
    private static final Semaphore INFERENCE_SLOT = new Semaphore(1);
    private final Path modelPath;
    private final ModNetPreprocessor preprocessor = new ModNetPreprocessor();
    private final MattePostProcessor postProcessor = new MattePostProcessor();
    private final AlphaCompositor compositor = new AlphaCompositor();
    private volatile OrtSession session;

    public OnnxBackgroundRemover(@Value("${oc-work-done.background.model-path:}") String configuredPath) {
        this.modelPath = StringUtils.hasText(configuredPath) ? Path.of(configuredPath) : null;
    }

    @Override public BufferedImage remove(BufferedImage input, Color backgroundColor) {
        return remove(input, backgroundColor, ignored -> { });
    }

    @Override public BufferedImage remove(BufferedImage input, Color backgroundColor,
                                          Consumer<BackgroundRemovalStep> progress) {
        if (input == null || backgroundColor == null) throw new IllegalArgumentException("Image and background color are required.");
        if (progress == null) throw new IllegalArgumentException("A processing observer is required.");
        try {
            INFERENCE_SLOT.acquire();
            try {
                OrtSession activeSession = session();
                MattingInput prepared = preprocessor.prepare(input);
                try (OnnxTensor tensor = OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), prepared.tensor(),
                        new long[]{1, 3, prepared.inferenceHeight(), prepared.inferenceWidth()});
                     OrtSession.Result result = activeSession.run(Map.of("input", tensor))) {
                    Object value = result.get("output").orElseThrow().getValue();
                    if (!(value instanceof float[][][][] output) || output.length != 1 || output[0].length != 1
                            || output[0][0].length != prepared.inferenceHeight()
                            || output[0][0][0].length != prepared.inferenceWidth())
                        throw modelUnavailable("The configured model returned an unsupported output tensor.", null);
                    float[] flattened = new float[prepared.inferenceWidth() * prepared.inferenceHeight()];
                    for (int y = 0; y < prepared.inferenceHeight(); y++)
                        System.arraycopy(output[0][0][y], 0, flattened, y * prepared.inferenceWidth(), prepared.inferenceWidth());
                    AlphaMatte matte = postProcessor.restore(flattened, prepared);
                    progress.accept(BackgroundRemovalStep.MASK_READY);
                    BufferedImage composed = compositor.composite(input, matte, backgroundColor);
                    progress.accept(BackgroundRemovalStep.COMPOSITE_READY);
                    return composed;
                } catch (OrtException exception) {
                    throw modelUnavailable("Local portrait inference could not be completed.", exception);
                }
            } finally { INFERENCE_SLOT.release(); }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "BACKGROUND_PROCESSING_BUSY", "Local portrait processing was interrupted.");
        }
    }

    private OrtSession session() {
        OrtSession current = session;
        if (current != null) return current;
        synchronized (this) {
            if (session != null) return session;
            if (modelPath == null || !Files.isRegularFile(modelPath))
                throw modelUnavailable("The local portrait model is not installed. Follow the documented model setup steps.", null);
            try {
                long size = Files.size(modelPath);
                if (size <= 0 || size > MAX_MODEL_BYTES) throw modelUnavailable("The configured model file has an invalid size.", null);
                if (!MODNET_SHA256.equals(sha256(modelPath)))
                    throw modelUnavailable("The configured local portrait model failed its integrity check.", null);
                OrtSession created = OrtEnvironment.getEnvironment().createSession(modelPath.toString(), new OrtSession.SessionOptions());
                try {
                    validateMetadata(created);
                    session = created;
                    return created;
                } catch (Exception invalidModel) {
                    created.close();
                    throw invalidModel;
                }
            } catch (Exception exception) {
                if (exception instanceof ApiException apiException) throw apiException;
                throw modelUnavailable("The configured local portrait model could not be initialized.", exception);
            }
        }
    }

    private static String sha256(Path path) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (var input = Files.newInputStream(path)) {
                byte[] buffer = new byte[8192];
                for (int read; (read = input.read(buffer)) != -1;) digest.update(buffer, 0, read);
            }
            return java.util.HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable in this Java runtime.", exception);
        }
    }

    private static void validateMetadata(OrtSession session) throws OrtException {
        NodeInfo input = session.getInputInfo().get("input");
        NodeInfo output = session.getOutputInfo().get("output");
        if (input == null || output == null || !(input.getInfo() instanceof TensorInfo inputInfo)
                || !(output.getInfo() instanceof TensorInfo outputInfo)
                || !compatibleShape(inputInfo.getShape(), new long[]{1,3,-1,-1})
                || !compatibleShape(outputInfo.getShape(), new long[]{1,1,-1,-1})
                || inputInfo.type != OnnxJavaType.FLOAT || outputInfo.type != OnnxJavaType.FLOAT)
            throw new IllegalArgumentException("ONNX metadata does not match: inputs=" + session.getInputInfo()
                    + "; outputs=" + session.getOutputInfo());
    }

    private static boolean compatibleShape(long[] actual, long[] expected) {
        if (actual.length != expected.length) return false;
        for (int i = 0; i < actual.length; i++)
            if (expected[i] != -1 && actual[i] != -1 && actual[i] != expected[i]) return false;
        return true;
    }

    private static ApiException modelUnavailable(String message, Throwable cause) {
        ApiException exception = new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "BACKGROUND_MODEL_UNAVAILABLE", message);
        if (cause != null) exception.initCause(cause);
        return exception;
    }

    @PreDestroy public synchronized void close() {
        if (session != null) { try { session.close(); } catch (OrtException ignored) { } session = null; }
    }
}
