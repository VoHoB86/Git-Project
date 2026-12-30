package mygit.storage;

import mygit.datastructures.MyArrayList;
import mygit.exceptions.StorageException;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class FileManager implements IFileManager {

    @Override
    public boolean exists(String path) {
        return Files.exists(Path.of(path));
    }

    @Override
    public boolean isDirectory(String path) {
        return Files.isDirectory(Path.of(path));
    }

    @Override
    public void createDirectory(String path) {

        try {
            Files.createDirectories(Path.of(path));

        } catch (IOException e) {
            throw new StorageException("Cannot create directory: " + path, e);
        }
    }

    @Override
    public String readText(String path) {

        try {
            return Files.readString(Path.of(path));

        } catch (IOException e) {
            throw new StorageException("Cannot read file: " + path, e);
        }
    }

    @Override
    public byte[] readBytes(String path) {

        try {
            return Files.readAllBytes(Path.of(path));

        } catch (IOException e) {
            throw new StorageException("Cannot read file: " + path, e);
        }
    }

    @Override
    public void writeText(String path, String content) {

        try {
            createParent(path);
            Files.writeString(Path.of(path), content);

        } catch (IOException e) {
            throw new StorageException("Cannot write file: " + path, e);
        }
    }

    @Override
    public void writeBytes(String path, byte[] content) {

        try {
            createParent(path);
            Files.write(Path.of(path), content);

        } catch (IOException e) {
            throw new StorageException("Cannot write file: " + path, e);
        }
    }

    @Override
    public void copyFile(String source, String target) {

        try
        {
            createParent(target);
            //یعنی اگر فایل مقصد از قبل وجود دارد، آن را با فایل جدید جایگزین کن.
            Files.copy(Path.of(source),Path.of(target),StandardCopyOption.REPLACE_EXISTING);

        } catch (IOException e) {
            throw new StorageException("Cannot copy file: " + source, e);
        }
    }

    @Override
    public void deleteFile(String path) {

        if (isDirectory(path)) {
            throw new StorageException("Path is a directory: " + path);
        }

        try {
            Files.deleteIfExists(Path.of(path));

        } catch (IOException e) {
            throw new StorageException("Cannot delete file: " + path, e);
        }
    }

    @Override
    public void deleteDirectory(String path) {

        File directory = new File(path);

        if (!exists(path)) {
            return;
        }

        if (!isDirectory(path)) {
            throw new StorageException("Path is not a directory: " + path);
        }

        deleteAll(directory);
    }

    @Override
    public boolean deleteEmptyDirectory(String path) {

        String[] children = new File(path).list();

        if (children == null || children.length > 0) {
            return false;
        }

        deleteDirectory(path);
        return true;
    }

    @Override
    public MyArrayList<String> listFiles(String path) {

        MyArrayList<String> files = new MyArrayList<>();

        if (!isDirectory(path)) {
            throw new StorageException("Directory not found: " + path);
        }

        collectFiles(new File(path), files);

        return files;
    }

    private void createParent(String path) {

        Path parent = Path.of(path).getParent();

        if (parent != null) {
            createDirectory(parent.toString());
        }
    }

    private void deleteAll(File file)
    {
        //این شرط باعث می‌شود هنگام حذف بازگشتی، وارد پوشه‌ای که صرفاً یک پیوند به مکان دیگری است نشویم و اشتباهاً محتویات مقصد آن را حذف نکنیم.

        if (file.isDirectory() && !Files.isSymbolicLink(file.toPath()))
        {
            File[] children = file.listFiles();

            if (children == null) {
                throw new StorageException("Cannot access directory: " + file.getPath());
            }

            for (File child : children) {
                deleteAll(child);
            }
        }

        try {
            Files.deleteIfExists(file.toPath());

        } catch (IOException e) {
            throw new StorageException("Cannot delete: " + file.getPath(), e);
        }
    }

    private void collectFiles(File directory,MyArrayList<String> files)
    {

        File[] children = directory.listFiles();

        if (children == null) {
            throw new StorageException("Cannot access directory: " + directory.getPath());
        }

        for (File child : children) {

            if (Files.isSymbolicLink(child.toPath())) {
                continue;
            }

            if (child.isDirectory()) {
                collectFiles(child, files);

            } else if (child.isFile()) {
                files.add(child.getPath());
            }
        }
    }

    @Override
    public MyArrayList<String> listDirectories(String path) {

        File[] children = new File(path).listFiles();

        if (children == null) {
            throw new StorageException("Cannot access directory: " + path);
        }

        MyArrayList<String> folders = new MyArrayList<>();

        for (File child : children) {

            if (child.isDirectory()) {
                folders.add(child.getName());
            }
        }

        return folders;
    }
}