package com.ocworkdone.passport.application;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.web.multipart.MultipartFile;

final class InMemoryMultipartFile implements MultipartFile {
    private final String name;
    private final String filename;
    private final String contentType;
    private byte[] bytes;

    InMemoryMultipartFile(String name, String filename, String contentType, byte[] bytes) {
        this.name = name;
        this.filename = filename;
        this.contentType = contentType;
        this.bytes = bytes;
    }

    @Override public String getName() { return name; }
    @Override public String getOriginalFilename() { return filename; }
    @Override public String getContentType() { return contentType; }
    @Override public boolean isEmpty() { return bytes == null || bytes.length == 0; }
    @Override public long getSize() { return bytes == null ? 0 : bytes.length; }
    @Override public byte[] getBytes() { return bytes == null ? new byte[0] : bytes.clone(); }
    @Override public InputStream getInputStream() { return new ByteArrayInputStream(bytes == null ? new byte[0] : bytes); }
    @Override public void transferTo(Path destination) throws IOException {
        if (bytes == null) throw new IOException("The in-memory upload is no longer available.");
        Files.write(destination, bytes);
    }
    @Override @Deprecated public void transferTo(java.io.File destination) throws IOException {
        transferTo(destination.toPath());
    }
    void clear() { bytes = null; }
}
