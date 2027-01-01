package mygit;

import mygit.storage.*;
import mygit.service.*;
import mygit.view.*;

public class Main {

    public static void main(String[] args) {

        String path = System.getProperty("user.dir");


        IFileManager fileManager = new FileManager();

        IRepositoryStorage storage = new RepositoryStorage(fileManager);

        RepositoryService repositoryService = new RepositoryService(storage, path);

        WorkspaceService workspaceService = new WorkspaceService(repositoryService, storage, fileManager);

        CommitService commitService = new CommitService(repositoryService, storage,workspaceService, fileManager);

        BranchService branchService = new BranchService(repositoryService, workspaceService, storage);

        HistoryService historyService = new HistoryService(repositoryService);

        MergeService mergeService = new MergeService(repositoryService, workspaceService,commitService, storage, fileManager);

        RemoteService remoteService = new RemoteService(repositoryService, workspaceService,storage, fileManager);

        PullRequestService pullRequestService = new PullRequestService(repositoryService, storage);

        CommandParser parser = new CommandParser();

        CommandHandler handler = new CommandHandler(repositoryService,workspaceService,commitService,branchService,historyService,mergeService,remoteService,pullRequestService);

        ConsoleView view = new ConsoleView(parser, handler);

        view.start();
    }
}