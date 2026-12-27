package ru.netology.diploma.exception;

public class FileRenameException extends FileStorageException {
    public FileRenameException(String message, Throwable cause) {
        super(message, cause);
    }
}
