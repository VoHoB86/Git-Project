package mygit.service;

import mygit.core.Repository;
import mygit.exceptions.GitException;
import mygit.storage.IRepositoryStorage;

public class RepositoryService {

    private final IRepositoryStorage storage;
    private final String path;
    private Repository repo;

    public RepositoryService(IRepositoryStorage storage, String path) {

        this.storage = storage;
        this.path = path;

        if (storage.exists(path)) {
            repo = storage.load(path);
        }
    }

    public void init() {

        if (storage.exists(path)) {
            throw new GitException("Repository already exists.");
        }

        Repository newRepo = new Repository(path);
        storage.init(newRepo);
        repo = newRepo;
    }

    public void register(String name, String email) {

        Repository current = getRepository();

        if (name.trim().isEmpty()) {
            throw new GitException("Name cannot be empty.");
        }

        if (!email.contains("@")) {
            throw new GitException("Invalid email: " + email);
        }

        current.getConfig().register(name, email);
        storage.saveConfig(current);
    }

    public Repository getRepository() {

        if (repo == null) {
            throw new GitException("Not a git repository. Run git init first.");
        }

        return repo;
    }
}