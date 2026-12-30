package mygit.service;

import mygit.algorithms.Hasher;
import mygit.core.ChangeType;
import mygit.core.Commit;
import mygit.core.Repository;
import mygit.core.StagedFile;
import mygit.core.TrackedFile;
import mygit.datastructures.AVLTree;
import mygit.datastructures.MyArrayList;
import mygit.exceptions.GitException;
import mygit.storage.IRepositoryStorage;
import mygit.storage.IFileManager;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;

public class CommitService
{

    private final RepositoryService repositoryService;
    private final IRepositoryStorage storage;
    private final WorkspaceService workspaceService;
    private final IFileManager fileManager;

    public CommitService(RepositoryService repositoryService, IRepositoryStorage storage, WorkspaceService workspaceService,IFileManager fileManager)
    {
        this.repositoryService = repositoryService;
        this.storage = storage;
        this.workspaceService = workspaceService;
        this.fileManager = fileManager;
    }

    public String commit(String message) {

        Repository repo = repositoryService.getRepository();

        checkCanCommit(repo, message);

        String commitId = createCommit(repo, message);

        return "[" + repo.getCurrentBranch() + " " + commitId + "] " + message;
    }

    private void checkCanCommit(Repository repo, String message) {

        if (!repo.getConfig().isRegistered()) {
            throw new GitException("Please run git register first.");
        }

        if (repo.isDetached()) {
            throw new GitException("Cannot commit in detached HEAD.");
        }

        if (repo.isMerging()) {
            throw new GitException("Cannot commit while merging. Resolve conflicts first.");
        }

        if (repo.getStagingArea().isEmpty()) {
            throw new GitException("Nothing to commit.");
        }

        if (message.trim().isEmpty()) {
            throw new GitException("Commit message cannot be empty.");
        }
    }


    String createCommit(Repository repo, String message) {

        String parentId = repo.getCurrentCommit();

        String name = repo.getConfig().getName();
        String email = repo.getConfig().getEmail();

        long timestamp = System.currentTimeMillis();

        AVLTree<TrackedFile> files = copyParentFiles(repo, parentId);

        removeAndUpdate(repo, files);

        String commitId = createCommitId(parentId, files, name, email, timestamp, message);

        setSourceCommit(repo, files, commitId);

        Commit commit = new Commit(commitId, parentId, name, email, timestamp, message, files);

        saveCommit(repo, commit);

        return commitId;
    }

    private AVLTree<TrackedFile> copyParentFiles(Repository repo, String parentId) {

        AVLTree<TrackedFile> files = new AVLTree<>();

        if (parentId == null) {
            return files;
        }

        MyArrayList<TrackedFile> parentFiles = repo.getCommits().search(parentId).getFiles().inOrder();

        for (int i = 0; i < parentFiles.size(); i++) {

            TrackedFile file = parentFiles.get(i);

            files.insert(file.getPath(), file);
        }

        return files;
    }


    private void removeAndUpdate(Repository repo, AVLTree<TrackedFile> files) {

        MyArrayList<StagedFile> stagedFiles = repo.getStagingArea().getFiles();

        for (int i = 0; i < stagedFiles.size(); i++) {

            StagedFile file = stagedFiles.get(i);

            if (file.getType() == ChangeType.DELETED) {
                files.remove(file.getPath());

            } else {
                files.insert(file.getPath(), new TrackedFile(file.getPath(), file.getHash(), null));
            }
        }
    }

    private String createCommitId(String parentId, AVLTree<TrackedFile> files, String name,
                                  String email, long timestamp, String message) {

        StringBuilder content = new StringBuilder();

        content.append("parent=" + parentId + "\n");

        MyArrayList<TrackedFile> list = files.inOrder();

        for (int i = 0; i < list.size(); i++) {
            content.append(list.get(i).getPath() + "\t" + list.get(i).getHash() + "\n");
        }

        content.append("author=" + name + " " + email + "\n");
        content.append("timestamp=" + timestamp + "\n");
        content.append("message=" + message);

        return Hasher.hash("commit", content.toString().getBytes(StandardCharsets.UTF_8));
    }


    private void setSourceCommit(Repository repo, AVLTree<TrackedFile> files, String commitId) {

        MyArrayList<StagedFile> stagedFiles = repo.getStagingArea().getFiles();

        for (int i = 0; i < stagedFiles.size(); i++) {

            StagedFile file = stagedFiles.get(i);

            if (file.getType() != ChangeType.DELETED) {

                files.insert(file.getPath(), new TrackedFile(file.getPath(), file.getHash(), commitId));
            }
        }
    }

    private void saveCommit(Repository repo, Commit commit) {

        storage.saveCommit(repo, commit);

        repo.getCommits().insert(commit.getHash(), commit);

        String branch = repo.getCurrentBranch();

        repo.getBranches().addCommit(branch, commit.getHash());
        repo.getRefTable().set(branch, commit.getHash());

        storage.saveBranches(repo);

        repo.getStagingArea().clear();
        storage.clearStaging(repo);
    }

    // بررسی شرایط لازم برای بازگردانی تغییرات یک کامیت
    private void checkCanRevert(Repository repo) {

        if (!repo.getConfig().isRegistered()) {
            throw new GitException("Please run git register first.");
        }

        if (repo.isDetached()) {
            throw new GitException("Cannot revert in detached HEAD.");
        }

        if (repo.isMerging()) {
            throw new GitException("Cannot revert while merging.");
        }

        if (repo.getCurrentCommit() == null) {
            throw new GitException("No commits yet.");
        }

        if (!repo.getStagingArea().isEmpty()) {
            throw new GitException("Staging area is not empty.");
        }

        if (!workspaceService.isClean()) {
            throw new GitException("Working area is not clean.");
        }
    }

    private boolean isAncestor(Repository repo, String commitId) {

        String current = repo.getCurrentCommit();

        while (current != null) {

            if (current.equals(commitId)) {
                return true;
            }

            current = repo.getCommits().search(current).getParentHash();
        }

        return false;
    }

    private MyArrayList<String> getChangedPaths(AVLTree<TrackedFile> files,
                                                AVLTree<TrackedFile> parentFiles) {

        MyArrayList<String> paths = new MyArrayList<>();

        MyArrayList<TrackedFile> list = files.inOrder();

        for (int i = 0; i < list.size(); i++) {

            TrackedFile file = list.get(i);

            TrackedFile parentFile = parentFiles.search(file.getPath());

            if (parentFile == null ||
                    !file.getHash().equals(parentFile.getHash())) {

                paths.add(file.getPath());
            }
        }

        MyArrayList<TrackedFile> parentList = parentFiles.inOrder();

        for (int i = 0; i < parentList.size(); i++) {

            TrackedFile file = parentList.get(i);

            if (!files.contains(file.getPath())) {

                paths.add(file.getPath());
            }
        }

        return paths;
    }

    private boolean sameContent(TrackedFile first, TrackedFile second) {

        if (first == null && second == null) {
            return true;
        }

        if (first == null || second == null) {
            return false;
        }

        return first.getHash().equals(second.getHash());
    }


    private void checkRevertChanges(MyArrayList<String> paths,AVLTree<TrackedFile> files,AVLTree<TrackedFile> headFiles)
    {

        for (int i = 0; i < paths.size(); i++) {

            String path = paths.get(i);

            TrackedFile file = files.search(path);

            TrackedFile headFile = headFiles.search(path);

            if (!sameContent(file, headFile)) {
                throw new GitException("Cannot revert because file has changed: " + path);
            }
        }
    }

    private AVLTree<TrackedFile> getFiles(Repository repo, String commitId) {

        if (commitId == null) {
            return new AVLTree<>();
        }

        return repo.getCommits().search(commitId).getFiles();
    }

    private void applyRevert(Repository repo,MyArrayList<String> paths,AVLTree<TrackedFile> parentFiles,AVLTree<TrackedFile> headFiles)
    {

        for (int i = 0; i < paths.size(); i++) {

            String path = paths.get(i);

            TrackedFile parentFile = parentFiles.search(path);

            TrackedFile headFile = headFiles.search(path);

            StagedFile file;

            if (parentFile == null) {

                workspaceService.removeFile(repo, path);

                file = new StagedFile(path, null, ChangeType.DELETED);

            } else {

                byte[] content = storage.readCommitFile(repo, parentFile);

                String fullPath = Path.of(repo.getPath(), path).toString();

                fileManager.writeBytes(fullPath, content);

                ChangeType type = ChangeType.MODIFIED;

                if (headFile == null) {
                    type = ChangeType.ADDED;
                }

                file = new StagedFile(path, parentFile.getHash(), type);
            }

            repo.getStagingArea().add(file);

            storage.stageFile(repo, file);
        }

        storage.saveStaging(repo);
    }

    public String revert(String commitId) {

        Repository repo = repositoryService.getRepository();

        checkCanRevert(repo);

        Commit commit = repo.getCommits().search(commitId);

        if (commit == null) {
            throw new GitException("Commit not found: " + commitId);
        }

        if (!isAncestor(repo, commitId)) {
            throw new GitException("Commit is not in current branch history.");
        }

        AVLTree<TrackedFile> files = commit.getFiles();

        AVLTree<TrackedFile> parentFiles = getFiles(repo, commit.getParentHash());

        AVLTree<TrackedFile> headFiles = getFiles(repo, repo.getCurrentCommit());

        MyArrayList<String> paths = getChangedPaths(files, parentFiles);

        checkRevertChanges(paths, files, headFiles);

        applyRevert(repo, paths, parentFiles, headFiles);

        String message = "Revert \"" + commit.getMessage() + "\"";

        String newCommitId = createCommit(repo, message);

        return "[" + repo.getCurrentBranch() + " "+ newCommitId + "] " + message;

    }
}