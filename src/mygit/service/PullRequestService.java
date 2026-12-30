package mygit.service;

import mygit.core.Commit;
import mygit.core.PullRequest;
import mygit.core.PullRequestStatus;
import mygit.core.Repository;
import mygit.datastructures.MyArrayList;
import mygit.exceptions.GitException;
import mygit.storage.IRepositoryStorage;

public class PullRequestService {

    private final RepositoryService repositoryService;
    private final IRepositoryStorage storage;

    public PullRequestService(RepositoryService repositoryService,IRepositoryStorage storage)
    {

        this.repositoryService = repositoryService;
        this.storage = storage;
    }


    public String create(String sendingBranch,String targetBranch,String message)
    {
        Repository remote = getRemote();

        checkBranches(remote, sendingBranch, targetBranch);

        checkOpenRequest(remote);

        checkFastForward(remote, sendingBranch, targetBranch);

        if (message == null || message.isBlank()) {
            throw new GitException("Pull request title cannot be empty.");
        }

        int id = remote.generatePullRequestId();

        PullRequest request = new PullRequest(id,sendingBranch,targetBranch,message,System.currentTimeMillis());

        remote.addPullRequest(request);

        storage.savePullRequests(remote);

        return "Pull request #" + id + " created.";
    }


    public String list() {

        Repository remote = getRemote();

        MyArrayList<PullRequest> requests = remote.getPullRequests();

        if (requests.isEmpty()) {
            return "No pull requests found.";
        }

        StringBuilder text = new StringBuilder();

        for (int i = 0; i < requests.size(); i++) {

            PullRequest request = requests.get(i);

            text.append("#").append(request.getId())
                    .append(" ")
                    .append(request.getMessage())
                    .append(" | ")
                    .append(request.getSendingBranch())
                    .append(" -> ")
                    .append(request.getTargetBranch())
                    .append(" | ")
                    .append(request.getStatus())
                    .append("\n");
        }

        return text.toString();
    }

    public String reject(int id) {

        Repository remote = getRemote();

        PullRequest request = getOpenRequest(remote, id);

        request.setStatus(PullRequestStatus.REJECTED);

        storage.savePullRequests(remote);

        return "Pull request #" + id + " rejected.";
    }

    public String merge(int id) {

        Repository remote = getRemote();

        PullRequest request = getOpenRequest(remote, id);

        String sendingBranch = request.getSendingBranch();

        String targetBranch = request.getTargetBranch();

        checkBranches(remote, sendingBranch, targetBranch);

        checkFastForward(remote, sendingBranch, targetBranch);

        String sendingHead = remote.getRefTable().get(sendingBranch);

        String targetHead = remote.getRefTable().get(targetBranch);

        updateBranch(remote, targetBranch, targetHead, sendingHead);

        request.setStatus(PullRequestStatus.MERGED);

        storage.saveBranches(remote);

        storage.savePullRequests(remote);

        return "Pull request #" + id + " merged.";
    }

    private Repository getRemote() {

        Repository repo = repositoryService.getRepository();

        String remotePath = repo.getConfig().getRemotePath();

        if (remotePath == null || remotePath.isBlank()) {
            throw new GitException("Remote is not configured.");
        }

        if (!storage.exists(remotePath)) {
            throw new GitException("Remote repository not found.");
        }

        return storage.load(remotePath);
    }


    private void checkBranches(Repository remote,String sendingBranch,String targetBranch)
    {

        if (sendingBranch.equals(targetBranch)) {
            throw new GitException("Branches must be different.");
        }

        if (!remote.getBranches().contains(sendingBranch)) {
            throw new GitException("Source branch not found in remote.");
        }

        if (!remote.getBranches().contains(targetBranch)) {
            throw new GitException("Target branch not found in remote.");
        }

        if (remote.getRefTable().get(sendingBranch) == null) {
            throw new GitException("Source branch has no commits.");
        }

        if (remote.getRefTable().get(targetBranch) == null) {
            throw new GitException("Target branch has no commits.");
        }
    }


    private void checkOpenRequest(Repository remote) {

        MyArrayList<PullRequest> requests =remote.getPullRequests();

        for (int i = 0; i < requests.size(); i++) {

            PullRequest request = requests.get(i);

            if (request.getStatus() == PullRequestStatus.OPEN) {

                throw new GitException("Another pull request is already open.");
            }
        }
    }

    private PullRequest getOpenRequest(Repository remote, int id) {

        PullRequest request = remote.getPullRequest(id);

        if (request == null) {
            throw new GitException("Pull request not found: " + id);
        }

        if (request.getStatus() != PullRequestStatus.OPEN) {
            throw new GitException("Pull request is not open.");
        }

        return request;
    }


    private void checkFastForward(Repository remote, String sendingBranch,String targetBranch)
    {
        String sendingHead = remote.getRefTable().get(sendingBranch);

        String targetHead = remote.getRefTable().get(targetBranch);

        String current = sendingHead;

        while (current != null) {

            if (current.equals(targetHead)) {
                return;
            }

            Commit commit = remote.getCommits().search(current);

            current = commit.getParentHash();
        }

        throw new GitException("Fast-forward merge is not possible.");
    }


    private void updateBranch(Repository remote,String targetBranch,String targetHead,String sendingHead)
    {

        MyArrayList<String> commits = new MyArrayList<>();

        String current = sendingHead;

        while (current != null && !current.equals(targetHead)) {

            commits.add(current);

            Commit commit = remote.getCommits().search(current);

            current = commit.getParentHash();
        }

        for (int i = commits.size() - 1; i >= 0; i--) {

            remote.getBranches().addCommit(targetBranch, commits.get(i));
        }

        remote.getRefTable().set(targetBranch, sendingHead);
    }
}