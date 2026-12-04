package com.tasklink.backend.academic.files;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Lob;
import java.util.Objects;

@Embeddable
public class StoredAcademicFile {

    private static final int MAX_BYTES = 10 * 1024 * 1024;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "content_type", nullable = false, length = 127)
    private String contentType;

    @Lob
    @Column(name = "file_content", nullable = false)
    private byte[] content;

    protected StoredAcademicFile() {}

    public StoredAcademicFile(String fileName, String contentType, byte[] content) {
        String path = Objects.toString(fileName, "").replace('\\', '/');
        String name = path.substring(path.lastIndexOf('/') + 1).replaceAll("\\p{Cntrl}", "").strip();
        if (name.isEmpty() || name.equals(".") || name.equals("..") || name.length() > 255) {
            throw new IllegalArgumentException("El nombre del archivo no es válido.");
        }
        if (content == null || content.length == 0 || content.length > MAX_BYTES) {
            throw new IllegalArgumentException("El archivo debe contener datos y pesar hasta 10 MB.");
        }

        String type = Objects.toString(contentType, "").strip();
        if (type.length() > 127 || type.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("El tipo de archivo no es válido.");
        }
        this.fileName = name;
        this.contentType = type.isEmpty() ? "application/octet-stream" : type;
        this.content = content.clone();
    }

    public String getFileName() { return fileName; }
    public String getContentType() { return contentType; }
    public byte[] getContent() { return content.clone(); }
}
