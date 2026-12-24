package mygit.core;

public class Config {

    private String name;
    private String email;
    private String remotePath;

    public Config() {
        this.name = null;
        this.email = null;
        this.remotePath = null;
    }

    public void register(String name, String email) {
        this.name = name;
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getRemotePath() {
        return remotePath;
    }

    public void setRemotePath(String remotePath) {
        this.remotePath = remotePath;
    }

    public boolean isRegistered() {
        return name != null && email != null;
    }
}