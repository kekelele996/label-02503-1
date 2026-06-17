package com.dictionary.service;

import com.dictionary.entity.Word;
import com.dictionary.exception.DictionaryException;
import com.dictionary.repository.WordRepository;
import com.dictionary.util.DateUtil;
import com.dictionary.util.LogUtil;
import com.dictionary.util.StringUtil;

import java.io.*;
import java.util.*;

/**
 * 学习辅助服务类
 * 实现单词本、背诵计划、自测、学习进度统计
 */
public class StudyAssistant {

    private static final String WORDBOOK_DIR = "data/wordbook";
    private static final String WORDBOOK_FILE = WORDBOOK_DIR + "/wordbook.csv";
    private static final String WRONG_BOOK_FILE = WORDBOOK_DIR + "/wrong_book.csv";
    private static final String STATS_DIR = "data/stats";
    private static final String TEST_RECORDS_FILE = STATS_DIR + "/test_records.csv";
    private static final String ADD_RECORDS_FILE = STATS_DIR + "/add_records.csv";

    private final DictionaryManager dictionaryManager;

    /** 单词本（存储加入单词本的单词英文） */
    private final List<String> wordbook;

    /** 错题本 */
    private final List<String> wrongBook;

    /** 测试记录 */
    private final List<TestRecord> testRecords;

    /** 新增词条记录（用于统计） */
    private final List<AddRecord> addRecords;

    public StudyAssistant(DictionaryManager dictionaryManager) {
        this.dictionaryManager = dictionaryManager;
        this.wordbook = new ArrayList<>();
        this.wrongBook = new ArrayList<>();
        this.testRecords = new ArrayList<>();
        this.addRecords = new ArrayList<>();
    }

    /**
     * 初始化，从文件加载单词本、错题本、测试记录、新增记录
     */
    public void init() {
        loadWordbook();
        loadWrongBook();
        loadTestRecords();
        loadAddRecords();
    }

    // ==================== 单词本功能 ====================

    /**
     * 将单词加入单词本
     */
    public void addToWordbook(String english) throws DictionaryException {
        if (StringUtil.isBlank(english)) {
            throw new DictionaryException("单词不能为空", DictionaryException.ERR_INVALID_INPUT);
        }
        // 验证单词是否存在于词库中（使用findWord避免增加查询计数）
        Word word = findWord(english);
        if (word == null) {
            throw new DictionaryException("词库中不存在该单词: " + english, DictionaryException.ERR_WORD_NOT_FOUND);
        }
        String lowerEnglish = english.toLowerCase();
        if (wordbook.contains(lowerEnglish)) {
            throw new DictionaryException("该单词已在单词本中: " + english, DictionaryException.ERR_WORD_EXISTS);
        }
        wordbook.add(lowerEnglish);
        saveWordbook();
        LogUtil.log("单词本", "添加: " + english, "成功");
    }

    /**
     * 从单词本移除单词
     */
    public boolean removeFromWordbook(String english) {
        boolean removed = wordbook.remove(english.toLowerCase());
        if (removed) {
            saveWordbook();
            LogUtil.log("单词本", "移除: " + english, "成功");
        }
        return removed;
    }

    /**
     * 标记学习状态
     * @param status 0-未背诵 1-背诵中 2-已掌握
     */
    public void markStudyStatus(String english, int status) throws DictionaryException {
        Word word = findWord(english);
        if (word == null) {
            throw new DictionaryException("单词不存在: " + english, DictionaryException.ERR_WORD_NOT_FOUND);
        }
        if (status < 0 || status > 2) {
            throw new DictionaryException("无效的学习状态: " + status, DictionaryException.ERR_INVALID_INPUT);
        }
        word.setStudyStatus(status);
        LogUtil.log("学习状态", english + " -> " + word.getStudyStatusText(), "成功");
    }

    /**
     * 获取单词本中的所有单词（按学习状态分类）
     */
    public Map<String, List<Word>> getWordbookByStatus() {
        Map<String, List<Word>> result = new LinkedHashMap<>();
        result.put("未背诵", new ArrayList<Word>());
        result.put("背诵中", new ArrayList<Word>());
        result.put("已掌握", new ArrayList<Word>());

        for (String english : wordbook) {
            Word word = findWord(english);
            if (word != null) {
                result.get(word.getStudyStatusText()).add(word);
            }
        }
        return result;
    }

    /**
     * 获取单词本中所有单词
     */
    public List<Word> getWordbookWords() {
        List<Word> words = new ArrayList<>();
        for (String english : wordbook) {
            Word word = findWord(english);
            if (word != null) {
                words.add(word);
            }
        }
        return words;
    }

    // ==================== 背诵计划与测试 ====================

    /**
     * 生成背诵清单（从单词本中随机抽取未掌握的单词）
     * @param count 每日背诵数量
     */
    public List<Word> generateStudyPlan(int count) throws DictionaryException {
        if (count <= 0) {
            throw new DictionaryException("背诵数量必须大于0", DictionaryException.ERR_INVALID_INPUT);
        }

        List<Word> unmastered = new ArrayList<>();
        for (String english : wordbook) {
            Word word = findWord(english);
            if (word != null && word.getStudyStatus() == 2) {
                unmastered.add(word);
            }
        }

        if (unmastered.isEmpty()) {
            throw new DictionaryException("单词本中没有未掌握的单词", DictionaryException.ERR_INVALID_INPUT);
        }

        // 随机打乱
        Collections.shuffle(unmastered);

        int actualCount = Math.min(count, unmastered.size());
        List<Word> plan = new ArrayList<>(unmastered.subList(0, actualCount));

        // 标记为背诵中
        for (Word w : plan) {
            w.setStudyStatus(1);
        }

        LogUtil.log("背诵计划", "生成 " + actualCount + " 个单词的背诵清单", "成功");
        return plan;
    }

    /**
     * 英译中测试
     * @param word 要测试的单词
     * @param userAnswer 用户输入的中文答案
     * @return 是否正确
     */
    public boolean testEnglishToChinese(Word word, String userAnswer) {
        if (word == null || StringUtil.isBlank(userAnswer)) return false;

        boolean correct = false;
        for (String meaning : word.getMeanings()) {
            if (meaning.contains(userAnswer.trim()) || userAnswer.trim().contains(meaning)) {
                correct = true;
                break;
            }
        }

        recordTestResult(word.getEnglish(), "英译中", correct);
        if (!correct) {
            addToWrongBook(word.getEnglish());
        }
        return correct;
    }

    /**
     * 中译英测试
     * @param word 要测试的单词
     * @param userAnswer 用户输入的英文答案
     * @return 是否正确
     */
    public boolean testChineseToEnglish(Word word, String userAnswer) {
        if (word == null || StringUtil.isBlank(userAnswer)) return false;

        boolean correct = word.getEnglish().equalsIgnoreCase(userAnswer.trim());

        recordTestResult(word.getEnglish(), "中译英", correct);
        if (!correct) {
            addToWrongBook(word.getEnglish());
        }
        return correct;
    }

    private void recordTestResult(String english, String mode, boolean correct) {
        TestRecord record = new TestRecord(english, mode, correct, new Date());
        testRecords.add(record);
        appendTestRecord(record);
        LogUtil.log("测试结果", english + " [" + mode + "] " + (correct ? "正确" : "错误"), "记录");
    }

    /**
     * 内部查找单词（不增加查询计数），用于单词本、错题本等内部操作
     */
    private Word findWord(String english) {
        for (com.dictionary.repository.WordRepository repo : dictionaryManager.getLibraries().values()) {
            Word word = repo.findByEnglish(english);
            if (word != null) {
                return word;
            }
        }
        return null;
    }

    // ==================== 错题本 ====================

    private void addToWrongBook(String english) {
        String lower = english.toLowerCase();
        if (!wrongBook.contains(lower)) {
            wrongBook.add(lower);
            saveWrongBook();
        }
    }

    public List<Word> getWrongBookWords() {
        List<Word> words = new ArrayList<>();
        for (String english : wordbook) {
            Word word = findWord(english);
            if (word != null) {
                words.add(word);
            }
        }
        return words;
    }

    public boolean removeFromWrongBook(String english) {
        boolean removed = wrongBook.remove(english.toLowerCase());
        if (removed) {
            saveWrongBook();
        }
        return removed;
    }

    public void clearWrongBook() {
        wrongBook.clear();
        saveWrongBook();
        LogUtil.log("错题本", "清空错题本", "成功");
    }

    // ==================== 学习进度统计 ====================

    /**
     * 生成学习统计报表
     */
    public String generateStatisticsReport() {
        Date weekStart = DateUtil.getWeekStart();
        Date monthStart = DateUtil.getMonthStart();

        // 查询次数统计
        int weeklyQueries = dictionaryManager.getQueryCountSince(weekStart);
        int monthlyQueries = dictionaryManager.getQueryCountSince(monthStart);

        // 新增词条统计
        int weeklyAdds = getAddCountSince(weekStart);
        int monthlyAdds = getAddCountSince(monthStart);

        // 背诵完成率
        int totalInWordbook = wordbook.size();
        int mastered = 0;
        for (String english : wrongBook) {
            Word word = findWord(english);
            if (word != null && word.getStudyStatus() == 2) {
                mastered++;
            }
        }
        double completionRate = totalInWordbook > 0 ? (mastered * 100.0 / totalInWordbook) : 0;

        // 测试正确率
        int weeklyTests = 0;
        int weeklyCorrect = 0;
        int monthlyTests = 0;
        int monthlyCorrect = 0;
        for (TestRecord record : testRecords) {
            if (!record.getTime().before(weekStart)) {
                weeklyTests++;
                if (record.isCorrect()) weeklyCorrect++;
            }
            if (!record.getTime().before(monthStart)) {
                monthlyTests++;
                if (record.isCorrect()) monthlyCorrect++;
            }
        }
        double weeklyAccuracy = weeklyTests > 0 ? (weeklyCorrect * 100.0 / weeklyTests) : 0;
        double monthlyAccuracy = monthlyTests > 0 ? (monthlyCorrect * 100.0 / monthlyTests) : 0;

        StringBuilder sb = new StringBuilder();
        sb.append("╔══════════════════════════════════════╗\n");
        sb.append("║         学 习 进 度 统 计 报 表        ║\n");
        sb.append("╠══════════════════════════════════════╣\n");
        sb.append("║ 统计日期: ").append(DateUtil.today()).append("                    ║\n");
        sb.append("╠══════════════════════════════════════╣\n");
        sb.append("║ 【查询统计】                          ║\n");
        sb.append("║   本周查询次数: ").append(String.format("%-20d", weeklyQueries)).append("  ║\n");
        sb.append("║   本月查询次数: ").append(String.format("%-20d", monthlyQueries)).append("  ║\n");
        sb.append("╠══════════════════════════════════════╣\n");
        sb.append("║ 【词条统计】                          ║\n");
        sb.append("║   本周新增词条: ").append(String.format("%-20d", weeklyAdds)).append("  ║\n");
        sb.append("║   本月新增词条: ").append(String.format("%-20d", monthlyAdds)).append("  ║\n");
        sb.append("╠══════════════════════════════════════╣\n");
        sb.append("║ 【背诵进度】                          ║\n");
        sb.append("║   单词本总数: ").append(String.format("%-22d", totalInWordbook)).append("║\n");
        sb.append("║   已掌握数量: ").append(String.format("%-22d", mastered)).append("║\n");
        sb.append("║   背诵完成率: ").append(String.format("%-21.1f%%", completionRate)).append("║\n");
        sb.append("╠══════════════════════════════════════╣\n");
        sb.append("║ 【测试统计】                          ║\n");
        sb.append("║   本周测试: ").append(weeklyTests).append("题, 正确率: ").append(String.format("%.1f%%", weeklyAccuracy));
        sb.append("\n");
        sb.append("║   本月测试: ").append(monthlyTests).append("题, 正确率: ").append(String.format("%.1f%%", monthlyAccuracy));
        sb.append("\n");
        sb.append("║   错题本数量: ").append(String.format("%-22d", wrongBook.size())).append("║\n");
        sb.append("╚══════════════════════════════════════╝");
        return sb.toString();
    }

    /**
     * 记录新增词条（用于统计）
     */
    public void recordAdd() {
        AddRecord record = new AddRecord(new Date());
        addRecords.add(record);
        appendAddRecord(record);
    }

    private int getAddCountSince(Date since) {
        int count = 0;
        for (AddRecord record : addRecords) {
            if (!record.getTime().before(since)) {
                count++;
            }
        }
        return count;
    }

    // ==================== 统计记录持久化 ====================

    private static final java.text.SimpleDateFormat SDF = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    private void appendTestRecord(TestRecord record) {
        ensureDir(STATS_DIR);
        BufferedWriter writer = null;
        try {
            File file = new File(TEST_RECORDS_FILE);
            boolean needHeader = !file.exists() || file.length() == 0;
            writer = new BufferedWriter(new OutputStreamWriter(
                    new FileOutputStream(file, true), "UTF-8"));
            if (needHeader) {
                writer.write("时间,单词,模式,结果");
                writer.newLine();
            }
            writer.write(SDF.format(record.getTime()) + "," + record.getEnglish() + ","
                    + record.getMode() + "," + (record.isCorrect() ? "正确" : "错误"));
            writer.newLine();
        } catch (IOException e) {
            System.err.println("[测试记录追加失败] " + e.getMessage());
        } finally {
            closeQuietly(writer);
        }
    }

    private void loadTestRecords() {
        File file = new File(TEST_RECORDS_FILE);
        if (!file.exists()) return;
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                if (first) { first = false; continue; }
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split(",", 4);
                if (parts.length >= 4) {
                    try {
                        Date time = SDF.parse(parts[0]);
                        testRecords.add(new TestRecord(parts[1], parts[2], "正确".equals(parts[3]), time));
                    } catch (Exception ignored) {}
                }
            }
        } catch (IOException e) {
            System.err.println("[测试记录加载失败] " + e.getMessage());
        } finally {
            closeQuietly(reader);
        }
    }

    private void appendAddRecord(AddRecord record) {
        ensureDir(STATS_DIR);
        BufferedWriter writer = null;
        try {
            File file = new File(ADD_RECORDS_FILE);
            boolean needHeader = !file.exists() || file.length() == 0;
            writer = new BufferedWriter(new OutputStreamWriter(
                    new FileOutputStream(file, true), "UTF-8"));
            if (needHeader) {
                writer.write("时间");
                writer.newLine();
            }
            writer.write(SDF.format(record.getTime()));
            writer.newLine();
        } catch (IOException e) {
            System.err.println("[新增记录追加失败] " + e.getMessage());
        } finally {
            closeQuietly(writer);
        }
    }

    private void loadAddRecords() {
        File file = new File(ADD_RECORDS_FILE);
        if (!file.exists()) return;
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                if (first) { first = false; continue; }
                line = line.trim();
                if (line.isEmpty()) continue;
                try {
                    Date time = SDF.parse(line);
                    addRecords.add(new AddRecord(time));
                } catch (Exception ignored) {}
            }
        } catch (IOException e) {
            System.err.println("[新增记录加载失败] " + e.getMessage());
        } finally {
            closeQuietly(reader);
        }
    }

    // ==================== 文件持久化 ====================

    private void loadWordbook() {
        File file = new File(WORDBOOK_FILE);
        if (!file.exists()) return;
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) {
                    wordbook.add(line.toLowerCase());
                }
            }
        } catch (IOException e) {
            System.err.println("[单词本加载失败] " + e.getMessage());
        } finally {
            closeQuietly(reader);
        }
    }

    private void saveWordbook() {
        ensureDir(WORDBOOK_DIR);
        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new OutputStreamWriter(
                    new FileOutputStream(WORDBOOK_FILE), "UTF-8"));
            for (String english : wordbook) {
                writer.write(english);
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("[单词本保存失败] " + e.getMessage());
        } finally {
            closeQuietly(writer);
        }
    }

    private void loadWrongBook() {
        File file = new File(WRONG_BOOK_FILE);
        if (!file.exists()) return;
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) {
                    wrongBook.add(line.toLowerCase());
                }
            }
        } catch (IOException e) {
            System.err.println("[错题本加载失败] " + e.getMessage());
        } finally {
            closeQuietly(reader);
        }
    }

    private void saveWrongBook() {
        ensureDir(WORDBOOK_DIR);
        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new OutputStreamWriter(
                    new FileOutputStream(WRONG_BOOK_FILE), "UTF-8"));
            for (String english : wrongBook) {
                writer.write(english);
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("[错题本保存失败] " + e.getMessage());
        } finally {
            closeQuietly(writer);
        }
    }

    private void ensureDir(String dirPath) {
        File dir = new File(dirPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    private void closeQuietly(Closeable closeable) {
        if (closeable != null) {
            try { closeable.close(); } catch (IOException ignored) {}
        }
    }

    // ==================== 内部记录类 ====================

    public static class TestRecord {
        private final String english;
        private final String mode;
        private final boolean correct;
        private final Date time;

        public TestRecord(String english, String mode, boolean correct, Date time) {
            this.english = english;
            this.mode = mode;
            this.correct = correct;
            this.time = time;
        }

        public String getEnglish() { return english; }
        public String getMode() { return mode; }
        public boolean isCorrect() { return correct; }
        public Date getTime() { return time; }
    }

    public static class AddRecord {
        private final Date time;
        public AddRecord(Date time) { this.time = time; }
        public Date getTime() { return time; }
    }
}
