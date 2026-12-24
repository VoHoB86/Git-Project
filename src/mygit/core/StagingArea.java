package mygit.core;

import mygit.datastructures.AVLTree;
import mygit.datastructures.MyArrayList;

public class StagingArea {

    private final AVLTree<StagedFile> files;

    public StagingArea() {
        files = new AVLTree<>();
    }

    public void add(StagedFile file) {
        files.insert(file.getPath(), file);
    }

    public StagedFile get(String path) {
        return files.search(path);
    }

    public void remove(String path) {
        files.remove(path);
    }

    public boolean contains(String path) {
        return files.contains(path);
    }

    public MyArrayList<StagedFile> getFiles() {
        return files.inOrder();
    }

    public int size() {
        return files.size();
    }

    public boolean isEmpty() {
        return files.isEmpty();
    }

    public void clear() {
        files.clear();
    }
}