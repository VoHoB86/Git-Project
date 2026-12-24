package mygit.datastructures;

import mygit.core.Branch;

public class BranchTree {

    private class Node {

        Branch branch;
        Node parent;
        MyArrayList<Node> children;

        Node(Branch branch, Node parent) {

            this.branch = branch;
            this.parent = parent;
            children = new MyArrayList<>();
        }
    }

    private Node root;
    private MyHashMap<Node> branches;

    public BranchTree() {

        Branch main = new Branch("main", null, null);

        root = new Node(main, null);

        branches = new MyHashMap<>();

        branches.put("main", root);
    }

    public void insert(String name, String parentName,String forkCommitId)
    {

        if (branches.containsKey(name))
            throw new IllegalArgumentException("Branch already exists.");

        Node parent = branches.get(parentName);

        if (parent == null)
            throw new IllegalArgumentException("Parent branch not found.");

        Branch branch = new Branch(name, parentName, forkCommitId);

        Node node = new Node(branch, parent);

        parent.children.add(node);

        branches.put(name, node);
    }

    public boolean contains(String name) {

        return branches.containsKey(name);
    }

    public String getParent(String name) {

        Node node = branches.get(name);

        if (node == null)
            throw new IllegalArgumentException("Branch not found.");

        return node.branch.getParentName();
    }

    public String getForkCommitId(String name) {

        Node node = branches.get(name);

        if (node == null)
            throw new IllegalArgumentException("Branch not found.");

        return node.branch.getForkCommitId();
    }

    public void addCommit(String name, String commitId) {

        Node node = branches.get(name);

        if (node == null)
            throw new IllegalArgumentException("Branch not found.");

        node.branch.getCommits().addLast(commitId);
    }

    public String getHead(String name) {

        Node node = branches.get(name);

        if (node == null)
            throw new IllegalArgumentException("Branch not found.");

        if (node.branch.getCommits().isEmpty())
            return node.branch.getForkCommitId();

        return node.branch.getCommits().getLast();
    }

    public MyLinkedList<String> getCommits(String name) {

        Node node = branches.get(name);

        if (node == null)
            throw new IllegalArgumentException("Branch not found.");

        return node.branch.getCommits();
    }

    public MyArrayList<String> getBranches() {

        MyArrayList<String> list = new MyArrayList<>();

        traverse(root, list);

        return list;
    }

    private void traverse(Node node, MyArrayList<String> list) {

        list.add(node.branch.getName());

        for (int i = 0; i < node.children.size(); i++) {

            traverse(node.children.get(i), list);
        }
    }

    public int size() {

        return branches.size();
    }
}