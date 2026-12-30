package mygit.service;

import mygit.core.Commit;
import mygit.core.Repository;
import mygit.core.TrackedFile;
import mygit.datastructures.MyArrayList;
import mygit.exceptions.GitException;
import mygit.storage.IFileManager;
import mygit.storage.IRepositoryStorage;

import java.nio.file.Path;

public class RemoteService {

    private final RepositoryService repositoryService;
    private final WorkspaceService workspaceService;
    private final IRepositoryStorage storage;
    private final IFileManager fileManager;

    public RemoteService(RepositoryService repositoryService,WorkspaceService workspaceService,IRepositoryStorage storage,IFileManager fileManager)
    {

        this.repositoryService = repositoryService;
        this.workspaceService = workspaceService;
        this.storage = storage;
        this.fileManager = fileManager;
    }

    public void remote(String remotePath) {

        Repository repo = repositoryService.getRepository();

        remotePath = normalizePath(remotePath);

        if (remotePath.equals(normalizePath(repo.getPath()))) {
            throw new GitException("Remote cannot be the local repository.");
        }

        repo.getConfig().setRemotePath(remotePath);

        storage.saveConfig(repo);
    }

    public Repository clone(String remotePath, String localPath) {

        remotePath = normalizePath(remotePath);
        localPath = normalizePath(localPath);

        if (!storage.exists(remotePath)) {
            throw new GitException("Remote repository not found.");
        }

        checkEmptyPath(localPath);

        Repository source = storage.load(remotePath);

        Repository target = new Repository(localPath);

        storage.init(target);

        MyArrayList<String> branches = source.getBranches().getBranches();

        for (int i = 0; i < branches.size(); i++) {

            String branch = branches.get(i);

            syncBranch(source, target, branch);
        }

        target.getConfig().setRemotePath(remotePath);

        target.setCurrentBranch("main");

        storage.saveConfig(target);
        storage.saveHead(target);
        storage.saveBranches(target);

        writeWorkingFiles(target, target.getCurrentCommit());

        return target;
    }

    public void push(String branchName) {

        Repository local = repositoryService.getRepository();

        if (local.isMerging()) {
            throw new GitException("Cannot push while merging.");
        }

        checkBranch(local, branchName);

        String remotePath = getRemotePath(local);

        Repository remote;

        if (storage.exists(remotePath)) {

            remote = storage.load(remotePath);

        } else {

            checkEmptyPath(remotePath);

            remote = new Repository(remotePath);

            storage.init(remote);
        }

        String localHead = local.getRefTable().get(branchName);

        String remoteHead = remote.getRefTable().get(branchName);

        if (!isAncestor(local, remoteHead, localHead)) {
            throw new GitException("Push rejected. Remote branch has new commits.");
        }

        syncBranch(local, remote, branchName);
    }

    public void pull(String branchName) {

        Repository local = repositoryService.getRepository();

        checkCanPull(local);

        String remotePath = getRemotePath(local);

        if (!storage.exists(remotePath)) {
            throw new GitException("Remote repository not found.");
        }

        Repository remote = storage.load(remotePath);

        checkBranch(remote, branchName);

        String localHead = local.getRefTable().get(branchName);

        String remoteHead = remote.getRefTable().get(branchName);

        if (!isAncestor(remote, localHead, remoteHead)) {
            throw new GitException("Pull rejected. Local branch has unpushed commits.");
        }

        syncBranch(remote, local, branchName);

        if (branchName.equals(local.getCurrentBranch())) {

            if (localHead == null) {

                writeWorkingFiles(local, remoteHead);

            } else if (remoteHead != null && !localHead.equals(remoteHead))
            {
                workspaceService.replaceFiles(local, localHead, remoteHead);
            }
        }
    }

    private void checkCanPull(Repository repo) {

        if (repo.isMerging()) {
            throw new GitException("Cannot pull while merging.");
        }

        if (repo.isDetached()) {
            throw new GitException("Cannot pull in detached HEAD.");
        }

        if (!repo.getStagingArea().isEmpty()) {
            throw new GitException("Staging area is not empty.");
        }

        if (!workspaceService.isClean()) {
            throw new GitException("Working area is not clean.");
        }
    }

    private String getRemotePath(Repository repo) {

        String path = repo.getConfig().getRemotePath();

        if (path == null || path.isBlank()) {
            throw new GitException("Remote is not configured.");
        }

        return path;
    }

    private void checkBranch(Repository repo, String branchName) {

        if (!repo.getBranches().contains(branchName)) {
            throw new GitException("Branch not found: " + branchName);
        }
    }

    private void checkEmptyPath(String path) {

        if (!fileManager.exists(path)) {
            return;
        }

        if (!fileManager.isDirectory(path)) {
            throw new GitException("Invalid directory: " + path);
        }

        if (!fileManager.listFiles(path).isEmpty() || !fileManager.listDirectories(path).isEmpty())
        {
            throw new GitException("Directory is not empty: " + path);
        }
    }

    private String normalizePath(String path) {

        return Path.of(path).toAbsolutePath().normalize().toString();
    }

    private boolean isAncestor(Repository repo,String ancestor,String head)
    {

        if (ancestor == null) {
            return true;
        }

        String current = head;

        while (current != null) {

            if (current.equals(ancestor)) {
                return true;
            }

            Commit commit = repo.getCommits().search(current);

            if (commit == null) {
                return false;
            }

            current = commit.getParentHash();
        }

        return false;
    }


    private MyArrayList<Commit> getNewCommits(Repository source,Repository target, String head)
    {
        MyArrayList<Commit> commits = new MyArrayList<>();

        String current = head;

        while (current != null) {

            if (target.getCommits().search(current) != null) {
                break;
            }

            Commit commit = source.getCommits().search(current);

            if (commit == null) {
                throw new GitException("Commit not found: " + current);
            }

            commits.add(commit);

            current = commit.getParentHash();
        }

        return commits;
    }

    private void copyCommits(Repository source,Repository target,String head)
    {
        MyArrayList<Commit> commits = getNewCommits(source, target, head);


        for (int i = commits.size() - 1; i >= 0; i--) {

            Commit commit = commits.get(i);

            storage.copyCommit(source, target, commit);

            target.getCommits().insert(commit.getHash(), commit);
        }
    }

    private void createBranch(Repository source,Repository target,String branchName)
    {
        if (target.getBranches().contains(branchName)) {
            return;
        }

        String parent = source.getBranches().getParent(branchName);

        String forkCommit = source.getBranches().getForkCommitId(branchName);


        if (parent == null) {
            parent = "main";
        }

        if (!target.getBranches().contains(parent)) {

            createBranch(source, target, parent);
        }

        copyCommits(source, target, forkCommit);

        target.getBranches().insert(branchName, parent, forkCommit);

        target.getRefTable().set(branchName, forkCommit);
    }


    private void syncBranch(Repository source,Repository target,String branchName)
    {
        String sourceHead = source.getRefTable().get(branchName);

        copyCommits(source, target, sourceHead);

        createBranch(source, target, branchName);

        String targetHead = target.getRefTable().get(branchName);

        MyArrayList<String> commits = new MyArrayList<>();

        String current = sourceHead;

        while (current != null && !current.equals(targetHead)) {

            commits.add(current);

            Commit commit = source.getCommits().search(current);

            current = commit.getParentHash();
        }

        for (int i = commits.size() - 1; i >= 0; i--) {

            target.getBranches().addCommit(branchName, commits.get(i));
        }

        target.getRefTable().set(branchName, sourceHead);

        storage.saveBranches(target);
    }


    private void writeWorkingFiles(Repository repo, String commitId) {

        if (commitId == null) {
            return;
        }

        Commit commit = repo.getCommits().search(commitId);

        MyArrayList<TrackedFile> files = commit.getFiles().inOrder();

        for (int i = 0; i < files.size(); i++) {

            TrackedFile file = files.get(i);

            byte[] content = storage.readCommitFile(repo, file);

            String path = Path.of(repo.getPath(), file.getPath()).toString();

            fileManager.writeBytes(path, content);
        }
    }
}