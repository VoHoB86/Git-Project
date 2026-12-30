package mygit.service;

import mygit.core.Repository;
import mygit.datastructures.MyArrayList;
import mygit.exceptions.GitException;
import mygit.storage.IRepositoryStorage;

public class BranchService {

    private final RepositoryService repositoryService;
    private final WorkspaceService workspaceService;
    private final IRepositoryStorage storage;

    public BranchService(RepositoryService repositoryService, WorkspaceService workspaceService,
                         IRepositoryStorage storage) {

        this.repositoryService = repositoryService;
        this.workspaceService = workspaceService;
        this.storage = storage;
    }

    public void createBranch(String name) {

        Repository repo = repositoryService.getRepository();

        if (repo.isDetached()) {
            throw new GitException("Cannot create a branch in detached HEAD.");
        }

        String head = repo.getCurrentCommit();

        if (head == null) {
            throw new GitException("No commits yet.");
        }

        // فقط حروف انگلیسی، رقم، خط تیره و زیرخط
        if (!name.matches("[A-Za-z0-9_-]+")) {
            throw new GitException("Invalid branch name: " + name);
        }

        if (repo.getBranches().contains(name)) {
            throw new GitException("Branch already exists: " + name);
        }

        repo.getBranches().insert(name, repo.getCurrentBranch(), head);
        repo.getRefTable().set(name, head);

        storage.saveBranches(repo);
    }

    public String listBranches() {

        Repository repo = repositoryService.getRepository();

        MyArrayList<String> branches = repo.getBranches().getBranches();

        StringBuilder text = new StringBuilder();

        for (int i = 0; i < branches.size(); i++) {

            String name = branches.get(i);

            if (name.equals(repo.getCurrentBranch())) {
                text.append("* " + name + "\n");
            } else {
                text.append("  " + name + "\n");
            }
        }

        return text.toString();
    }

    public String checkout(String target) {

        Repository repo = repositoryService.getRepository();

        String currentCommit = repo.getCurrentCommit();

        checkCanCheckout(repo, currentCommit);

        boolean isBranch = repo.getBranches().contains(target);

        String targetCommit;

        if (isBranch) {
            targetCommit = repo.getRefTable().get(target);

        } else {

            if (!repo.getCommits().contains(target)) {
                throw new GitException("Branch or commit not found: " + target);
            }

            targetCommit = target;
        }

        workspaceService.replaceFiles(repo, currentCommit, targetCommit);

        if (isBranch) {
            repo.setCurrentBranch(target);
        } else {
            repo.setCurrentCommit(target);
        }

        storage.saveHead(repo);

        if (isBranch) {
            return "Switched to branch '" + target + "'";
        }

        return "HEAD detached at " + target;
    }

    private void checkCanCheckout(Repository repo, String currentCommit) {

        if (currentCommit == null) {
            throw new GitException("No commits yet.");
        }

        if (repo.isMerging()) {
            throw new GitException("Cannot checkout while merging.");
        }

        if (!workspaceService.isClean()) {
            throw new GitException("You have uncommitted changes. Commit them first.");
        }
    }
}