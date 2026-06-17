package com.dictionary.service;

import com.dictionary.entity.Word;
import com.dictionary.exception.DictionaryException;
import com.dictionary.repository.CoreWordRepository;
import com.dictionary.repository.CustomWordRepository;
import com.dictionary.repository.WordRepository;
import com.dictionary.util.FileHandler;
import com.dictionary.util.LogUtil;
import com.dictionary.util.StringUtil;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 词典核心业务管理类
 * 管理多词库、词条增删改查、排序等核心功能
 */
public class DictionaryManager {

    /** 所有词库，键为词库名称 */
    private final Map<String, WordRepository> libraries;

    /** 当前活跃词库名称 */
    private String activeLibraryName;

    /** 查询历史记录（用于统计） */
    private final List<QueryRecord> queryHistory;

    private static final String STATS_DIR = "data/stats";
    private static final String QUERY_HISTORY_FILE = STATS_DIR + "/query_history.csv";

    public DictionaryManager() {
        this.libraries = new LinkedHashMap<>();
        this.queryHistory = new ArrayList<>();
    }

    /**
     * 初始化默认词库
     */
    public void init() throws DictionaryException {
        // 创建核心词库
        CoreWordRepository coreRepo = new CoreWordRepository();
        libraries.put(coreRepo.getLibraryName(), coreRepo);

        // 创建自定义词库
        CustomWordRepository customRepo = new CustomWordRepository();
        libraries.put(customRepo.getLibraryName(), customRepo);

        // 默认激活核心词库
        this.activeLibraryName = coreRepo.getLibraryName();

        // 从文件加载数据
        try {
            FileHandler.loadRepository(coreRepo);
        } catch (DictionaryException e) {
            System.out.println("[提示] 核心词库文件加载: " + e.getMessage());
        }
        try {
            FileHandler.loadRepository(customRepo);
        } catch (DictionaryException e) {
            System.out.println("[提示] 自定义词库文件加载: " + e.getMessage());
        }

        // 加载查询历史
        loadQueryHistory();

        LogUtil.log("系统启动", "初始化词库完成，核心词库: " + coreRepo.size() + " 条，自定义词库: " + customRepo.size() + " 条", "成功");
    }

    /**
     * 获取当前活跃词库
     */
    public WordRepository getActiveRepository() {
        return libraries.get(activeLibraryName);
    }

    /**
     * 切换词库
     */
    public void switchLibrary(String libraryName) throws DictionaryException {
        if (!libraries.containsKey(libraryName)) {
            throw new DictionaryException("词库不存在: " + libraryName,
                    DictionaryException.ERR_LIBRARY_NOT_FOUND);
        }
        this.activeLibraryName = libraryName;
        LogUtil.log("切换词库", "切换到: " + libraryName, "成功");
    }

    /**
     * 获取所有词库名称列表
     */
    public List<String> getLibraryNames() {
        return new ArrayList<>(libraries.keySet());
    }

    /**
     * 重命名词库
     */
    public void renameLibrary(String oldName, String newName) throws DictionaryException {
        if (!libraries.containsKey(oldName)) {
            throw new DictionaryException("词库不存在: " + oldName, DictionaryException.ERR_LIBRARY_NOT_FOUND);
        }
        if (StringUtil.isBlank(newName)) {
            throw new DictionaryException("新名称不能为空", DictionaryException.ERR_INVALID_INPUT);
        }
        if (libraries.containsKey(newName)) {
            throw new DictionaryException("词库名称已存在: " + newName, DictionaryException.ERR_INVALID_INPUT);
        }
        WordRepository repo = libraries.remove(oldName);
        repo.setLibraryName(newName);
        libraries.put(newName, repo);
        if (activeLibraryName.equals(oldName)) {
            activeLibraryName = newName;
        }
        FileHandler.saveMetadata(repo);
        LogUtil.log("重命名词库", oldName + " -> " + newName, "成功");
    }

    private static final String CUSTOM_LIBRARY_NAME = "用户自定义词库";

    // ==================== 词条操作 ====================

    /**
     * 添加词条 —— 用户手动新增的词条自动写入"用户自定义词库"
     */
    public void addWord(Word word) throws DictionaryException {
        WordRepository customRepo = libraries.get(CUSTOM_LIBRARY_NAME);
        if (customRepo != null) {
            customRepo.addWord(word);
            FileHandler.saveRepository(customRepo);
            FileHandler.saveMetadata(customRepo);
        } else {
            // 降级：写入当前活跃词库
            getActiveRepository().addWord(word);
            FileHandler.saveRepository(getActiveRepository());
            FileHandler.saveMetadata(getActiveRepository());
        }
    }

    /**
     * 删除词条
     */
    public boolean removeWord(String english) throws DictionaryException {
        boolean result = getActiveRepository().removeWord(english);
        if (result) {
            FileHandler.saveMetadata(getActiveRepository());
        }
        return result;
    }

    /**
     * 更新词条
     */
    public boolean updateWord(Word word) throws DictionaryException {
        boolean result = getActiveRepository().updateWord(word);
        if (result) {
            FileHandler.saveMetadata(getActiveRepository());
        }
        return result;
    }

    /**
     * 按英文精准查询（跨所有词库）
     */
    public Word searchByEnglish(String english) {
        if (StringUtil.isBlank(english)) return null;
        recordQuery(english);
        for (WordRepository repo : libraries.values()) {
            Word word = repo.findByEnglish(english);
            if (word != null) {
                word.incrementQueryCount();
                return word;
            }
        }
        return null;
    }

    /**
     * 按中文释义查询（跨所有词库）
     */
    public List<Word> searchByChinese(String chinese) {
        List<Word> result = new ArrayList<>();
        if (StringUtil.isBlank(chinese)) return result;
        recordQuery(chinese);
        for (WordRepository repo : libraries.values()) {
            List<Word> found = repo.findByChinese(chinese);
            for (Word w : found) {
                w.incrementQueryCount();
            }
            result.addAll(found);
        }
        return result;
    }

    /**
     * 模糊查询联想（跨所有词库）
     */
    public List<Word> fuzzySearch(String keyword) {
        List<Word> result = new ArrayList<>();
        if (StringUtil.isBlank(keyword)) return result;
        Set<String> seen = new HashSet<>();
        for (WordRepository repo : libraries.values()) {
            for (Word w : repo.fuzzySearch(keyword)) {
                if (!seen.contains(w.getEnglish().toLowerCase())) {
                    seen.add(w.getEnglish().toLowerCase());
                    result.add(w);
                }
            }
        }
        return result;
    }

    // ==================== 排序功能 ====================

    /**
     * 按首字母升序排序
     */
    public List<Word> sortByAlphabetAsc() {
        List<Word> words = getActiveRepository().getAllWords();
        Collections.sort(words, new Comparator<Word>() {
            @Override
            public int compare(Word a, Word b) {
                return a.getEnglish().compareToIgnoreCase(b.getEnglish());
            }
        });
        return words;
    }

    /**
     * 按首字母降序排序
     */
    public List<Word> sortByAlphabetDesc() {
        List<Word> words = getActiveRepository().getAllWords();
        Collections.sort(words, new Comparator<Word>() {
            @Override
            public int compare(Word a, Word b) {
                return b.getEnglish().compareToIgnoreCase(a.getEnglish());
            }
        });
        return words;
    }

    /**
     * 按查询频率排序（降序）
     */
    public List<Word> sortByQueryCount() {
        List<Word> words = getActiveRepository().getAllWords();
        Collections.sort(words, new Comparator<Word>() {
            @Override
            public int compare(Word a, Word b) {
                return Integer.compare(b.getQueryCount(), a.getQueryCount());
            }
        });
        return words;
    }

    // ==================== 数据持久化 ====================

    /**
     * 保存所有词库到文件（含元数据和查询历史）
     */
    public void saveAll() {
        for (WordRepository repo : libraries.values()) {
            try {
                FileHandler.saveRepository(repo);
                FileHandler.saveMetadata(repo);
            } catch (DictionaryException e) {
                System.err.println("[保存失败] " + repo.getLibraryName() + ": " + e.getMessage());
            }
        }
        saveQueryHistory();
    }

    // ==================== 统计相关 ====================

    /**
     * 获取查询历史
     */
    public List<QueryRecord> getQueryHistory() {
        return new ArrayList<>(queryHistory);
    }

    /**
     * 获取指定时间之后的查询次数
     */
    public int getQueryCountSince(java.util.Date since) {
        int count = 0;
        for (QueryRecord record : queryHistory) {
            if (record.getTime().after(since) || record.getTime().equals(since)) {
                count++;
            }
        }
        return count;
    }

    private void recordQuery(String keyword) {
        QueryRecord record = new QueryRecord(keyword, new java.util.Date());
        queryHistory.add(record);
        appendQueryRecord(record);
    }

    /** 追加单条查询记录到文件 */
    private void appendQueryRecord(QueryRecord record) {
        ensureDir(STATS_DIR);
        BufferedWriter writer = null;
        try {
            File file = new File(QUERY_HISTORY_FILE);
            boolean needHeader = !file.exists() || file.length() == 0;
            writer = new BufferedWriter(new OutputStreamWriter(
                    new FileOutputStream(file, true), "UTF-8"));
            if (needHeader) {
                writer.write("时间,关键词");
                writer.newLine();
            }
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            writer.write(sdf.format(record.getTime()) + "," + record.getKeyword());
            writer.newLine();
        } catch (IOException e) {
            System.err.println("[查询历史追加失败] " + e.getMessage());
        } finally {
            closeQuietly(writer);
        }
    }

    /** 从文件加载查询历史 */
    private void loadQueryHistory() {
        File file = new File(QUERY_HISTORY_FILE);
        if (!file.exists()) return;
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
            String line;
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                if (first) { first = false; continue; } // 跳过表头
                line = line.trim();
                if (line.isEmpty()) continue;
                int idx = line.indexOf(',');
                if (idx > 0) {
                    String timeStr = line.substring(0, idx);
                    String keyword = line.substring(idx + 1);
                    try {
                        java.util.Date time = sdf.parse(timeStr);
                        queryHistory.add(new QueryRecord(keyword, time));
                    } catch (Exception ignored) {}
                }
            }
        } catch (IOException e) {
            System.err.println("[查询历史加载失败] " + e.getMessage());
        } finally {
            closeQuietly(reader);
        }
    }

    /** 保存全部查询历史到文件（覆盖写） */
    private void saveQueryHistory() {
        ensureDir(STATS_DIR);
        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new OutputStreamWriter(
                    new FileOutputStream(QUERY_HISTORY_FILE), "UTF-8"));
            writer.write("时间,关键词");
            writer.newLine();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            for (QueryRecord record : queryHistory) {
                writer.write(sdf.format(record.getTime()) + "," + record.getKeyword());
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("[查询历史保存失败] " + e.getMessage());
        } finally {
            closeQuietly(writer);
        }
    }

    private void ensureDir(String dirPath) {
        File dir = new File(dirPath);
        if (!dir.exists()) { dir.mkdirs(); }
    }

    private void closeQuietly(Closeable closeable) {
        if (closeable != null) {
            try { closeable.close(); } catch (IOException ignored) {}
        }
    }

    public String getActiveLibraryName() {
        return activeLibraryName;
    }

    public Map<String, WordRepository> getLibraries() {
        return libraries;
    }

    /**
     * 查询记录内部类
     */
    public static class QueryRecord {
        private final String keyword;
        private final java.util.Date time;

        public QueryRecord(String keyword, java.util.Date time) {
            this.keyword = keyword;
            this.time = time;
        }

        public String getKeyword() {
            return keyword;
        }

        public java.util.Date getTime() {
            return time;
        }
    }
}
