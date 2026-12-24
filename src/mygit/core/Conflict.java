package mygit.core;

public class Conflict {

    private final String path;

    private final TrackedFile baseFile;
    private final TrackedFile oursFile;
    private final TrackedFile theirsFile;

    public Conflict(String path, TrackedFile baseFile,TrackedFile oursFile, TrackedFile theirsFile)
    {
        this.path = path;
        this.baseFile = baseFile;
        this.oursFile = oursFile;
        this.theirsFile = theirsFile;
    }

    public String getPath() {
        return path;
    }

    public TrackedFile getBaseFile() {
        return baseFile;
    }

    public TrackedFile getOursFile() {
        return oursFile;
    }

    public TrackedFile getTheirsFile() {
        return theirsFile;
    }
}