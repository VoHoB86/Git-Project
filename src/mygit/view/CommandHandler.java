package mygit.view;

import mygit.service.*;

public class CommandHandler {

    private final RepositoryService repositoryService;
    private final WorkspaceService workspaceService;
    private final CommitService commitService;
    private final BranchService branchService;
    private final HistoryService historyService;
    private final MergeService mergeService;
    private final RemoteService remoteService;
    private final PullRequestService pullRequestService;

    public CommandHandler(RepositoryService repositoryService,WorkspaceService workspaceService, CommitService commitService,BranchService branchService,HistoryService historyService, MergeService mergeService, RemoteService remoteService,PullRequestService pullRequestService)
    {
        this.repositoryService = repositoryService;
        this.workspaceService = workspaceService;
        this.commitService = commitService;
        this.branchService = branchService;
        this.historyService = historyService;
        this.mergeService = mergeService;
        this.remoteService = remoteService;
        this.pullRequestService = pullRequestService;
    }

    public String execute(String[] args) {

        if (args.length == 0) {
            return "";
        }

        if (args.length < 2 || !args[0].equals("git")) {
            throw new IllegalArgumentException("Invalid command.");
        }

        switch (args[1]) {

            case "init":
                return init(args);

            case "register":
                return register(args);

            case "add":
                return add(args);

            case "rm":
                return rm(args);

            case "ls-files":
                checkLength(args, 2);
                return workspaceService.listFiles();

            case "status":
                checkLength(args, 2);
                return workspaceService.status();

            case "commit":
                return commit(args);

            case "restore":
                return restore(args);

            case "log":
                checkLength(args, 2);
                return historyService.log();

            case "show":
                checkLength(args, 3);
                return historyService.show(args[2]);

            case "search":
                checkLength(args, 3);
                return historyService.search(args[2]);

            case "branch":
                return branch(args);

            case "checkout":
                checkLength(args, 3);
                return branchService.checkout(args[2]);

            case "merge":
                return merge(args);

            case "conflict":
                return conflict(args);

            case "revert":
                checkLength(args, 3);
                return commitService.revert(args[2]);

            case "remote":
                return remote(args);

            case "clone":
                return clone(args);

            case "push":
                return push(args);

            case "pull":
                return pull(args);

            case "pull-request":
                return pullRequest(args);

            default:
                throw new IllegalArgumentException("Unknown command: " + args[1]);
        }
    }


    private void checkLength(String[] args, int length) {

        if (args.length != length) {
            throw new IllegalArgumentException( "Invalid number of arguments.");
        }
    }

    private String init(String[] args) {

        checkLength(args, 2);

        repositoryService.init();

        return "Repository initialized.";
    }

    private String register(String[] args) {

        checkLength(args, 4);

        repositoryService.register(args[2], args[3]);

        return "User registered.";
    }

    private String add(String[] args) {

        checkLength(args, 3);

        workspaceService.add(args[2]);

        return "Add completed.";
    }

    private String rm(String[] args) {

        checkLength(args, 3);

        workspaceService.rm(args[2]);

        return "File removed: " + args[2];
    }


    private String commit(String[] args) {

        checkLength(args, 4);

        if (!args[2].equals("-m")) {
            throw new IllegalArgumentException("Usage: git commit -m \"message\"");
        }

        return commitService.commit(args[3]);
    }

    private String restore(String[] args) {

        if (args.length == 3) {

            if (args[2].equals("--staged")) {
                throw new IllegalArgumentException("File path is required.");
            }

            workspaceService.restore(args[2]);

            return "File restored: " + args[2];
        }

        if (args.length == 4 && args[2].equals("--staged")) {

            workspaceService.restoreStaged(args[3]);

            return "File unstaged: " + args[3];
        }

        throw new IllegalArgumentException("Usage: git restore [--staged] <path>");

    }

    private String branch(String[] args) {

        if (args.length == 2) {
            return branchService.listBranches();
        }

        checkLength(args, 3);

        branchService.createBranch(args[2]);

        return "Branch created: " + args[2];
    }

    private String merge(String[] args) {

        checkLength(args, 3);

        if (args[2].equals("--abort")) {

            mergeService.abort();

            return "Merge aborted.";
        }

        return mergeService.merge(args[2]);
    }

    private String conflict(String[] args) {

        checkLength(args, 6);

        if (!args[2].equals("resolve") ||
                !args[4].equals("--use")) {

            throw new IllegalArgumentException("Usage: git conflict resolve <path> --use <option>");
        }

        return mergeService.resolve(args[3], args[5]);
    }

    private String remote(String[] args) {

        checkLength(args, 3);

        remoteService.remote(args[2]);

        return "Remote configured.";
    }

    private String clone(String[] args) {

        checkLength(args, 4);

        remoteService.clone(args[2], args[3]);

        return "Repository cloned to: " + args[3];
    }

    private String push(String[] args) {

        checkLength(args, 3);

        remoteService.push(args[2]);

        return "Push completed.";
    }

    private String pull(String[] args) {

        checkLength(args, 3);

        remoteService.pull(args[2]);

        return "Pull completed.";
    }

    private String pullRequest(String[] args) {

        if (args.length == 3 && args[2].equals("--list")) {

            return pullRequestService.list();
        }

        if (args.length == 4) {

            if (args[2].equals("--accept")) {

                return pullRequestService.merge(parseId(args[3]));

            }

            if (args[2].equals("--reject")) {

                return pullRequestService.reject(parseId(args[3]));

            }
        }

        if (args.length == 6 && args[4].equals("-m")) {

            return pullRequestService.create(args[2], args[3], args[5]);

        }

        throw new IllegalArgumentException("Invalid pull request command.");

    }


    private int parseId(String value) {

        try {

            int id = Integer.parseInt(value);

            if (id <= 0) {
                throw new IllegalArgumentException("Invalid pull request ID.");
            }

            return id;

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException( "Invalid pull request ID.");
        }
    }
}