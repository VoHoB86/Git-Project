package mygit.service;

import mygit.algorithms.DiffEngine;
import mygit.core.ChangeType;
import mygit.core.Conflict;
import mygit.core.MergeState;
import mygit.core.Repository;
import mygit.core.StagedFile;
import mygit.core.TrackedFile;
import mygit.datastructures.AVLTree;
import mygit.datastructures.MyArrayList;
import mygit.datastructures.MyHashMap;
import mygit.exceptions.GitException;
import mygit.storage.IFileManager;
import mygit.storage.IRepositoryStorage;
import mygit.algorithms.Hasher;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

public class MergeService {

    private final RepositoryService repositoryService;
    private final WorkspaceService workspaceService;
    private final CommitService commitService;
    private final IRepositoryStorage storage;
    private final IFileManager fileManager;

    public MergeService(RepositoryService repositoryService, WorkspaceService workspaceService,CommitService commitService, IRepositoryStorage storage, IFileManager fileManager)
    {
        this.repositoryService = repositoryService;
        this.workspaceService = workspaceService;
        this.commitService = commitService;
        this.storage = storage;
        this.fileManager = fileManager;
    }

    public String merge(String sourceBranch) {

        Repository repo = repositoryService.getRepository();

        checkCanMerge(repo, sourceBranch);

        String targetCommit = repo.getCurrentCommit();
        String sourceCommit = repo.getRefTable().get(sourceBranch);

        String baseCommit = findBaseCommit(repo, targetCommit, sourceCommit);

        if (baseCommit.equals(sourceCommit)) {
            return "Already up to date";
        }

        MergeState state = new MergeState(sourceBranch, repo.getCurrentBranch(), baseCommit, sourceCommit);

        applyChanges(repo, state, targetCommit);

        storage.saveStaging(repo);

        if (state.hasConflicts()) {

            repo.setMergeState(state);
            storage.saveMergeState(repo);

            return conflictMessage(state);
        }

        String message = "Merge branch '" + sourceBranch + "' into '" + repo.getCurrentBranch() + "'";

        String commitId = commitService.createCommit(repo, message);

        return "[" + repo.getCurrentBranch() + " " + commitId + "] " + message;
    }

    public void abort() {

        Repository repo = repositoryService.getRepository();

        if (!repo.isMerging()) {
            throw new GitException("There is no merge to abort.");
        }

        removeNewFiles(repo);

        String head = repo.getCurrentCommit();

        workspaceService.replaceFiles(repo, head, head);

        repo.getStagingArea().clear();
        storage.clearStaging(repo);

        repo.clearMergeState();
        storage.saveMergeState(repo);
    }


    public String resolve(String path, String use) {

        Repository repo = repositoryService.getRepository();

        if (!repo.isMerging()) {
            throw new GitException("There is no merge in progress.");
        }

        path = workspaceService.toRelativePath(repo, path);

        MergeState state = repo.getMergeState();

        Conflict conflict = state.getConflict(path);

        if (conflict == null) {
            throw new GitException("File is not conflicted: " + path);
        }

        if (use.equals("ours")) {

            resolveFile(repo, conflict, conflict.getOursFile());

        } else if (use.equals("theirs")) {

            resolveFile(repo, conflict, conflict.getTheirsFile());

        } else if (use.equals("manual")) {

            resolveManual(repo, conflict);

        } else {
            throw new GitException("Invalid resolve option.");
        }

        state.removeConflict(path);

        storage.saveStaging(repo);

        if (state.hasConflicts()) {

            storage.saveMergeState(repo);

            return "Conflict resolved: " + path;
        }

        String message = "Merge branch '" + state.getSendingBranch() + "' into '" + state.getTargetBranch() + "'";

        String commitId = commitService.createCommit(repo, message);

        repo.clearMergeState();
        storage.saveMergeState(repo);

        return "[" + repo.getCurrentBranch() + " " + commitId + "] " + message;
    }

    private void checkCanMerge(Repository repo, String sourceBranch) {

        if (!repo.getConfig().isRegistered()) {
            throw new GitException("Please run git register first.");
        }

        if (repo.getCurrentCommit() == null) {
            throw new GitException("No commits yet.");
        }

        if (repo.isDetached()) {
            throw new GitException("Cannot merge in detached HEAD.");
        }

        if (repo.isMerging()) {
            throw new GitException("Another merge is in progress.");
        }

        if (!repo.getBranches().contains(sourceBranch)) {
            throw new GitException("Branch not found: " + sourceBranch);
        }

        if (sourceBranch.equals(repo.getCurrentBranch())) {
            throw new GitException("Cannot merge a branch into itself.");
        }

        if (!workspaceService.isClean()) {
            throw new GitException("You have uncommitted changes. Commit them first.");
        }
    }


    private String findBaseCommit(Repository repo, String targetCommit, String sourceCommit) {

        MyHashMap<String> targetHistory = new MyHashMap<>();

        String current = targetCommit;

        while (current != null) {

            targetHistory.put(current, current);
            current = repo.getCommits().search(current).getParentHash();
        }

        current = sourceCommit;

        while (current != null) {

            if (targetHistory.containsKey(current)) {
                return current;
            }

            current = repo.getCommits().search(current).getParentHash();
        }

        throw new GitException("No common commit found.");
    }

    private void applyChanges(Repository repo, MergeState state, String targetCommit) {

        AVLTree<TrackedFile> baseFiles = getFiles(repo, state.getBaseCommitId());
        AVLTree<TrackedFile> sourceFiles = getFiles(repo, state.getSendingCommitId());
        AVLTree<TrackedFile> targetFiles = getFiles(repo, targetCommit);


        MyArrayList<TrackedFile> oldFiles = baseFiles.inOrder();

        for (int i = 0; i < oldFiles.size(); i++) {

            String path = oldFiles.get(i).getPath();

            if (!sourceFiles.contains(path)) {
                applyFile(repo, state, oldFiles.get(i), targetFiles.search(path), null);
            }
        }


        MyArrayList<TrackedFile> newFiles = sourceFiles.inOrder();

        for (int i = 0; i < newFiles.size(); i++) {

            TrackedFile sourceFile = newFiles.get(i);
            TrackedFile baseFile = baseFiles.search(sourceFile.getPath());

            if (!sameContent(baseFile, sourceFile)) {
                applyFile(repo, state, baseFile, targetFiles.search(sourceFile.getPath()), sourceFile);
            }
        }
    }


    private void applyFile(Repository repo, MergeState state, TrackedFile baseFile,
                           TrackedFile targetFile, TrackedFile sourceFile) {


        if (sameContent(baseFile, targetFile)) {

            if (sourceFile == null) {
                deleteFile(repo, targetFile.getPath());
            } else {
                takeFile(repo, sourceFile, targetFile);
            }

            return;
        }


        if (sameContent(targetFile, sourceFile)) {
            return;
        }

        addConflict(repo, state, baseFile, targetFile, sourceFile);
    }

    private boolean sameContent(TrackedFile first, TrackedFile second) {

        if (first == null || second == null) {
            return first == second;
        }

        return first.getHash().equals(second.getHash());
    }

    private void takeFile(Repository repo, TrackedFile sourceFile, TrackedFile targetFile) {

        String path = sourceFile.getPath();

        byte[] content = storage.readCommitFile(repo, sourceFile);

        fileManager.writeBytes(fullPath(repo, path), content);

        ChangeType type = ChangeType.MODIFIED;

        if (targetFile == null) {
            type = ChangeType.ADDED;
        }

        StagedFile file = new StagedFile(path, sourceFile.getHash(), type);

        repo.getStagingArea().add(file);
        storage.stageFile(repo, file);
    }

    private void deleteFile(Repository repo, String path) {

        workspaceService.removeFile(repo, path);

        StagedFile file = new StagedFile(path, null, ChangeType.DELETED);

        repo.getStagingArea().add(file);
        storage.stageFile(repo, file);
    }

    private void addConflict(Repository repo, MergeState state, TrackedFile baseFile,TrackedFile targetFile, TrackedFile sourceFile)
    {
        String path;

        if (sourceFile != null) {
            path = sourceFile.getPath();
        } else {
            path = targetFile.getPath();
        }

        String content = DiffEngine.createConflict(readText(repo, targetFile), readText(repo, sourceFile));

        fileManager.writeText(fullPath(repo, path), content);

        state.addConflict(new Conflict(path, baseFile, targetFile, sourceFile));
    }


    private String readText(Repository repo, TrackedFile file) {

        if (file == null) {
            return "";
        }

        return new String(storage.readCommitFile(repo, file), StandardCharsets.UTF_8);
    }


    private void removeNewFiles(Repository repo) {

        MyArrayList<StagedFile> stagedFiles = repo.getStagingArea().getFiles();

        for (int i = 0; i < stagedFiles.size(); i++) {

            StagedFile file = stagedFiles.get(i);

            if (file.getType() == ChangeType.ADDED) {
                workspaceService.removeFile(repo, file.getPath());
            }
        }

        MyArrayList<Conflict> conflicts = repo.getMergeState().getConflicts();

        for (int i = 0; i < conflicts.size(); i++) {

            Conflict conflict = conflicts.get(i);

            if (conflict.getOursFile() == null) {
                workspaceService.removeFile(repo, conflict.getPath());
            }
        }
    }

    private String conflictMessage(MergeState state) {

        StringBuilder text = new StringBuilder();

        MyArrayList<Conflict> conflicts = state.getConflicts();

        for (int i = 0; i < conflicts.size(); i++) {
            text.append("CONFLICT: " + conflicts.get(i).getPath() + "\n");
        }

        text.append("Merge stopped; resolve conflicts with \"git conflict resolve\"");

        return text.toString();
    }

    private AVLTree<TrackedFile> getFiles(Repository repo, String commitId) {

        return repo.getCommits().search(commitId).getFiles();
    }

    private String fullPath(Repository repo, String path) {

        return Path.of(repo.getPath(), path).toString();
    }


    private void resolveFile(Repository repo, Conflict conflict, TrackedFile selectedFile) {

        TrackedFile targetFile = conflict.getOursFile();

        if (selectedFile == null) {

            deleteFile(repo, conflict.getPath());

        } else {

            takeFile(repo, selectedFile, targetFile);
        }
    }

    private void resolveManual(Repository repo, Conflict conflict) {

        String path = conflict.getPath();

        String fullPath = fullPath(repo, path);

        if (!fileManager.exists(fullPath) || fileManager.isDirectory(fullPath)) {
            throw new GitException("File does not exist: " + path);
        }

        byte[] content = fileManager.readBytes(fullPath);

        String text = new String(content, StandardCharsets.UTF_8);

        if (text.contains("<<<<<<<") || text.contains("=======") || text.contains(">>>>>>>"))
        {

            throw new GitException("Conflict markers still exist.");
        }

        String hash = Hasher.hash("blob", content);

        ChangeType type = ChangeType.MODIFIED;

        if (conflict.getOursFile() == null) {
            type = ChangeType.ADDED;
        }

        StagedFile file = new StagedFile(path, hash, type);

        repo.getStagingArea().add(file);

        storage.stageFile(repo, file);
    }
}