package mygit.core;

public class StagedFile {

    private final String path;
    private final String hash;
    private final ChangeType type;

    public StagedFile(String path, String hash, ChangeType type)
    {
        this.path = path;
        this.hash = hash;
        this.type = type;
    }

    public String getPath() {
        return path;
    }

    public String getHash() {
        return hash;
    }

    public ChangeType getType() {
        return type;
    }
}