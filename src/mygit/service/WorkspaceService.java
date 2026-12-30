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
import mygit.storage.IFileManager;
import mygit.storage.IRepositoryStorage;
import java.nio.file.Path;
import mygit.core.Conflict;
import mygit.core.MergeState;

public class WorkspaceService {

    private final RepositoryService repositoryService;
    private final IRepositoryStorage storage;
    private final IFileManager fileManager;

    public WorkspaceService(RepositoryService repositoryService, IRepositoryStorage storage, IFileManager fileManager) {

        this.repositoryService = repositoryService;
        this.storage = storage;
        this.fileManager = fileManager;
    }

    public void add(String path) {

        Repository repo = repositoryService.getRepository();

        String target = toRelativePath(repo, path);

        AVLTree<TrackedFile> headFiles = getHeadFiles(repo);


        boolean foundDeleted = addDeletedFiles(repo, target, headFiles);
        boolean foundExisting = addExistingFiles(repo, target, headFiles);

        if (!foundDeleted && !foundExisting && !target.isEmpty()) {
            throw new GitException("Path not found: " + path);
        }

        storage.saveStaging(repo);
    }

    public String status() {

        Repository repo = repositoryService.getRepository();

        StringBuilder text = new StringBuilder();

        if (repo.isDetached()) {
            text.append("HEAD detached at " + repo.getCurrentCommit() + "\n");
        } else {
            text.append("On branch " + repo.getCurrentBranch() + "\n");
        }

        if (repo.isMerging()) {
            addMergeInfo(repo, text);
        }

        addSection(text, "Staged:", getStaged(repo));
        addSection(text, "Modified:", getModified(repo));
        addSection(text, "Deleted:", getDeleted(repo));
        addSection(text, "Untracked:", getUntracked(repo));

        if (isClean()) {
            text.append("Working area is clean.\n");
        }

        return text.toString();
    }

    public void restore(String path) {

        Repository repo = repositoryService.getRepository();

        String target = toRelativePath(repo, path);

        StagedFile stagedFile = repo.getStagingArea().get(target);

        if (stagedFile != null) {
            restoreFromStaging(repo, stagedFile);
            return;
        }

        TrackedFile oldFile = getHeadFiles(repo).search(target);

        if (oldFile == null) {
            throw new GitException("File is not tracked: " + path);
        }

        byte[] content = storage.readCommitFile(repo, oldFile);

        fileManager.writeBytes(fullPath(repo, target), content);
    }

    public void restoreStaged(String path) {

        Repository repo = repositoryService.getRepository();

        String target = toRelativePath(repo, path);

        if (!repo.getStagingArea().contains(target)) {
            throw new GitException("File is not staged: " + path);
        }

        removeFromStaging(repo, target);

        storage.saveStaging(repo);
    }

    private void restoreFromStaging(Repository repo, StagedFile file) {

        String full = fullPath(repo, file.getPath());

        if (file.getType() == ChangeType.DELETED) {

            if (isFile(repo, file.getPath())) {
                fileManager.deleteFile(full);
            }

        } else {

            byte[] content = storage.readStagedFile(repo, file.getPath());

            fileManager.writeBytes(full, content);
        }
    }


    void replaceFiles(Repository repo, String oldCommitId, String newCommitId) {

        MyArrayList<TrackedFile> oldFiles = repo.getCommits().search(oldCommitId).getFiles().inOrder();

        for (int i = 0; i < oldFiles.size(); i++) {

            String path = oldFiles.get(i).getPath();

            if (isFile(repo, path)) {
                fileManager.deleteFile(fullPath(repo, path));
                deleteEmptyFolders(repo, path);
            }
        }

        MyArrayList<TrackedFile> newFiles = repo.getCommits().search(newCommitId).getFiles().inOrder();

        for (int i = 0; i < newFiles.size(); i++) {

            TrackedFile file = newFiles.get(i);

            byte[] content = storage.readCommitFile(repo, file);

            fileManager.writeBytes(fullPath(repo, file.getPath()), content);
        }
    }


    private void deleteEmptyFolders(Repository repo, String path) {

        int index = path.lastIndexOf('/');

        while (index != -1) {

            path = path.substring(0, index);

            if (!fileManager.deleteEmptyDirectory(fullPath(repo, path))) {
                return;
            }

            index = path.lastIndexOf('/');
        }
    }


    void removeFile(Repository repo, String path) {

        if (isFile(repo, path)) {
            fileManager.deleteFile(fullPath(repo, path));
            deleteEmptyFolders(repo, path);
        }
    }

    private boolean addExistingFiles(Repository repo, String target, AVLTree<TrackedFile> headFiles) {

        MyArrayList<String> files = getWorkingFiles(repo);

        boolean found = false;

        for (int i = 0; i < files.size(); i++) {

            String file = files.get(i);

            if (isInside(file, target)) {
                addFile(repo, file, headFiles.search(file));
                found = true;
            }
        }

        return found;
    }

    private void addFile(Repository repo, String path, TrackedFile oldFile) {

        byte[] content = fileManager.readBytes(fullPath(repo, path));

        String hash = Hasher.hash("blob", content);


        if (oldFile != null && oldFile.getHash().equals(hash)) {
            removeFromStaging(repo, path);
            return;
        }

        ChangeType type = ChangeType.MODIFIED;

        if (oldFile == null) {
            type = ChangeType.ADDED;
        }

        StagedFile file = new StagedFile(path, hash, type);

        repo.getStagingArea().add(file);
        storage.stageFile(repo, file);
    }

    private boolean addDeletedFiles(Repository repo, String target, AVLTree<TrackedFile> headFiles) {

        boolean found = false;

        // فایل هایی که در آخرین کامیت بوده اند ولی الان وجود ندارند
        MyArrayList<TrackedFile> trackedFiles = headFiles.inOrder();

        for (int i = 0; i < trackedFiles.size(); i++) {

            String path = trackedFiles.get(i).getPath();

            if (isInside(path, target) && !isFile(repo, path)) {

                StagedFile file = new StagedFile(path, null, ChangeType.DELETED);

                repo.getStagingArea().add(file);
                storage.stageFile(repo, file);
                found = true;
            }
        }

        // فایل های جدیدی که stage شده اند و قبل از کامیت حذف شده اند
        MyArrayList<StagedFile> stagedFiles = repo.getStagingArea().getFiles();

        for (int i = 0; i < stagedFiles.size(); i++) {

            StagedFile file = stagedFiles.get(i);
            String path = file.getPath();

            if (file.getType() == ChangeType.ADDED && isInside(path, target) && !isFile(repo, path)) {
                removeFromStaging(repo, path);
                found = true;
            }
        }

        return found;
    }

    private void removeFromStaging(Repository repo, String path) {

        if (repo.getStagingArea().contains(path)) {
            repo.getStagingArea().remove(path);
            storage.unstageFile(repo, path);
        }
    }


    private AVLTree<TrackedFile> getHeadFiles(Repository repo) {

        String commitId = repo.getCurrentCommit();

        if (commitId == null) {
            return new AVLTree<>();
        }

        Commit commit = repo.getCommits().search(commitId);

        return commit.getFiles();
    }


    private MyArrayList<String> getWorkingFiles(Repository repo) {

        MyArrayList<String> allFiles = fileManager.listFiles(repo.getPath());

        MyArrayList<String> files = new MyArrayList<>();

        for (int i = 0; i < allFiles.size(); i++) {

            String path = relativize(repo, Path.of(allFiles.get(i)));

            if (!isInside(path, ".mygit")) {
                files.add(path);
            }
        }

        return files;
    }

    // مسیری که کاربر وارد کرده را به مسیر نسبت به ریشه پروژه تبدیل می کند
    String toRelativePath(Repository repo, String path) {

        Path root = Path.of(repo.getPath()).toAbsolutePath().normalize();

        Path full = root.resolve(path).normalize();

        if (!full.startsWith(root)) {
            throw new GitException("Path is outside the repository: " + path);
        }

        String result = relativize(repo, full);

        if (isInside(result, ".mygit") && !result.isEmpty()) {
            throw new GitException("Cannot use .mygit folder.");
        }

        return result;
    }

    private String relativize(Repository repo, Path file) {

        Path root = Path.of(repo.getPath()).toAbsolutePath().normalize();

        Path full = file.toAbsolutePath().normalize();

        return root.relativize(full).toString().replace('\\', '/');
    }

    private boolean isInside(String path, String folder) {

        return folder.isEmpty() || path.equals(folder) || path.startsWith(folder + "/");
    }

    private String fullPath(Repository repo, String path) {

        return Path.of(repo.getPath(), path).toString();
    }

    private boolean isFile(Repository repo, String path) {

        String full = fullPath(repo, path);

        return fileManager.exists(full) && !fileManager.isDirectory(full);
    }

    public void rm(String path) {

        Repository repo = repositoryService.getRepository();

        String target = toRelativePath(repo, path);

        boolean inCommit = getHeadFiles(repo).contains(target);
        boolean inStaging = repo.getStagingArea().contains(target);

        if (!inCommit && !inStaging) {
            throw new GitException("File is not tracked: " + path);
        }

        if (isFile(repo, target)) {
            fileManager.deleteFile(fullPath(repo, target));
        }

        if (inCommit) {

            StagedFile file = new StagedFile(target, null, ChangeType.DELETED);

            repo.getStagingArea().add(file);
            storage.stageFile(repo, file);

        } else {


            removeFromStaging(repo, target);
        }

        storage.saveStaging(repo);
    }

    public String listFiles() {

        Repository repo = repositoryService.getRepository();

        AVLTree<String> paths = new AVLTree<>();

        MyArrayList<TrackedFile> trackedFiles = getHeadFiles(repo).inOrder();

        for (int i = 0; i < trackedFiles.size(); i++) {

            String path = trackedFiles.get(i).getPath();

            paths.insert(path, path);
        }

        MyArrayList<StagedFile> stagedFiles = repo.getStagingArea().getFiles();

        for (int i = 0; i < stagedFiles.size(); i++) {

            StagedFile file = stagedFiles.get(i);

            if (file.getType() == ChangeType.DELETED) {
                paths.remove(file.getPath());

            } else {
                paths.insert(file.getPath(), file.getPath());
            }
        }

        MyArrayList<String> result = paths.inOrder();

        StringBuilder text = new StringBuilder();

        for (int i = 0; i < result.size(); i++) {

            text.append(result.get(i));
            text.append("\n");
        }

        return text.toString();
    }


    public boolean isClean() {

        Repository repo = repositoryService.getRepository();

        return repo.getStagingArea().isEmpty()
                && getModified(repo).isEmpty()
                && getDeleted(repo).isEmpty()
                && getUntracked(repo).isEmpty();
    }

    private void addMergeInfo(Repository repo, StringBuilder text) {

        MergeState state = repo.getMergeState();

        text.append("Merging branch " + state.getSendingBranch() + "\n");

        MyArrayList<Conflict> conflicts = state.getConflicts();

        for (int i = 0; i < conflicts.size(); i++) {
            text.append("    conflict: " + conflicts.get(i).getPath() + "\n");
        }
    }

    private void addSection(StringBuilder text, String title, MyArrayList<String> lines) {

        if (lines.isEmpty()) {
            return;
        }

        text.append(title + "\n");

        for (int i = 0; i < lines.size(); i++) {
            text.append("    " + lines.get(i) + "\n");
        }
    }

    private MyArrayList<String> getStaged(Repository repo) {

        MyArrayList<String> result = new MyArrayList<>();

        MyArrayList<StagedFile> files = repo.getStagingArea().getFiles();

        for (int i = 0; i < files.size(); i++) {

            StagedFile file = files.get(i);

            String type = "modified";

            if (file.getType() == ChangeType.ADDED) {
                type = "new";

            } else if (file.getType() == ChangeType.DELETED) {
                type = "deleted";
            }

            result.add(type + ": " + file.getPath());
        }

        return result;
    }

    private MyArrayList<String> getModified(Repository repo) {

        AVLTree<TrackedFile> referenceFiles = getReferenceFiles(repo);

        MyArrayList<String> files = getWorkingFiles(repo);

        MyArrayList<String> result = new MyArrayList<>();

        for (int i = 0; i < files.size(); i++) {

            String path = files.get(i);

            TrackedFile oldFile = referenceFiles.search(path);

            if (oldFile == null) {
                continue;
            }

            String hash = Hasher.hash("blob", fileManager.readBytes(fullPath(repo, path)));

            if (!oldFile.getHash().equals(hash)) {
                result.add(path);
            }
        }

        return result;
    }

    private MyArrayList<String> getDeleted(Repository repo) {

        MyArrayList<TrackedFile> files = getReferenceFiles(repo).inOrder();

        MyArrayList<String> result = new MyArrayList<>();

        for (int i = 0; i < files.size(); i++) {

            String path = files.get(i).getPath();

            if (!isFile(repo, path)) {
                result.add(path);
            }
        }

        return result;
    }

    private MyArrayList<String> getUntracked(Repository repo) {

        AVLTree<TrackedFile> headFiles = getHeadFiles(repo);

        MyArrayList<String> files = getWorkingFiles(repo);

        MyArrayList<String> result = new MyArrayList<>();

        for (int i = 0; i < files.size(); i++) {

            String path = files.get(i);

            if (!headFiles.contains(path) && !repo.getStagingArea().contains(path)) {
                result.add(path);
            }
        }

        return result;
    }


    private AVLTree<TrackedFile> getReferenceFiles(Repository repo) {

        AVLTree<TrackedFile> result = new AVLTree<>();

        MyArrayList<TrackedFile> trackedFiles = getHeadFiles(repo).inOrder();

        for (int i = 0; i < trackedFiles.size(); i++) {

            TrackedFile file = trackedFiles.get(i);

            result.insert(file.getPath(), file);
        }

        MyArrayList<StagedFile> stagedFiles = repo.getStagingArea().getFiles();

        for (int i = 0; i < stagedFiles.size(); i++) {

            StagedFile file = stagedFiles.get(i);

            if (file.getType() == ChangeType.DELETED) {
                result.remove(file.getPath());

            } else {
                result.insert(file.getPath(), new TrackedFile(file.getPath(), file.getHash(), null));
            }
        }

        return result;
    }
}