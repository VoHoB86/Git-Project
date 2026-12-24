package mygit.core;

public class PullRequest {

    private final int id;
    private final String sendingBranch;
    private final String targetBranch;
    private final String message;
    private final long timestamp;
    private PullRequestStatus status;

    public PullRequest(int id, String sendingBranch,String targetBranch, String message,long timestamp)
    {
        this.id = id;
        this.sendingBranch = sendingBranch;
        this.targetBranch = targetBranch;
        this.message = message;
        this.timestamp = timestamp;
        status = PullRequestStatus.OPEN;
    }

    public int getId() {
        return id;
    }

    public String getSendingBranch() {
        return sendingBranch;
    }

    public String getTargetBranch() {
        return targetBranch;
    }

    public String getMessage() {
        return message;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public PullRequestStatus getStatus() {
        return status;
    }

    public void setStatus(PullRequestStatus status) {
        this.status = status;
    }
}