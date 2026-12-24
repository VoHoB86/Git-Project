package mygit.storage;

import mygit.core.Repository;
import mygit.core.Commit;
import mygit.core.StagedFile;
import mygit.core.TrackedFile;

public interface IRepositoryStorage {

    boolean exists(String path);

    void init(Repository repo);

    Repository load(String path);

    void saveConfig(Repository repo);

    void saveHead(Repository repo);

    void saveBranches(Repository repo);

    void saveCommit(Repository repo, Commit commit);

    // ذخیره فهرست اطلاعات فایل‌های Staged
    void saveStaging(Repository repo);

    // 	ذخیره کپی فیزیکی فایل در Staging، در صورت نیاز
    void stageFile(Repository repo, StagedFile file);

    void unstageFile(Repository repo, String path);

    void clearStaging(Repository repo);

    byte[] readCommitFile(Repository repo, TrackedFile file);

    void saveMergeState(Repository repo);

    void savePullRequests(Repository repo);
}