package com.ocworkdone.passport.face;

import ai.onnxruntime.OnnxJavaType;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import ai.onnxruntime.TensorInfo;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.FloatBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import jakarta.annotation.PreDestroy;
import com.ocworkdone.passport.domain.CropRectangle;

/** CPU YuNet inference through the existing ONNX Runtime dependency. */
public final class YuNetFaceDetector implements FaceDetector {
    static final int INPUT_SIZE = 640;
    static final double MINIMUM_CONFIDENCE = 0.65;
    private static final int[] STRIDES = {8, 16, 32};
    private static final double CANDIDATE_THRESHOLD = 0.35;
    private static final double NMS_THRESHOLD = 0.30;
    private static final int MAX_CANDIDATES = 1000;
    private static final long MAX_MODEL_BYTES = 4L * 1024 * 1024;
    private static final String MODEL_SHA256 = "8f2383e4dd3cfbb4553ea8718107fc0423210dc964f9f4280604804ed2552fa4";
    private static final Semaphore INFERENCE_SLOT = new Semaphore(1);

    private final Path modelPath;
    private volatile OrtSession session;

    public YuNetFaceDetector(String configuredPath) {
        this.modelPath = configuredPath == null || configuredPath.isBlank() ? null : Path.of(configuredPath);
    }

    @Override
    public FaceDetectionResult detect(BufferedImage normalizedImage) {
        if (normalizedImage == null || normalizedImage.getWidth() < 1 || normalizedImage.getHeight() < 1) {
            throw new IllegalArgumentException("A non-empty normalized image is required.");
        }
        boolean acquired;
        try {
            acquired = INFERENCE_SLOT.tryAcquire(30, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new FaceDetectorUnavailableException("Local face detection was interrupted.", exception);
        }
        if (!acquired) throw new FaceDetectorUnavailableException("Local face detection is busy.", null);
        try {
            PreparedInput prepared = prepare(normalizedImage);
            try (OnnxTensor input = OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), FloatBuffer.wrap(prepared.tensor()),
                         new long[]{1, 3, INPUT_SIZE, INPUT_SIZE});
                 OrtSession.Result outputs = session().run(Map.of("input", input))) {
                List<Candidate> candidates = decode(outputs, prepared);
                List<FaceDetection> faces = suppressOverlaps(candidates).stream()
                        .map(candidate -> toFace(candidate, prepared))
                        .filter(java.util.Objects::nonNull)
                        .toList();
                return FaceDetectionResult.of(faces, MINIMUM_CONFIDENCE);
            }
        } catch (OrtException | IOException | RuntimeException exception) {
            if (exception instanceof FaceDetectorUnavailableException unavailable) throw unavailable;
            throw new FaceDetectorUnavailableException("The local YuNet model could not complete inference.", exception);
        } finally {
            INFERENCE_SLOT.release();
        }
    }

    private OrtSession session() throws OrtException, IOException {
        OrtSession current = session;
        if (current != null) return current;
        synchronized (this) {
            if (session != null) return session;
            if (modelPath == null || !Files.isRegularFile(modelPath)) {
                throw new FaceDetectorUnavailableException(
                        "The local YuNet model is not installed. Run scripts/download-yunet.ps1.", null);
            }
            long size = Files.size(modelPath);
            if (size < 100_000 || size > MAX_MODEL_BYTES || !MODEL_SHA256.equals(sha256(modelPath))) {
                throw new FaceDetectorUnavailableException("The local YuNet model failed its size or SHA-256 check.", null);
            }
            OrtSession.SessionOptions options = new OrtSession.SessionOptions();
            try {
                options.setIntraOpNumThreads(Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors())));
                options.setInterOpNumThreads(1);
                OrtSession loaded = OrtEnvironment.getEnvironment().createSession(modelPath.toString(), options);
                try {
                    validateMetadata(loaded);
                    session = loaded;
                    return loaded;
                } catch (RuntimeException exception) {
                    loaded.close();
                    throw exception;
                }
            } finally {
                options.close();
            }
        }
    }

    private static PreparedInput prepare(BufferedImage source) {
        double scale = Math.min((double) INPUT_SIZE / source.getWidth(), (double) INPUT_SIZE / source.getHeight());
        int width = Math.max(1, Math.min(INPUT_SIZE, (int) Math.round(source.getWidth() * scale)));
        int height = Math.max(1, Math.min(INPUT_SIZE, (int) Math.round(source.getHeight() * scale)));
        int left = (INPUT_SIZE - width) / 2;
        int top = (INPUT_SIZE - height) / 2;

        BufferedImage bgr = new BufferedImage(INPUT_SIZE, INPUT_SIZE, BufferedImage.TYPE_3BYTE_BGR);
        Graphics2D graphics = bgr.createGraphics();
        try {
            graphics.setColor(Color.BLACK);
            graphics.fillRect(0, 0, INPUT_SIZE, INPUT_SIZE);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(source, left, top, left + width, top + height,
                    0, 0, source.getWidth(), source.getHeight(), null);
        } finally {
            graphics.dispose();
        }

        byte[] pixels = ((DataBufferByte) bgr.getRaster().getDataBuffer()).getData();
        float[] tensor = new float[3 * INPUT_SIZE * INPUT_SIZE];
        int plane = INPUT_SIZE * INPUT_SIZE;
        for (int pixel = 0; pixel < plane; pixel++) {
            int offset = pixel * 3;
            tensor[pixel] = Byte.toUnsignedInt(pixels[offset]);
            tensor[plane + pixel] = Byte.toUnsignedInt(pixels[offset + 1]);
            tensor[2 * plane + pixel] = Byte.toUnsignedInt(pixels[offset + 2]);
        }
        bgr.flush();
        return new PreparedInput(tensor, source.getWidth(), source.getHeight(), scale, left, top, width, height);
    }

    private static List<Candidate> decode(OrtSession.Result outputs, PreparedInput prepared) throws OrtException {
        List<Candidate> candidates = new ArrayList<>();
        for (int level = 0; level < STRIDES.length; level++) {
            int stride = STRIDES[level];
            float[][][] classification = output(outputs, "cls_" + stride, 1);
            float[][][] objectness = output(outputs, "obj_" + stride, 1);
            float[][][] boxes = output(outputs, "bbox_" + stride, 4);
            float[][][] keypoints = output(outputs, "kps_" + stride, 10);
            int gridWidth = INPUT_SIZE / stride;
            int gridHeight = INPUT_SIZE / stride;
            int cells = gridWidth * gridHeight;
            if (classification[0].length != cells || objectness[0].length != cells
                    || boxes[0].length != cells || keypoints[0].length != cells) {
                throw new IllegalArgumentException("YuNet output dimensions do not match the configured input.");
            }
            for (int index = 0; index < cells; index++) {
                double classScore = clamp01(classification[0][index][0]);
                double objectScore = clamp01(objectness[0][index][0]);
                double score = Math.sqrt(classScore * objectScore);
                if (!Double.isFinite(score) || score < CANDIDATE_THRESHOLD) continue;

                int column = index % gridWidth;
                int row = index / gridWidth;
                float[] box = boxes[0][index];
                double centerX = (column + box[0]) * stride;
                double centerY = (row + box[1]) * stride;
                double boxWidth = Math.exp(box[2]) * stride;
                double boxHeight = Math.exp(box[3]) * stride;
                if (!Double.isFinite(boxWidth) || !Double.isFinite(boxHeight) || boxWidth <= 0 || boxHeight <= 0) continue;
                double x = centerX - boxWidth / 2;
                double y = centerY - boxHeight / 2;
                double[] landmarks = new double[10];
                float[] points = keypoints[0][index];
                for (int point = 0; point < 5; point++) {
                    landmarks[point * 2] = (points[point * 2] + column) * stride;
                    landmarks[point * 2 + 1] = (points[point * 2 + 1] + row) * stride;
                }
                candidates.add(new Candidate(x, y, boxWidth, boxHeight, score, landmarks));
            }
        }
        candidates.sort(Comparator.comparingDouble(Candidate::score).reversed());
        if (candidates.size() > MAX_CANDIDATES) return new ArrayList<>(candidates.subList(0, MAX_CANDIDATES));
        return candidates;
    }

    private static float[][][] output(OrtSession.Result outputs, String name, int channels) throws OrtException {
        Object value = outputs.get(name).orElseThrow().getValue();
        if (!(value instanceof float[][][] tensor) || tensor.length != 1
                || tensor[0].length == 0 || tensor[0][0].length != channels) {
            throw new IllegalArgumentException("YuNet returned an unsupported " + name + " tensor.");
        }
        return tensor;
    }

    private static List<Candidate> suppressOverlaps(List<Candidate> candidates) {
        List<Candidate> kept = new ArrayList<>();
        for (Candidate candidate : candidates) {
            if (kept.stream().noneMatch(existing -> intersectionOverUnion(candidate, existing) > NMS_THRESHOLD)) {
                kept.add(candidate);
            }
        }
        return kept;
    }

    private static double intersectionOverUnion(Candidate first, Candidate second) {
        double left = Math.max(first.x(), second.x());
        double top = Math.max(first.y(), second.y());
        double right = Math.min(first.x() + first.width(), second.x() + second.width());
        double bottom = Math.min(first.y() + first.height(), second.y() + second.height());
        double intersection = Math.max(0, right - left) * Math.max(0, bottom - top);
        double union = first.width() * first.height() + second.width() * second.height() - intersection;
        return union <= 0 ? 0 : intersection / union;
    }

    private static FaceDetection toFace(Candidate candidate, PreparedInput prepared) {
        double left = (candidate.x() - prepared.padLeft()) / prepared.scale();
        double top = (candidate.y() - prepared.padTop()) / prepared.scale();
        double right = (candidate.x() + candidate.width() - prepared.padLeft()) / prepared.scale();
        double bottom = (candidate.y() + candidate.height() - prepared.padTop()) / prepared.scale();
        int x = Math.max(0, (int) Math.floor(left));
        int y = Math.max(0, (int) Math.floor(top));
        int clippedRight = Math.min(prepared.sourceWidth(), (int) Math.ceil(right));
        int clippedBottom = Math.min(prepared.sourceHeight(), (int) Math.ceil(bottom));
        if (x >= clippedRight || y >= clippedBottom) return null;
        CropRectangle bounds = new CropRectangle(x, y, clippedRight - x, clippedBottom - y);
        String[] names = {"rightEye", "leftEye", "nose", "rightMouthCorner", "leftMouthCorner"};
        List<FaceLandmark> landmarks = new ArrayList<>(5);
        for (int index = 0; index < names.length; index++) {
            double landmarkX = (candidate.landmarks()[index * 2] - prepared.padLeft()) / prepared.scale();
            double landmarkY = (candidate.landmarks()[index * 2 + 1] - prepared.padTop()) / prepared.scale();
            landmarks.add(new FaceLandmark(names[index], landmarkX, landmarkY));
        }
        return new FaceDetection(bounds, candidate.score(), landmarks);
    }

    private static double clamp01(float value) {
        if (!Float.isFinite(value)) return 0;
        return Math.max(0, Math.min(1, value));
    }

    private static void validateMetadata(OrtSession activeSession) throws OrtException {
        var input = activeSession.getInputInfo().get("input");
        if (input == null || !(input.getInfo() instanceof TensorInfo info)
                || info.type != OnnxJavaType.FLOAT
                || !java.util.Arrays.equals(info.getShape(), new long[]{1, 3, INPUT_SIZE, INPUT_SIZE})) {
            throw new IllegalArgumentException("YuNet input metadata does not match NCHW float32 1x3x640x640.");
        }
        for (int stride : STRIDES) {
            int cells = (INPUT_SIZE / stride) * (INPUT_SIZE / stride);
            validateOutput(activeSession, "cls_" + stride, cells, 1);
            validateOutput(activeSession, "obj_" + stride, cells, 1);
            validateOutput(activeSession, "bbox_" + stride, cells, 4);
            validateOutput(activeSession, "kps_" + stride, cells, 10);
        }
    }

    private static void validateOutput(OrtSession activeSession, String name, int cells, int channels) throws OrtException {
        var node = activeSession.getOutputInfo().get(name);
        if (node == null || !(node.getInfo() instanceof TensorInfo info)
                || info.type != OnnxJavaType.FLOAT
                || !java.util.Arrays.equals(info.getShape(), new long[]{1, cells, channels})) {
            throw new IllegalArgumentException("YuNet output metadata is incompatible for " + name + ".");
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

    @PreDestroy
    public synchronized void close() {
        if (session != null) {
            try {
                session.close();
            } catch (OrtException ignored) {
                // Shutdown has no useful recovery path; no model data is written to disk.
            }
            session = null;
        }
    }

    private record PreparedInput(float[] tensor, int sourceWidth, int sourceHeight, double scale,
                                 int padLeft, int padTop, int resizedWidth, int resizedHeight) { }

    private record Candidate(double x, double y, double width, double height, double score, double[] landmarks) { }
}
