package com.dictionary.service;

import com.dictionary.entity.Word;
import com.dictionary.exception.DictionaryException;
import com.dictionary.repository.WordRepository;
import com.dictionary.util.FileHandler;
import com.dictionary.util.LogUtil;

import java.util.List;

/**
 * 词库管理服务类
 * 负责词库的导入导出、备份恢复等管理操作
 */
public class WordLibraryManager {

    private final DictionaryManager dictionaryManager;

    public WordLibraryManager(DictionaryManager dictionaryManager) {
        this.dictionaryManager = dictionaryManager;
    }

    /**
     * 从CSV/TXT文件批量导入词条到当前词库
     * @return 成功导入的数量
     */
    public int importWords(String filePath) throws DictionaryException {
        WordRepository repo = dictionaryManager.getActiveRepository();
        int count = FileHandler.importFromCsv(filePath, repo);
        // 导入后自动保存
        FileHandler.saveRepository(repo);
        FileHandler.saveMetadata(repo);
        return count;
    }

    /**
     * 导出当前词库到CSV文件
     */
    public void exportWords(String filePath) throws DictionaryException {
        WordRepository repo = dictionaryManager.getActiveRepository();
        FileHandler.exportToCsv(repo.getAllWords(), filePath);
    }

    /**
     * 导出查询结果到CSV文件
     */
    public void exportSearchResult(List<Word> words, String filePath) throws DictionaryException {
        FileHandler.exportToCsv(words, filePath);
    }

    /**
     * 备份当前词库
     * @return 备份文件路径
     */
    public String backupCurrentLibrary() throws DictionaryException {
        WordRepository repo = dictionaryManager.getActiveRepository();
        return FileHandler.backup(repo);
    }

    /**
     * 从备份文件恢复当前词库
     * @return 恢复的词条数量
     */
    public int restoreFromBackup(String backupFilePath) throws DictionaryException {
        WordRepository repo = dictionaryManager.getActiveRepository();
        int count = FileHandler.restore(backupFilePath, repo);
        // 恢复后自动保存
        FileHandler.saveRepository(repo);
        FileHandler.saveMetadata(repo);
        return count;
    }

    /**
     * 列出所有备份文件
     */
    public List<String> listBackups() {
        return FileHandler.listBackups();
    }

    /**
     * 清空当前词库
     */
    public void clearCurrentLibrary() throws DictionaryException {
        WordRepository repo = dictionaryManager.getActiveRepository();
        String name = repo.getLibraryName();
        repo.clear();
        FileHandler.saveRepository(repo);
        FileHandler.saveMetadata(repo);
        LogUtil.log("清空词库", name, "成功");
    }
}
