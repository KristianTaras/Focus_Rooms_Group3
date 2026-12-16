package hr.algebra.export;

// Gotova datoteka spremna za preuzimanje ili dijeljenje
public record ExportedNote(String fileName, String contentType, byte[] content) {}