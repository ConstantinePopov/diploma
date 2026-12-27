package ru.netology.diploma.exception;

public class FileWriteException extends FileStorageException {
    public FileWriteException(String message, Throwable cause) {
        super(message, cause);
    }
}
