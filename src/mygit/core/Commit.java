package mygit.core;

import mygit.datastructures.AVLTree;

public class Commit {

    private final String hash;
    private final String parentHash;

    private final String name;
    private final String email;

    private final long timestamp;
    private final String message;

    private final AVLTree<TrackedFile> files;

    public Commit(String hash, String parentHash,String name, String email,long timestamp, String message,AVLTree<TrackedFile> files)
    {

        this.hash = hash;
        this.parentHash = parentHash;
        this.name = name;
        this.email = email;
        this.timestamp = timestamp;
        this.message = message;
        this.files = files;
    }

    public String getHash() {
        return hash;
    }

    public String getParentHash() {
        return parentHash;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getMessage() {
        return message;
    }

    public AVLTree<TrackedFile> getFiles() {
        return files;
    }
}