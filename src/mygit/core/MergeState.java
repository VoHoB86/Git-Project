package mygit.core;

import mygit.datastructures.AVLTree;
import mygit.datastructures.MyArrayList;

public class MergeState {

    private final String sendingBranch;
    private final String targetBranch;

    private final String baseCommitId;
    private final String sendingCommitId;

    private final AVLTree<Conflict> conflicts;

    public MergeState(String sendingBranch, String targetBranch,String baseCommitId, String sendingCommitId)
    {
        this.sendingBranch = sendingBranch;
        this.targetBranch = targetBranch;

        this.baseCommitId = baseCommitId;
        this.sendingCommitId = sendingCommitId;

        conflicts = new AVLTree<>();
    }

    public String getSendingBranch() {
        return sendingBranch;
    }

    public String getTargetBranch() {
        return targetBranch;
    }

    public String getBaseCommitId() {
        return baseCommitId;
    }

    public String getSendingCommitId() {
        return sendingCommitId;
    }

    public void addConflict(Conflict conflict) {
        conflicts.insert(conflict.getPath(), conflict);
    }

    public Conflict getConflict(String path) {
        return conflicts.search(path);
    }

    public void removeConflict(String path) {
        conflicts.remove(path);
    }

    public MyArrayList<Conflict> getConflicts() {
        return conflicts.inOrder();
    }

    public boolean hasConflicts() {
        return !conflicts.isEmpty();
    }

    public int size() {
        return conflicts.size();
    }
}