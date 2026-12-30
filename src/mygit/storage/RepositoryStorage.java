package mygit.storage;

import mygit.core.Repository;
import java.nio.file.Path;
import mygit.exceptions.StorageException;
import mygit.core.Config;
import mygit.datastructures.BranchTree;
import mygit.datastructures.MyArrayList;
import mygit.core.Commit;
import mygit.core.StagedFile;
import mygit.core.ChangeType;
import mygit.core.TrackedFile;
import mygit.datastructures.AVLTree;
import mygit.core.MergeState;
import mygit.core.Conflict;
import mygit.core.PullRequest;
import mygit.core.PullRequestStatus;

public class RepositoryStorage implements IRepositoryStorage {

    private final IFileManager fileManager;

    public RepositoryStorage(IFileManager fileManager) {
        this.fileManager = fileManager;
    }
    //مسیر پوشه اصلی مای گیت را بر می گرداند
    private String gitPath(String path) {
        return Path.of(path, ".mygit").toString();
    }
    //مسیر فایل یا پوشه موردنظر در داخل مای گیت را بر می گرداند
    private String insideGitPath(Repository repo, String name) {
        return Path.of(gitPath(repo.getPath()), name).toString();
    }

    @Override
    public boolean exists(String path) {
        return fileManager.isDirectory(gitPath(path));
    }

    @Override
    public void init(Repository repo) {

        if (fileManager.exists(gitPath(repo.getPath()))) {
            throw new StorageException("Repository already exists.");
        }

        fileManager.createDirectory(gitPath(repo.getPath()));

        fileManager.createDirectory(insideGitPath(repo, "commits"));

        fileManager.createDirectory(insideGitPath(repo, "staging"));

        fileManager.createDirectory(insideGitPath(repo, "refs/heads"));

        saveConfig(repo);

        saveHead(repo);

        saveBranches(repo);
    }

    @Override
    public void saveConfig(Repository repo) {

        Config config = repo.getConfig();

        String content ="name=" + emptyIfNull(config.getName()) + "\n"+ "email=" + emptyIfNull(config.getEmail()) + "\n"+ "remote=" + emptyIfNull(config.getRemotePath());

        fileManager.writeText(insideGitPath(repo, "config"), content);
    }
    private String emptyIfNull(String value) {

        if (value == null) {
            return "";
        }
        return value;
    }

    private void loadConfig(Repository repo) {

        String content = fileManager.readText(insideGitPath(repo, "config"));

        String[] lines = content.split("\n");

        String name = null;
        String email = null;
        String remote = null;

        for (String line : lines) {

            if (line.startsWith("name=")) {
                name = line.substring(5);

            } else if (line.startsWith("email=")) {
                email = line.substring(6);

            } else if (line.startsWith("remote=")) {
                remote = line.substring(7);
            }
        }

        if (name != null && !name.isEmpty()&& email != null && !email.isEmpty())
        {
            //پس کاربر فقط یک بار ثبت‌نام می‌کند، اما برنامه در هر اجرای مجدد اطلاعات ثبت‌نام قبلی را بازیابی می‌کند.
            repo.getConfig().register(name, email);
        }

        if (remote != null && !remote.isEmpty())
        {
            repo.getConfig().setRemotePath(remote);
        }
    }

    @Override
    public void saveHead(Repository repo) {

        String content;

        if (repo.isDetached()) {

            content = repo.getCurrentCommit();

        } else {

            content = "ref: " + repo.getCurrentBranch();
        }

        fileManager.writeText(insideGitPath(repo, "HEAD"), content);
    }

    private void loadHead(Repository repo) {

        String content = fileManager.readText(insideGitPath(repo, "HEAD"));

        content = content.trim();

        if (content.startsWith("ref: ")) {

            String branch = content.substring(5);
            repo.setCurrentBranch(branch);

        } else {
            repo.setCurrentCommit(content);
        }
    }

    @Override
    public void saveBranches(Repository repo) {

        BranchTree tree = repo.getBranches();

        MyArrayList<String> branches = tree.getBranches();

        for (int i = 0; i < branches.size(); i++) {

            String name = branches.get(i);

            String parent = tree.getParent(name);

            String fork = tree.getForkCommitId(name);

            String head = repo.getRefTable().get(name);

            String content ="parent=" + emptyIfNull(parent) + "\n"+ "fork=" + emptyIfNull(fork) + "\n"+ "head=" + emptyIfNull(head);

            fileManager.writeText(insideGitPath(repo, "refs/heads/" + name),content);
        }
    }

    private void loadBranches(Repository repo) {

        String path = insideGitPath(repo, "refs/heads");

        MyArrayList<String> files = fileManager.listFiles(path);

        for (int i = 0; i < files.size(); i++) {

            String file = files.get(i);

            String name = Path.of(file).getFileName().toString();

            loadBranch(repo, name);
        }
        MyArrayList<String> branches = repo.getBranches().getBranches();

        for (int i = 0; i < branches.size(); i++) {

            loadBranchCommits(repo, branches.get(i));
        }
    }

    //اطلاعات یک شاخه را از دیسک می‌خواند و پس از اطمینان از وجود والد، آن را در درخت شاخه‌ها و جدول ارجاعات بازیابی می کند
    private void loadBranch(Repository repo, String name) {

        BranchTree tree = repo.getBranches();

        if (!name.equals("main") && tree.contains(name)) {
            return;
        }

        String content = fileManager.readText(insideGitPath(repo, "refs/heads/" + name));
        String[] lines = content.split("\n");

        String parent = null;
        String fork = null;
        String head = null;

        for (String line : lines) {

            if (line.startsWith("parent=")) {
                parent = nullIfEmpty(line.substring(7));

            } else if (line.startsWith("fork=")) {
                fork = nullIfEmpty(line.substring(5));

            } else if (line.startsWith("head=")) {
                head = nullIfEmpty(line.substring(5));
            }
        }

        if (!name.equals("main")) {

            if (!tree.contains(parent)) {
                loadBranch(repo, parent);
            }

            tree.insert(name, parent, fork);
        }
        repo.getRefTable().set(name, head);
    }

    private String nullIfEmpty(String value) {

        if (value.isEmpty()) {
            return null;
        }
        return value;
    }

    private void loadBranchCommits(Repository repo, String name) {

        BranchTree tree = repo.getBranches();

        String fork = tree.getForkCommitId(name);

        String current = repo.getRefTable().get(name);

        while (current != null && !current.equals(fork)) {

            Commit commit = repo.getCommits().search(current);

            if (commit == null) {
                throw new StorageException("Commit not found: " + current);
            }

            //ما کامیت‌ها را از جدیدترین به قدیمی‌ترین پیدا می‌کنیم، اما می‌خواهیم در لیست پیوندی از قدیمی‌ترین به جدیدترین مرتب شوند.پس از add first استفاده می کنیم
            tree.getCommits(name).addFirst(current);
            current = commit.getParentHash();
        }
    }

    @Override
    public void saveStaging(Repository repo) {

        MyArrayList<StagedFile> files = repo.getStagingArea().getFiles();

        StringBuilder content = new StringBuilder();

        for (int i = 0; i < files.size(); i++) {

            StagedFile file = files.get(i);

            content.append(file.getPath());
            content.append("\t");

            content.append(emptyIfNull(file.getHash()));
            content.append("\t");

            content.append(file.getType());
            content.append("\n");
        }

        fileManager.writeText(insideGitPath(repo, "staging/index"),content.toString());

    }

    private void loadStaging(Repository repo) {

        String path = insideGitPath(repo, "staging/index");

        if (!fileManager.exists(path)) {
            return;
        }

        String content = fileManager.readText(path);

        String[] lines = content.split("\n");

        for (String line : lines) {

            if (line.isEmpty()) {
                continue;
            }

            String[] parts = line.split("\t");

            String filePath = parts[0];

            String hash = nullIfEmpty(parts[1]);

            //متد valueOf رشته را به مقدار متناظر در enum تبدیل می‌کند.
            ChangeType type = ChangeType.valueOf(parts[2]);

            StagedFile file = new StagedFile(filePath, hash, type);

            repo.getStagingArea().add(file);
        }
    }

    @Override
    public void stageFile(Repository repo, StagedFile file) {

        String source = Path.of(repo.getPath(), file.getPath()).toString();

        String target = insideGitPath(repo, "staging/files/" + file.getPath());

        if (file.getType() == ChangeType.DELETED) {

            fileManager.deleteFile(target);

        } else {

            fileManager.copyFile(source, target);
        }
    }

    @Override
    public void unstageFile(Repository repo, String path) {
        String target = insideGitPath(repo, "staging/files/" + path);
        fileManager.deleteFile(target);
    }

    @Override
    public byte[] readStagedFile(Repository repo, String path) {

        String source = insideGitPath(repo, "staging/files/" + path);

        return fileManager.readBytes(source);
    }

    @Override
    public void clearStaging(Repository repo) {
        String path = insideGitPath(repo, "staging");
        fileManager.deleteDirectory(path);
        fileManager.createDirectory(path);
    }

    private String commitPath(Repository repo, String commitId) {

        return insideGitPath(repo, "commits/" + commitId);
    }

    private void saveCommitMetadata(Repository repo, Commit commit) {

        String content = "hash=" + commit.getHash() + "\n"+ "parent=" + emptyIfNull(commit.getParentHash()) + "\n" + "name=" + commit.getName() + "\n" + "email=" + commit.getEmail() + "\n" + "timestamp=" + commit.getTimestamp() + "\n"+ "message=" + commit.getMessage();

        String path = Path.of(commitPath(repo, commit.getHash()),"metadata").toString();

        fileManager.writeText(path, content);
    }

    private void saveCommitFiles(Repository repo, Commit commit) {

        MyArrayList<TrackedFile> files = commit.getFiles().inOrder();

        StringBuilder content = new StringBuilder();

        for (int i = 0; i < files.size(); i++) {

            TrackedFile file = files.get(i);

            content.append(file.getPath());
            content.append("\t");

            content.append(file.getHash());
            content.append("\t");

            content.append(file.getSourceCommitId());
            content.append("\n");

            if (commit.getHash().equals(file.getSourceCommitId())) {

                String source = insideGitPath(repo, "staging/files/" + file.getPath());

                String target = Path.of(commitPath(repo, commit.getHash()),"files", file.getPath()).toString();

                fileManager.copyFile(source, target);
            }
        }

        String path = Path.of(commitPath(repo, commit.getHash()),"index").toString();
        fileManager.writeText(path, content.toString());
    }

    @Override
    public void saveCommit(Repository repo, Commit commit) {

        String path = commitPath(repo, commit.getHash());

        if (fileManager.exists(path)) {
            throw new StorageException("Commit already exists.");
        }

        fileManager.createDirectory(path);
        fileManager.createDirectory(Path.of(path, "files").toString());
        saveCommitMetadata(repo, commit);
        saveCommitFiles(repo, commit);
    }

    private void loadCommit(Repository repo, String commitId) {

        String path = Path.of(commitPath(repo, commitId), "metadata").toString();

        String content = fileManager.readText(path);

        String[] lines = content.split("\n");

        String parent = null;
        String name = null;
        String email = null;
        String message = "";
        long timestamp = 0;

        for (String line : lines) {

            if (line.startsWith("parent=")) {
                parent = nullIfEmpty(line.substring(7));

            } else if (line.startsWith("name=")) {
                name = line.substring(5);

            } else if (line.startsWith("email=")) {
                email = line.substring(6);

            } else if (line.startsWith("timestamp=")) {
                timestamp = Long.parseLong(line.substring(10));

            } else if (line.startsWith("message=")) {
                message = line.substring(8);
            }
        }

        AVLTree<TrackedFile> files = loadCommitFiles(repo, commitId);

        Commit commit = new Commit(commitId, parent, name, email, timestamp, message, files);

        repo.getCommits().insert(commitId, commit);
    }

    private void loadCommits(Repository repo) {

        String path = insideGitPath(repo, "commits");

        MyArrayList<String> folders = fileManager.listDirectories(path);

        for (int i = 0; i < folders.size(); i++) {

            loadCommit(repo, folders.get(i));
        }
    }

    private AVLTree<TrackedFile> loadCommitFiles(Repository repo, String commitId) {

        String path = Path.of(commitPath(repo, commitId), "index").toString();

        String content = fileManager.readText(path);

        String[] lines = content.split("\n");

        AVLTree<TrackedFile> files = new AVLTree<>();

        for (String line : lines) {

            if (line.isEmpty()) {
                continue;
            }

            String[] parts = line.split("\t");

            TrackedFile file = new TrackedFile(parts[0], parts[1], parts[2]);

            files.insert(file.getPath(), file);
        }

        return files;
    }

    @Override
    public byte[] readCommitFile(Repository repo, TrackedFile file) {

        String path = Path.of(commitPath(repo, file.getSourceCommitId()), "files", file.getPath()).toString();

        return fileManager.readBytes(path);
    }

    @Override
    public Repository load(String path) {

        if (!exists(path)) {
            throw new StorageException("Repository not found.");
        }

        Repository repo = new Repository(path);

        loadConfig(repo);
        loadCommits(repo);
        loadBranches(repo);
        loadHead(repo);
        loadStaging(repo);
        loadMergeState(repo);
        loadPullRequests(repo);

        return repo;
    }

    @Override
    public void saveMergeState(Repository repo) {

        String path = insideGitPath(repo, "MERGE_STATE");

        if (!repo.isMerging()) {
            fileManager.deleteFile(path);
            return;
        }

        MergeState state = repo.getMergeState();

        StringBuilder content = new StringBuilder();

        content.append("sending=" + state.getSendingBranch() + "\n");
        content.append("target=" + state.getTargetBranch() + "\n");
        content.append("base=" + emptyIfNull(state.getBaseCommitId()) + "\n");
        content.append("commit=" + state.getSendingCommitId() + "\n");

        MyArrayList<Conflict> conflicts = state.getConflicts();

        for (int i = 0; i < conflicts.size(); i++) {

            Conflict conflict = conflicts.get(i);

            content.append("conflict=" + conflict.getPath());
            content.append("\t" + fileToText(conflict.getBaseFile()));
            content.append("\t" + fileToText(conflict.getOursFile()));
            content.append("\t" + fileToText(conflict.getTheirsFile()));
            content.append("\n");
        }

        fileManager.writeText(path, content.toString());
    }

    private String fileToText(TrackedFile file) {

        if (file == null) {
            return "\t";
        }

        return file.getHash() + "\t" + file.getSourceCommitId();
    }

    private TrackedFile textToFile(String path, String hash, String sourceCommitId) {

        if (hash.isEmpty()) {
            return null;
        }

        return new TrackedFile(path, hash, sourceCommitId);
    }

    private void loadMergeState(Repository repo) {

        String path = insideGitPath(repo, "MERGE_STATE");

        if (!fileManager.exists(path)) {
            return;
        }

        String content = fileManager.readText(path);

        String[] lines = content.split("\n");

        String sending = null;
        String target = null;
        String base = null;
        String commit = null;

        for (String line : lines) {

            if (line.startsWith("sending=")) {
                sending = line.substring(8);

            } else if (line.startsWith("target=")) {
                target = line.substring(7);

            } else if (line.startsWith("base=")) {
                base = nullIfEmpty(line.substring(5));

            } else if (line.startsWith("commit=")) {
                commit = line.substring(7);
            }
        }

        MergeState state = new MergeState(sending, target, base, commit);

        for (String line : lines) {

            if (line.startsWith("conflict=")) {

                // عدد -1 باعث می شود قسمت های خالی آخر خط حذف نشوند
                String[] parts = line.substring(9).split("\t", -1);

                TrackedFile baseFile = textToFile(parts[0], parts[1], parts[2]);
                TrackedFile oursFile = textToFile(parts[0], parts[3], parts[4]);
                TrackedFile theirsFile = textToFile(parts[0], parts[5], parts[6]);

                state.addConflict(new Conflict(parts[0], baseFile, oursFile, theirsFile));
            }
        }

        repo.setMergeState(state);
    }

    @Override
    public void savePullRequests(Repository repo) {

        MyArrayList<PullRequest> requests = repo.getPullRequests();

        for (int i = 0; i < requests.size(); i++) {

            PullRequest request = requests.get(i);

            String content = "sending=" + request.getSendingBranch() + "\n" + "target=" + request.getTargetBranch() + "\n" + "timestamp=" + request.getTimestamp() + "\n" + "status=" + request.getStatus() + "\n" + "message=" + request.getMessage();

            fileManager.writeText(insideGitPath(repo, "pull-requests/" + request.getId()), content);
        }
    }

    private void loadPullRequests(Repository repo) {

        int id = 1;


        while (fileManager.exists(insideGitPath(repo, "pull-requests/" + id))) {

            loadPullRequest(repo, id);
            id++;
        }
    }

    private void loadPullRequest(Repository repo, int id) {

        String content = fileManager.readText(insideGitPath(repo, "pull-requests/" + id));

        String[] lines = content.split("\n");

        String sending = null;
        String target = null;
        String message = "";
        long timestamp = 0;
        PullRequestStatus status = PullRequestStatus.OPEN;

        for (String line : lines) {

            if (line.startsWith("sending=")) {
                sending = line.substring(8);

            } else if (line.startsWith("target=")) {
                target = line.substring(7);

            } else if (line.startsWith("timestamp=")) {
                timestamp = Long.parseLong(line.substring(10));

            } else if (line.startsWith("status=")) {
                status = PullRequestStatus.valueOf(line.substring(7));

            } else if (line.startsWith("message=")) {
                message = line.substring(8);
            }
        }

        PullRequest request = new PullRequest(id, sending, target, message, timestamp);
        request.setStatus(status);

        repo.addPullRequest(request);
    }

    @Override
    public void copyCommit(Repository source,Repository target,Commit commit)

    {
        String sourcePath = commitPath(source, commit.getHash());

        String targetPath = commitPath(target, commit.getHash());

        copyDirectory(sourcePath, targetPath);
    }

    private void copyDirectory(String source, String target) {

        fileManager.createDirectory(target);

        MyArrayList<String> files = fileManager.listFiles(source);

        for (int i = 0; i < files.size(); i++) {

            String file = files.get(i);

            String name = Path.of(file).getFileName().toString();

            fileManager.copyFile(file, Path.of(target, name).toString());
        }

        MyArrayList<String> directories = fileManager.listDirectories(source);

        for (int i = 0; i < directories.size(); i++) {

            String directory = directories.get(i);

            String name = Path.of(directory).getFileName().toString();

            copyDirectory(directory, Path.of(target, name).toString());
        }
    }

}