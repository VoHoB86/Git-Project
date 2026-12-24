package mygit.core;

import mygit.datastructures.MyLinkedList;

public class Branch {

    private final String name;
    private final String parentName;
    private final String forkCommitId;

    private final MyLinkedList<String> commits;

    public Branch(String name, String parentName,
                  String forkCommitId) {

        this.name = name;
        this.parentName = parentName;
        this.forkCommitId = forkCommitId;

        this.commits = new MyLinkedList<>();
    }

    public String getName() {
        return name;
    }

    public String getParentName() {
        return parentName;
    }

    public String getForkCommitId() {
        return forkCommitId;
    }

    public MyLinkedList<String> getCommits() {
        return commits;
    }
}