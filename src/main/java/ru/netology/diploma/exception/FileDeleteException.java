package ru.netology.diploma.exception;

public class FileDeleteException extends FileStorageException {
    public FileDeleteException(String message, Throwable cause) {
        super(message, cause);
    }
}
