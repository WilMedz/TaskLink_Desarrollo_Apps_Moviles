package com.tasklink.backend.academic.files;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

public final class AcademicFileHttp {

    private AcademicFileHttp() {}

    public static StoredAcademicFile read(MultipartFile file) {
        try {
            return new StoredAcademicFile(file.getOriginalFilename(), file.getContentType(), file.getBytes());
        } catch (IOException | IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El archivo debe tener un nombre válido y pesar hasta 10 MB.", exception);
        }
    }

    public static ResponseEntity<byte[]> download(StoredAcademicFile file) {
        var disposition = ContentDisposition.attachment().filename(file.getFileName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(file.getContent());
    }
}
