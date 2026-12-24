package mygit.core;

import mygit.datastructures.BST;
import mygit.datastructures.BranchTree;
import mygit.datastructures.MyArrayList;

public class Repository {

    private final String path;
    private final Config config;
    private final BST<Commit> commits;
    private final BranchTree branches;
    private final RefTable refTable;
    private final StagingArea stagingArea;
    private String currentBranch;
    private String currentCommit;
    private MergeState mergeState;
    private final MyArrayList<PullRequest> pullRequests;
    private int nextPullRequestId;


    public Repository(String path)
    {
        this.path = path;
        config = new Config();
        commits = new BST<>();
        branches = new BranchTree();
        refTable = new RefTable();
        stagingArea = new StagingArea();
        currentBranch = "main";
        currentCommit = null;
        mergeState = null;
        refTable.set("main", null);
        pullRequests = new MyArrayList<>();
        nextPullRequestId = 1;
    }

    public String getPath() {
        return path;
    }

    public Config getConfig() {
        return config;
    }

    public BST<Commit> getCommits() {
        return commits;
    }

    public BranchTree getBranches() {
        return branches;
    }

    public RefTable getRefTable() {
        return refTable;
    }

    public StagingArea getStagingArea() {
        return stagingArea;
    }

    public String getCurrentBranch() {
        return currentBranch;
    }

    public String getCurrentCommit() {

        if (isDetached()) {
            return currentCommit;
        }

        return refTable.get(currentBranch);
    }

    public boolean isDetached() {
        return currentBranch == null;
    }

    public void setCurrentBranch(String branch) {
        currentBranch = branch;
        currentCommit = null;
    }

    public void setCurrentCommit(String hash) {
        currentBranch = null;
        currentCommit = hash;
    }

    public MergeState getMergeState() {
        return mergeState;
    }

    public void setMergeState(MergeState mergeState) {
        this.mergeState = mergeState;
    }

    public boolean isMerging() {
        return mergeState != null;
    }

    public void clearMergeState() {
        mergeState = null;
    }

    public void addPullRequest(PullRequest request) {

        pullRequests.add(request);

        if (request.getId() >= nextPullRequestId) {
            nextPullRequestId = request.getId() + 1;
        }
    }

    public MyArrayList<PullRequest> getPullRequests() {
        return pullRequests;
    }

    public PullRequest getPullRequest(int id) {

        for (int i = 0; i < pullRequests.size(); i++) {

            PullRequest request = pullRequests.get(i);

            if (request.getId() == id) {
                return request;
            }
        }

        return null;
    }

    public int generatePullRequestId() {
        return nextPullRequestId++;
    }
}