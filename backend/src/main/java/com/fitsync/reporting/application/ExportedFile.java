package com.fitsync.reporting.application;

/** A report as a file to download (FR-28). */
public record ExportedFile(String fileName, String contentType, String content) {
}
