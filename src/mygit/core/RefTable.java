package mygit.core;

import mygit.datastructures.MyHashMap;

public class RefTable {

    private final MyHashMap<String> lastCommits;

    public RefTable() {
        lastCommits = new MyHashMap<>();
    }

    public void set(String branch, String hash) {
        lastCommits.put(branch, hash);
    }

    public String get(String branch) {
        return lastCommits.get(branch);
    }

    public boolean contains(String branch) {
        return lastCommits.containsKey(branch);
    }

    public void remove(String branch) {
        lastCommits.remove(branch);
    }
}