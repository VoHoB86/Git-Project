package mygit.service;

import mygit.core.Commit;
import mygit.core.Repository;
import mygit.core.TrackedFile;
import mygit.datastructures.AVLTree;
import mygit.datastructures.BranchTree;
import mygit.datastructures.MyArrayList;
import mygit.datastructures.MyPriorityQueue;
import mygit.exceptions.GitException;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class HistoryService {

    private final RepositoryService repositoryService;

    public HistoryService(RepositoryService repositoryService) {
        this.repositoryService = repositoryService;
    }

    public String log() {

        Repository repo = repositoryService.getRepository();

        if (repo.getCurrentCommit() == null) {
            return "No commits yet\n";
        }

        MyArrayList<String> ids;

        if (repo.isDetached()) {
            ids = getParentChain(repo);
        } else {
            ids = getBranchHistory(repo);
        }

        StringBuilder text = new StringBuilder();

        for (int i = 0; i < ids.size(); i++) {

            Commit commit = repo.getCommits().search(ids.get(i));

            addCommitInfo(text, commit);
        }

        return text.toString();
    }

    public String show(String commitId) {

        Repository repo = repositoryService.getRepository();

        Commit commit = repo.getCommits().search(commitId);

        if (commit == null) {
            throw new GitException("Commit not found: " + commitId);
        }

        StringBuilder text = new StringBuilder();

        addCommitInfo(text, commit);
        addChangedFiles(repo, commit, text);

        return text.toString();
    }

    public String search(String keyword) {

        Repository repo = repositoryService.getRepository();

        if (keyword.isEmpty()) {
            throw new GitException("Keyword cannot be empty.");
        }

        MyArrayList<Commit> commits = repo.getCommits().inOrder();

        MyPriorityQueue<Commit> results = new MyPriorityQueue<>();

        for (int i = 0; i < commits.size(); i++) {

            Commit commit = commits.get(i);

            int count = countWord(commit.getMessage(), keyword);

            if (count > 0) {
                results.insert(commit, count, commit.getTimestamp());
            }
        }

        if (results.isEmpty()) {
            return "No matching commits.\n";
        }

        StringBuilder text = new StringBuilder();

        while (!results.isEmpty()) {
            addCommitInfo(text, results.deleteMax());
        }

        return text.toString();
    }


    private MyArrayList<String> getBranchHistory(Repository repo) {

        BranchTree tree = repo.getBranches();

        MyArrayList<String> result = new MyArrayList<>();

        String branch = repo.getCurrentBranch();

        String startId = null;

        while (branch != null) {

            MyArrayList<String> ids = tree.getCommits(branch).reversed();

            boolean found = startId == null;

            for (int i = 0; i < ids.size(); i++) {

                if (ids.get(i).equals(startId)) {
                    found = true;
                }

                if (found) {
                    result.add(ids.get(i));
                }
            }


            if (found) {
                startId = tree.getForkCommitId(branch);
            }

            branch = tree.getParent(branch);
        }

        return result;
    }

    private MyArrayList<String> getParentChain(Repository repo) {

        MyArrayList<String> result = new MyArrayList<>();

        String current = repo.getCurrentCommit();

        while (current != null) {

            result.add(current);

            current = repo.getCommits().search(current).getParentHash();
        }

        return result;
    }

    private void addCommitInfo(StringBuilder text, Commit commit) {

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

        String time = Instant.ofEpochMilli(commit.getTimestamp()).atZone(ZoneId.systemDefault()).format(formatter);

        text.append("commit " + commit.getHash() + "\n");
        text.append("Author: " + commit.getName() + " <" + commit.getEmail() + ">\n");
        text.append("Date: " + time + "\n");
        text.append("    " + commit.getMessage() + "\n");
    }

    private void addChangedFiles(Repository repo, Commit commit, StringBuilder text) {

        AVLTree<TrackedFile> parentFiles = new AVLTree<>();

        if (commit.getParentHash() != null) {
            parentFiles = repo.getCommits().search(commit.getParentHash()).getFiles();
        }

        MyArrayList<TrackedFile> files = commit.getFiles().inOrder();

        for (int i = 0; i < files.size(); i++) {

            TrackedFile file = files.get(i);


            if (file.getSourceCommitId().equals(commit.getHash())) {

                if (parentFiles.contains(file.getPath())) {
                    text.append("modified: " + file.getPath() + "\n");
                } else {
                    text.append("new: " + file.getPath() + "\n");
                }
            }
        }

        MyArrayList<TrackedFile> oldFiles = parentFiles.inOrder();

        for (int i = 0; i < oldFiles.size(); i++) {

            String path = oldFiles.get(i).getPath();

            if (!commit.getFiles().contains(path)) {
                text.append("deleted: " + path + "\n");
            }
        }
    }

    private int countWord(String message, String keyword) {

        int count = 0;

        int index = message.indexOf(keyword);

        while (index != -1) {

            count++;
            index = message.indexOf(keyword, index + keyword.length());
        }

        return count;
    }
}