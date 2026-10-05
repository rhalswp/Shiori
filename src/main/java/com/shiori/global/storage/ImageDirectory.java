package com.shiori.global.storage;

public enum ImageDirectory {

    REVIEW("reviews"),
    PROFILE("profiles");

    private final String path;

    ImageDirectory(String path) {
        this.path = path;
    }

    public String getPath() {
        return path;
    }
}