package ru.netology.diploma.exception;

public class DirectoryCreationException extends FileStorageException {
    public DirectoryCreationException(String message, Throwable cause) {
        super(message, cause);
    }
}
