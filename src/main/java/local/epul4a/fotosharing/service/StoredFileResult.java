package local.epul4a.fotosharing.service;

public record StoredFileResult(
        String storageFilename,
        String thumbnailFilename,
        String contentType,
        long sizeBytes
) {}