package ru.netology.diploma.exception;

public class FileReadException extends FileStorageException {
    public FileReadException(String message, Throwable cause) {
        super(message, cause);
    }
}
