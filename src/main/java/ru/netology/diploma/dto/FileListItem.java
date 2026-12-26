package ru.netology.diploma.dto;

public class FileListItem {
    private String filename;
    private Integer size;

    public FileListItem() {
    }

    public FileListItem(String filename, Integer size) {
        this.filename = filename;
        this.size = size;
    }

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public Integer getSize() {
        return size;
    }

    public void setSize(Integer size) {
        this.size = size;
    }
}
