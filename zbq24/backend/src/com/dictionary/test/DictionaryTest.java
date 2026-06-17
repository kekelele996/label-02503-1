package com.dictionary.test;

import com.dictionary.entity.Word;
import com.dictionary.exception.DictionaryException;
import com.dictionary.repository.CoreWordRepository;
import com.dictionary.repository.CustomWordRepository;
import com.dictionary.repository.WordRepository;
import com.dictionary.util.FileHandler;
import com.dictionary.util.StringUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * 词典系统单元测试类
 * 覆盖各模块核心场景
 */
public class DictionaryTest {

    private int passed = 0;
    private int failed = 0;
    private int total = 0;

    public static void main(String[] args) {
        DictionaryTest test = new DictionaryTest();
        test.runAllTests();
    }

    public void runAllTests() {
        System.out.println("═══════════════════════════════════════");
        System.out.println("       智能英汉双语词典 - 单元测试");
        System.out.println("═══════════════════════════════════════\n");

        // Word实体类测试
        testWordCreation();
        testWordEquals();
        testWordToCsv();

        // Repository测试
        testAddWord();
        testAddDuplicateWord();
        testRemoveWord();
        testUpdateWord();
        testFindByEnglish();
        testFindByChinese();
        testFuzzySearch();
        testClearRepository();

        // 自定义词库测试
        testCustomRepository();

        // StringUtil测试
        testStringUtilBlank();
        testStringUtilFuzzyMatch();
        testStringUtilParseCsv();
        testStringUtilIllegalChars();

        // 异常处理测试
        testInvalidInput();
        testEmptyInput();

        // IO测试
        testImportFileNotExist();
        testImportInvalidFormat();
        testExportAndImportRoundTrip();
        testExportEmptyList();
        testCsvWithExtendedFields();

        // 输出结果
        System.out.println("\n═══════════════════════════════════════");
        System.out.println("  测试结果: 总计 " + total + " 项, 通过 " + passed + " 项, 失败 " + failed + " 项");
        System.out.println("  通过率: " + String.format("%.1f%%", passed * 100.0 / total));
        System.out.println("═══════════════════════════════════════");
    }

    // ==================== Word实体类测试 ====================

    private void testWordCreation() {
        Word word = createTestWord("apple", "/ˈæpl/", "n.", "苹果");
        assertTest("Word创建-英文", "apple", word.getEnglish());
        assertTest("Word创建-音标", "/ˈæpl/", word.getPhonetic());
        assertTest("Word创建-词性", "n.", word.getPartOfSpeech());
        assertTest("Word创建-释义", true, word.getMeanings().contains("苹果"));
        assertTest("Word创建-查询次数初始值", 0, word.getQueryCount());
        assertTest("Word创建-学习状态初始值", 0, word.getStudyStatus());
    }

    private void testWordEquals() {
        Word w1 = createTestWord("apple", "/ˈæpl/", "n.", "苹果");
        Word w2 = createTestWord("Apple", "/ˈæpl/", "n.", "苹果");
        Word w3 = createTestWord("banana", "/bəˈnɑːnə/", "n.", "香蕉");
        assertTest("Word相等-忽略大小写", true, w1.equals(w2));
        assertTest("Word不相等", false, w1.equals(w3));
    }

    private void testWordToCsv() {
        Word word = createTestWord("apple", "/ˈæpl/", "n.", "苹果");
        String csv = word.toCsvLine();
        assertTest("Word转CSV包含英文", true, csv.contains("apple"));
        assertTest("Word转CSV包含释义", true, csv.contains("苹果"));
    }

    // ==================== Repository测试 ====================

    private void testAddWord() {
        try {
            WordRepository repo = new CoreWordRepository();
            Word word = createTestWord("test", "/test/", "n.", "测试");
            repo.addWord(word);
            assertTest("添加词条-数量", 1, repo.size());
            assertTest("添加词条-包含", true, repo.contains("test"));
        } catch (DictionaryException e) {
            failTest("添加词条", e.getMessage());
        }
    }

    private void testAddDuplicateWord() {
        try {
            WordRepository repo = new CoreWordRepository();
            Word w1 = createTestWord("test", "/test/", "n.", "测试");
            Word w2 = createTestWord("test", "/test/", "v.", "测试2");
            repo.addWord(w1);
            try {
                repo.addWord(w2);
                failTest("重复添加-应抛异常", "未抛出异常");
            } catch (DictionaryException e) {
                assertTest("重复添加-异常码", DictionaryException.ERR_WORD_EXISTS, e.getErrorCode());
            }
        } catch (DictionaryException e) {
            failTest("重复添加测试", e.getMessage());
        }
    }

    private void testRemoveWord() {
        try {
            WordRepository repo = new CoreWordRepository();
            repo.addWord(createTestWord("remove", "/rɪˈmuːv/", "v.", "移除"));
            boolean removed = repo.removeWord("remove");
            assertTest("删除词条-结果", true, removed);
            assertTest("删除词条-数量", 0, repo.size());
            boolean notFound = repo.removeWord("nonexistent");
            assertTest("删除不存在词条", false, notFound);
        } catch (DictionaryException e) {
            failTest("删除词条", e.getMessage());
        }
    }

    private void testUpdateWord() {
        try {
            WordRepository repo = new CoreWordRepository();
            repo.addWord(createTestWord("update", "/ʌpˈdeɪt/", "v.", "更新"));
            Word updated = createTestWord("update", "/ʌpˈdeɪt/", "v.", "更新;升级");
            boolean result = repo.updateWord(updated);
            assertTest("更新词条-结果", true, result);
            Word found = repo.findByEnglish("update");
            assertTest("更新词条-释义数量", 2, found.getMeanings().size());
        } catch (DictionaryException e) {
            failTest("更新词条", e.getMessage());
        }
    }

    private void testFindByEnglish() {
        try {
            WordRepository repo = new CoreWordRepository();
            repo.addWord(createTestWord("find", "/faɪnd/", "v.", "找到"));
            Word found = repo.findByEnglish("find");
            assertTest("英文查询-找到", true, found != null);
            assertTest("英文查询-忽略大小写", true, repo.findByEnglish("FIND") != null);
            assertTest("英文查询-不存在", true, repo.findByEnglish("notexist") == null);
        } catch (DictionaryException e) {
            failTest("英文查询", e.getMessage());
        }
    }

    private void testFindByChinese() {
        try {
            WordRepository repo = new CoreWordRepository();
            repo.addWord(createTestWord("apple", "/ˈæpl/", "n.", "苹果"));
            repo.addWord(createTestWord("pineapple", "/ˈpaɪnæpl/", "n.", "菠萝;凤梨"));
            List<Word> results = repo.findByChinese("苹果");
            assertTest("中文查询-结果数量", 1, results.size());
            List<Word> empty = repo.findByChinese("不存在");
            assertTest("中文查询-无结果", 0, empty.size());
        } catch (DictionaryException e) {
            failTest("中文查询", e.getMessage());
        }
    }

    private void testFuzzySearch() {
        try {
            WordRepository repo = new CoreWordRepository();
            repo.addWord(createTestWord("apple", "/ˈæpl/", "n.", "苹果"));
            repo.addWord(createTestWord("application", "/ˌæplɪˈkeɪʃn/", "n.", "应用;申请"));
            repo.addWord(createTestWord("apply", "/əˈplaɪ/", "v.", "申请;应用"));
            repo.addWord(createTestWord("banana", "/bəˈnɑːnə/", "n.", "香蕉"));

            List<Word> results = repo.fuzzySearch("app");
            assertTest("模糊查询-前缀匹配数量", 3, results.size());

            List<Word> chineseResults = repo.fuzzySearch("申请");
            assertTest("模糊查询-中文匹配", true, chineseResults.size() >= 1);
        } catch (DictionaryException e) {
            failTest("模糊查询", e.getMessage());
        }
    }

    private void testClearRepository() {
        try {
            WordRepository repo = new CoreWordRepository();
            repo.addWord(createTestWord("a", "", "n.", "一个"));
            repo.addWord(createTestWord("b", "", "n.", "二"));
            repo.clear();
            assertTest("清空词库-数量", 0, repo.size());
        } catch (DictionaryException e) {
            failTest("清空词库", e.getMessage());
        }
    }

    private void testCustomRepository() {
        try {
            CustomWordRepository repo = new CustomWordRepository("测试词库", "data/test_custom.csv");
            assertTest("自定义词库-名称", "测试词库", repo.getLibraryName());
            repo.addWord(createTestWord("custom", "/ˈkʌstəm/", "adj.", "自定义的"));
            assertTest("自定义词库-添加", 1, repo.size());
        } catch (DictionaryException e) {
            failTest("自定义词库", e.getMessage());
        }
    }

    // ==================== StringUtil测试 ====================

    private void testStringUtilBlank() {
        assertTest("StringUtil-null为空", true, StringUtil.isBlank(null));
        assertTest("StringUtil-空串为空", true, StringUtil.isBlank(""));
        assertTest("StringUtil-空格为空", true, StringUtil.isBlank("   "));
        assertTest("StringUtil-非空", false, StringUtil.isBlank("hello"));
    }

    private void testStringUtilFuzzyMatch() {
        assertTest("模糊匹配-包含", true, StringUtil.fuzzyMatch("application", "app"));
        assertTest("模糊匹配-忽略大小写", true, StringUtil.fuzzyMatch("Apple", "apple"));
        assertTest("模糊匹配-不匹配", false, StringUtil.fuzzyMatch("banana", "app"));
    }

    private void testStringUtilParseCsv() {
        List<String> fields = StringUtil.parseCsvLine("apple,/ˈæpl/,n.,苹果,This is an apple.");
        assertTest("CSV解析-字段数", 5, fields.size());
        assertTest("CSV解析-第一字段", "apple", fields.get(0));

        List<String> quoted = StringUtil.parseCsvLine("\"hello, world\",test");
        assertTest("CSV解析-引号内逗号", 2, quoted.size());
        assertTest("CSV解析-引号内容", "hello, world", quoted.get(0));
    }

    private void testStringUtilIllegalChars() {
        assertTest("非法字符-包含", true, StringUtil.containsIllegalChars("test<>"));
        assertTest("非法字符-正常", false, StringUtil.containsIllegalChars("hello"));
    }

    // ==================== 异常处理测试 ====================

    private void testInvalidInput() {
        try {
            WordRepository repo = new CoreWordRepository();
            repo.addWord(createTestWord("test<>", "", "n.", "测试"));
            failTest("非法字符输入-应抛异常", "未抛出异常");
        } catch (DictionaryException e) {
            assertTest("非法字符输入-异常码", DictionaryException.ERR_INVALID_INPUT, e.getErrorCode());
        }
    }

    private void testEmptyInput() {
        try {
            WordRepository repo = new CoreWordRepository();
            repo.addWord(null);
            failTest("空值输入-应抛异常", "未抛出异常");
        } catch (DictionaryException e) {
            assertTest("空值输入-异常码", DictionaryException.ERR_INVALID_INPUT, e.getErrorCode());
        }
    }

    // ==================== IO测试 ====================

    private void testImportFileNotExist() {
        try {
            WordRepository repo = new CoreWordRepository();
            FileHandler.importFromCsv("data/nonexistent_file.csv", repo);
            failTest("导入不存在文件-应抛异常", "未抛出异常");
        } catch (DictionaryException e) {
            assertTest("导入不存在文件-异常码", DictionaryException.ERR_FILE_IO, e.getErrorCode());
        }
    }

    private void testImportInvalidFormat() {
        try {
            WordRepository repo = new CoreWordRepository();
            FileHandler.importFromCsv("data/core_words.csv.meta", repo);
            failTest("导入非法格式-应抛异常", "未抛出异常");
        } catch (DictionaryException e) {
            // 文件不存在或格式不支持都算通过
            assertTest("导入非法格式-抛出异常", true, e.getErrorCode() == DictionaryException.ERR_FILE_IO
                    || e.getErrorCode() == DictionaryException.ERR_INVALID_FORMAT);
        }
    }

    private void testExportAndImportRoundTrip() {
        String testFile = "data/test_roundtrip.csv";
        try {
            // 准备数据
            WordRepository exportRepo = new CoreWordRepository();
            Word w1 = createTestWord("roundtrip", "/raʊndtrɪp/", "n.", "往返");
            w1.setQueryCount(5);
            w1.setStudyStatus(2);
            List<String> phrases1 = new ArrayList<String>();
            phrases1.add("round trip ticket");
            phrases1.add("make a round trip");
            w1.setPhrases(phrases1);
            exportRepo.addWord(w1);
            Word w2 = createTestWord("journey", "/ˈdʒɜːrni/", "n.", "旅程");
            w2.setQueryCount(3);
            w2.setStudyStatus(1);
            exportRepo.addWord(w2);

            // 导出
            FileHandler.exportToCsv(exportRepo.getAllWords(), testFile);

            // 导入到新词库
            WordRepository importRepo = new CoreWordRepository();
            int count = FileHandler.importFromCsv(testFile, importRepo);
            assertTest("往返一致性-导入数量", 2, count);
            assertTest("往返一致性-词库大小", 2, importRepo.size());

            // 验证数据完整性
            Word found = importRepo.findByEnglish("roundtrip");
            assertTest("往返一致性-单词存在", true, found != null);
            assertTest("往返一致性-查询次数保留", 5, found.getQueryCount());
            assertTest("往返一致性-学习状态保留", 2, found.getStudyStatus());
            assertTest("往返一致性-释义保留", "往返", found.getMeaningsText());
            assertTest("往返一致性-短语保留", 2, found.getPhrases().size());

        } catch (DictionaryException e) {
            failTest("往返一致性测试", e.getMessage());
        } finally {
            // 清理测试文件
            new File(testFile).delete();
        }
    }

    private void testExportEmptyList() {
        try {
            FileHandler.exportToCsv(new ArrayList<Word>(), "data/test_empty.csv");
            failTest("导出空列表-应抛异常", "未抛出异常");
        } catch (DictionaryException e) {
            assertTest("导出空列表-异常码", DictionaryException.ERR_INVALID_INPUT, e.getErrorCode());
        }
    }

    private void testCsvWithExtendedFields() {
        // 测试CSV扩展字段（phrases, queryCount, studyStatus）的解析
        Word word = createTestWord("extended", "/ɪkˈstendɪd/", "adj.", "扩展的");
        word.setQueryCount(10);
        word.setStudyStatus(1);
        List<String> phrases = new ArrayList<String>();
        phrases.add("extended family");
        word.setPhrases(phrases);
        String csvLine = word.toCsvLine();
        assertTest("CSV扩展字段-包含查询次数", true, csvLine.contains("10"));
        assertTest("CSV扩展字段-包含学习状态", true, csvLine.endsWith("1"));
        assertTest("CSV扩展字段-包含短语", true, csvLine.contains("extended family"));
    }

    // ==================== 测试工具方法 ====================

    private Word createTestWord(String english, String phonetic, String pos, String meanings) {
        List<String> meaningList = StringUtil.splitBySemicolon(meanings);
        List<String> examples = new ArrayList<>();
        examples.add("This is a test example.");
        return new Word(english, phonetic, pos, meaningList, examples, new ArrayList<String>());
    }

    private void assertTest(String testName, Object expected, Object actual) {
        total++;
        boolean pass;
        if (expected == null) {
            pass = (actual == null);
        } else {
            pass = expected.equals(actual);
        }
        if (pass) {
            passed++;
            System.out.println("  ✓ [通过] " + testName);
        } else {
            failed++;
            System.out.println("  ✗ [失败] " + testName + " | 期望: " + expected + " | 实际: " + actual);
        }
    }

    private void failTest(String testName, String reason) {
        total++;
        failed++;
        System.out.println("  ✗ [失败] " + testName + " | 原因: " + reason);
    }
}
