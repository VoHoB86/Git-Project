package mygit.datastructures;

public class BranchTree {

    private class Node {

        String name;
        Node parent;
        String forkCommitId;

        MyArrayList<Node> children;
        MyLinkedList<String> commits;

        Node(String name, Node parent, String forkCommitId) {

            this.name = name;
            this.parent = parent;
            this.forkCommitId = forkCommitId;

            children = new MyArrayList<>();
            commits = new MyLinkedList<>();
        }
    }

    private Node root;
    private MyHashMap<Node> branches;

    public BranchTree() {

        root = new Node("main", null, null);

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

        Node node = new Node(name, parent, forkCommitId);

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

        if (node.parent == null)
            return null;

        return node.parent.name;
    }

    public String getForkCommitId(String name) {

        Node node = branches.get(name);

        if (node == null)
            throw new IllegalArgumentException("Branch not found.");

        return node.forkCommitId;
    }

    public void addCommit(String name, String commitId) {

        Node node = branches.get(name);

        if (node == null)
            throw new IllegalArgumentException("Branch not found.");

        node.commits.addLast(commitId);
    }

    public String getHead(String name) {

        Node node = branches.get(name);

        if (node == null)
            throw new IllegalArgumentException("Branch not found.");

        if (node.commits.isEmpty())
            return node.forkCommitId;

        return node.commits.getLast();
    }

    public MyLinkedList<String> getCommits(String name) {

        Node node = branches.get(name);

        if (node == null)
            throw new IllegalArgumentException("Branch not found.");

        return node.commits;
    }

    public MyArrayList<String> getBranches() {

        MyArrayList<String> list = new MyArrayList<>();

        traverse(root, list);

        return list;
    }

    private void traverse(Node node, MyArrayList<String> list) {

        list.add(node.name);

        for (int i = 0; i < node.children.size(); i++) {

            traverse(node.children.get(i), list);
        }
    }

    public int size() {

        return branches.size();
    }
}