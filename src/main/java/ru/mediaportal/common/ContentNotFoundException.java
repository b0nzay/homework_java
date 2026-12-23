package ru.mediaportal.common;

public class ContentNotFoundException extends RuntimeException {
    public ContentNotFoundException(String type, long id) {
        super(type + " с ID " + id + " не найден.");
    }
}
