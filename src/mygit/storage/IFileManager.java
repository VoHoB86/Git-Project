package mygit.storage;

import mygit.datastructures.MyArrayList;

public interface IFileManager {

    boolean exists(String path);

    boolean isDirectory(String path);

    void createDirectory(String path);

    String readText(String path);

    byte[] readBytes(String path);

    void writeText(String path, String content);

    void writeBytes(String path, byte[] content);

    void copyFile(String source, String target);

    void deleteFile(String path);

    void deleteDirectory(String path);

    MyArrayList<String> listFiles(String path);

    MyArrayList<String> listDirectories(String path);

    boolean deleteEmptyDirectory(String path);
}