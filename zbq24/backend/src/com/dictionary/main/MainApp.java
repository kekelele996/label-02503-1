package com.dictionary.main;

import com.dictionary.entity.Word;
import com.dictionary.exception.DictionaryException;
import com.dictionary.exception.GlobalExceptionHandler;
import com.dictionary.service.DictionaryManager;
import com.dictionary.service.StudyAssistant;
import com.dictionary.service.WordLibraryManager;
import com.dictionary.util.LogUtil;
import com.dictionary.util.StringUtil;

import java.util.*;

/**
 * 智能英汉双语词典系统 - 主程序入口
 */
public class MainApp {

    private static final Scanner scanner = new Scanner(System.in, "UTF-8");
    private static DictionaryManager dictionaryManager;
    private static WordLibraryManager libraryManager;
    private static StudyAssistant studyAssistant;

    public static void main(String[] args) {
        // 注册全局异常处理器，捕获所有未处理异常
        GlobalExceptionHandler.register();

        try {
            initSystem();
            showWelcome();
            mainLoop();
        } catch (Exception e) {
            System.err.println("[系统异常] " + e.getMessage());
            LogUtil.log("系统异常", e.getClass().getSimpleName(), e.getMessage());
        } finally {
            shutdown();
        }
    }

    private static void initSystem() throws DictionaryException {
        dictionaryManager = new DictionaryManager();
        dictionaryManager.init();
        libraryManager = new WordLibraryManager(dictionaryManager);
        studyAssistant = new StudyAssistant(dictionaryManager);
        studyAssistant.init();
    }

    private static void showWelcome() {
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║     智能英汉双语词典系统 v1.0              ║");
        System.out.println("║     Smart English-Chinese Dictionary      ║");
        System.out.println("╠══════════════════════════════════════════╣");
        System.out.println("║  当前词库: " + padRight(dictionaryManager.getActiveLibraryName(), 28) + "  ║");
        System.out.println("║  词条数量: " + padRight(String.valueOf(dictionaryManager.getActiveRepository().size()), 28) + "  ║");
        System.out.println("╚══════════════════════════════════════════╝");
    }

    private static void mainLoop() {
        while (true) {
            showMainMenu();
            String choice = readInput("请选择功能");
            switch (choice) {
                case "1": handleDictionaryMenu(); break;
                case "2": handleLibraryMenu(); break;
                case "3": handleStudyMenu(); break;
                case "4": handleToolsMenu(); break;
                case "0":
                    return;
                default:
                    System.out.println("[提示] 无效选项，请重新输入。");
            }
        }
    }

    private static void showMainMenu() {
        System.out.println("\n┌──────────── 主菜单 ────────────┐");
        System.out.println("│  1. 词典查询与管理               │");
        System.out.println("│  2. 词库管理                     │");
        System.out.println("│  3. 学习辅助                     │");
        System.out.println("│  4. 工具与设置                   │");
        System.out.println("│  0. 退出系统                     │");
        System.out.println("└────────────────────────────────┘");
    }

    private static void shutdown() {
        System.out.println("\n正在保存数据...");
        dictionaryManager.saveAll();
        System.out.println("数据已保存。感谢使用，再见！");
        LogUtil.log("系统操作", "系统关闭", "成功");
    }

    // ==================== 词典查询与管理菜单 ====================

    private static void handleDictionaryMenu() {
        while (true) {
            System.out.println("\n┌──────── 词典查询与管理 ────────┐");
            System.out.println("│  1. 英文查中文                   │");
            System.out.println("│  2. 中文查英文                   │");
            System.out.println("│  3. 模糊查询/联想                │");
            System.out.println("│  4. 添加词条                     │");
            System.out.println("│  5. 修改词条                     │");
            System.out.println("│  6. 删除词条                     │");
            System.out.println("│  7. 浏览当前词库                 │");
            System.out.println("│  0. 返回主菜单                   │");
            System.out.println("└────────────────────────────────┘");

            String choice = readInput("请选择");
            switch (choice) {
                case "1": searchByEnglish(); break;
                case "2": searchByChinese(); break;
                case "3": fuzzySearch(); break;
                case "4": addWord(); break;
                case "5": updateWord(); break;
                case "6": deleteWord(); break;
                case "7": browseWords(); break;
                case "0": return;
                default: System.out.println("[提示] 无效选项。");
            }
        }
    }

    private static void searchByEnglish() {
        String english = readInput("请输入英文单词");
        if (StringUtil.isBlank(english)) return;
        Word word = dictionaryManager.searchByEnglish(english);
        if (word != null) {
            System.out.println(word);
            // 提供导出选项
            String exportChoice = readInput("是否导出本次查询结果为CSV？(y/n)");
            if ("y".equalsIgnoreCase(exportChoice)) {
                exportSearchResults(Collections.singletonList(word));
            }
        } else {
            System.out.println("[未找到] 词库中没有该单词: " + english);
            // 尝试模糊匹配
            List<Word> suggestions = dictionaryManager.fuzzySearch(english);
            if (!suggestions.isEmpty()) {
                System.out.println("您是否要查找以下单词？");
                for (int i = 0; i < Math.min(5, suggestions.size()); i++) {
                    System.out.println("  " + (i + 1) + ". " + suggestions.get(i).getEnglish()
                            + " - " + suggestions.get(i).getMeaningsText());
                }
            }
        }
    }

    private static void searchByChinese() {
        String chinese = readInput("请输入中文释义");
        if (StringUtil.isBlank(chinese)) return;
        List<Word> results = dictionaryManager.searchByChinese(chinese);
        if (results.isEmpty()) {
            System.out.println("[未找到] 没有匹配的词条。");
        } else {
            System.out.println("找到 " + results.size() + " 个匹配词条:");
            for (Word w : results) {
                System.out.println(w);
            }
            String exportChoice = readInput("是否导出本次查询结果为CSV？(y/n)");
            if ("y".equalsIgnoreCase(exportChoice)) {
                exportSearchResults(results);
            }
        }
    }

    private static void fuzzySearch() {
        String keyword = readInput("请输入关键词（英文前缀或中文关键词）");
        if (StringUtil.isBlank(keyword)) return;
        List<Word> results = dictionaryManager.fuzzySearch(keyword);
        if (results.isEmpty()) {
            System.out.println("[未找到] 没有匹配的词条。");
        } else {
            System.out.println("找到 " + results.size() + " 个匹配词条:");
            for (int i = 0; i < results.size(); i++) {
                Word w = results.get(i);
                System.out.println("  " + (i + 1) + ". " + w.getEnglish()
                        + " [" + w.getPhonetic() + "] " + w.getMeaningsText());
            }
        }
    }

    private static void addWord() {
        try {
            String english = readInput("英文单词");
            if (StringUtil.isBlank(english)) return;

            // 检查是否已存在
            if (dictionaryManager.getActiveRepository().contains(english)) {
                String overwrite = readInput("该单词已存在，是否覆盖释义？(y/n)");
                if (!"y".equalsIgnoreCase(overwrite)) {
                    System.out.println("已取消。");
                    return;
                }
                // 走更新流程
                Word existingWord = dictionaryManager.getActiveRepository().findByEnglish(english);
                fillWordDetails(existingWord);
                dictionaryManager.updateWord(existingWord);
                studyAssistant.recordAdd();
                System.out.println("[成功] 词条已更新。");
                return;
            }

            Word word = new Word();
            word.setEnglish(english);
            fillWordDetails(word);
            dictionaryManager.addWord(word);
            studyAssistant.recordAdd();
            System.out.println("[成功] 词条已添加到 [用户自定义词库]。");
        } catch (DictionaryException e) {
            System.out.println("[错误] " + e.getMessage());
        }
    }

    private static void fillWordDetails(Word word) {
        String phonetic = readInput("音标（可留空）");
        if (StringUtil.isNotBlank(phonetic)) word.setPhonetic(phonetic);

        String pos = readInput("词性（如: n./v./adj.，可留空）");
        if (StringUtil.isNotBlank(pos)) word.setPartOfSpeech(pos);

        String meanings = readInput("中文释义（多个用分号分隔）");
        if (StringUtil.isNotBlank(meanings)) {
            word.setMeanings(StringUtil.splitBySemicolon(meanings));
        }

        String examples = readInput("例句（多个用分号分隔，可留空）");
        if (StringUtil.isNotBlank(examples)) {
            word.setExamples(StringUtil.splitBySemicolon(examples));
        }

        String phrases = readInput("搭配短语（多个用分号分隔，可留空）");
        if (StringUtil.isNotBlank(phrases)) {
            word.setPhrases(StringUtil.splitBySemicolon(phrases));
        }
    }

    private static void updateWord() {
        try {
            String english = readInput("请输入要修改的单词");
            if (StringUtil.isBlank(english)) return;
            Word word = dictionaryManager.getActiveRepository().findByEnglish(english);
            if (word == null) {
                System.out.println("[未找到] 当前词库中没有该单词: " + english);
                return;
            }
            System.out.println("当前词条信息:");
            System.out.println(word);
            System.out.println("请输入新信息（留空则保持不变）:");
            fillWordDetails(word);
            dictionaryManager.updateWord(word);
            System.out.println("[成功] 词条已更新。");
        } catch (DictionaryException e) {
            System.out.println("[错误] " + e.getMessage());
        }
    }

    private static void deleteWord() {
        try {
            String english = readInput("请输入要删除的单词");
            if (StringUtil.isBlank(english)) return;
            String confirm = readInput("确认删除 \"" + english + "\"？(y/n)");
            if (!"y".equalsIgnoreCase(confirm)) {
                System.out.println("已取消。");
                return;
            }
            boolean removed = dictionaryManager.removeWord(english);
            if (removed) {
                System.out.println("[成功] 词条已删除。");
            } else {
                System.out.println("[未找到] 当前词库中没有该单词。");
            }
        } catch (DictionaryException e) {
            System.out.println("[错误] " + e.getMessage());
        }
    }

    private static void browseWords() {
        List<Word> words = dictionaryManager.getActiveRepository().getAllWords();
        if (words.isEmpty()) {
            System.out.println("当前词库为空。");
            return;
        }
        System.out.println("当前词库 [" + dictionaryManager.getActiveLibraryName() + "] 共 " + words.size() + " 条:");
        for (int i = 0; i < words.size(); i++) {
            Word w = words.get(i);
            System.out.println("  " + (i + 1) + ". " + w.getEnglish()
                    + " [" + (w.getPhonetic() != null ? w.getPhonetic() : "") + "] "
                    + w.getPartOfSpeech() + " - " + w.getMeaningsText());
        }
    }

    // ==================== 词库管理菜单 ====================

    private static void handleLibraryMenu() {
        while (true) {
            System.out.println("\n┌──────── 词库管理 ────────────┐");
            System.out.println("│  当前词库: " + padRight(dictionaryManager.getActiveLibraryName(), 18) + "│");
            System.out.println("│  1. 查看所有词库               │");
            System.out.println("│  2. 切换词库                   │");
            System.out.println("│  3. 重命名词库                 │");
            System.out.println("│  4. 清空当前词库               │");
            System.out.println("│  5. 批量导入（CSV/TXT）        │");
            System.out.println("│  6. 导出词库为CSV              │");
            System.out.println("│  7. 备份当前词库               │");
            System.out.println("│  8. 从备份恢复                 │");
            System.out.println("│  9. 查看备份列表               │");
            System.out.println("│  10. 查看词库元数据            │");
            System.out.println("│  0. 返回主菜单                 │");
            System.out.println("└──────────────────────────────┘");

            String choice = readInput("请选择");
            switch (choice) {
                case "1": listLibraries(); break;
                case "2": switchLibrary(); break;
                case "3": renameLibrary(); break;
                case "4": clearLibrary(); break;
                case "5": importWords(); break;
                case "6": exportWords(); break;
                case "7": backupLibrary(); break;
                case "8": restoreLibrary(); break;
                case "9": listBackups(); break;
                case "10": viewLibraryMetadata(); break;
                case "0": return;
                default: System.out.println("[提示] 无效选项。");
            }
        }
    }

    private static void listLibraries() {
        List<String> names = dictionaryManager.getLibraryNames();
        System.out.println("所有词库:");
        for (String name : names) {
            String active = name.equals(dictionaryManager.getActiveLibraryName()) ? " ← 当前" : "";
            int size = dictionaryManager.getLibraries().get(name).size();
            System.out.println("  - " + name + " (" + size + " 条)" + active);
        }
    }

    private static void switchLibrary() {
        listLibraries();
        String name = readInput("请输入要切换的词库名称");
        try {
            dictionaryManager.switchLibrary(name);
            System.out.println("[成功] 已切换到: " + name);
        } catch (DictionaryException e) {
            System.out.println("[错误] " + e.getMessage());
        }
    }

    private static void renameLibrary() {
        listLibraries();
        String oldName = readInput("请输入要重命名的词库名称");
        String newName = readInput("请输入新名称");
        try {
            dictionaryManager.renameLibrary(oldName, newName);
            System.out.println("[成功] 词库已重命名。");
        } catch (DictionaryException e) {
            System.out.println("[错误] " + e.getMessage());
        }
    }

    private static void clearLibrary() {
        String confirm = readInput("确认清空词库 [" + dictionaryManager.getActiveLibraryName() + "]？(y/n)");
        if (!"y".equalsIgnoreCase(confirm)) {
            System.out.println("已取消。");
            return;
        }
        try {
            libraryManager.clearCurrentLibrary();
            System.out.println("[成功] 词库已清空。");
        } catch (DictionaryException e) {
            System.out.println("[错误] " + e.getMessage());
        }
    }

    private static void importWords() {
        String filePath = readInput("请输入CSV/TXT文件路径");
        if (StringUtil.isBlank(filePath)) return;
        try {
            int count = libraryManager.importWords(filePath);
            System.out.println("[成功] 成功导入 " + count + " 条词条。");
        } catch (DictionaryException e) {
            System.out.println("[错误] " + e.getMessage());
        }
    }

    private static void exportWords() {
        String filePath = readInput("请输入导出文件路径（如: data/export/my_words.csv）");
        if (StringUtil.isBlank(filePath)) {
            filePath = "data/export/export_" + com.dictionary.util.DateUtil.fileTimestamp() + ".csv";
            System.out.println("使用默认路径: " + filePath);
        }
        try {
            libraryManager.exportWords(filePath);
            System.out.println("[成功] 词库已导出到: " + filePath);
        } catch (DictionaryException e) {
            System.out.println("[错误] " + e.getMessage());
        }
    }

    private static void backupLibrary() {
        try {
            String path = libraryManager.backupCurrentLibrary();
            System.out.println("[成功] 备份已保存到: " + path);
        } catch (DictionaryException e) {
            System.out.println("[错误] " + e.getMessage());
        }
    }

    private static void restoreLibrary() {
        listBackups();
        String filePath = readInput("请输入备份文件路径（如: data/backup/xxx.csv）");
        if (StringUtil.isBlank(filePath)) return;
        String confirm = readInput("恢复将覆盖当前词库数据，确认？(y/n)");
        if (!"y".equalsIgnoreCase(confirm)) {
            System.out.println("已取消。");
            return;
        }
        try {
            int count = libraryManager.restoreFromBackup(filePath);
            System.out.println("[成功] 已恢复 " + count + " 条词条。");
        } catch (DictionaryException e) {
            System.out.println("[错误] " + e.getMessage());
        }
    }

    private static void listBackups() {
        List<String> backups = libraryManager.listBackups();
        if (backups.isEmpty()) {
            System.out.println("暂无备份文件。");
        } else {
            System.out.println("备份文件列表:");
            for (int i = 0; i < backups.size(); i++) {
                System.out.println("  " + (i + 1) + ". " + backups.get(i));
            }
        }
    }

    // ==================== 学习辅助菜单 ====================

    private static void handleStudyMenu() {
        while (true) {
            System.out.println("\n┌──────── 学习辅助 ────────────┐");
            System.out.println("│  1. 查看单词本                 │");
            System.out.println("│  2. 添加单词到单词本           │");
            System.out.println("│  3. 标记学习状态               │");
            System.out.println("│  4. 生成背诵计划               │");
            System.out.println("│  5. 英译中测试                 │");
            System.out.println("│  6. 中译英测试                 │");
            System.out.println("│  7. 查看错题本                 │");
            System.out.println("│  8. 学习进度统计               │");
            System.out.println("│  0. 返回主菜单                 │");
            System.out.println("└──────────────────────────────┘");

            String choice = readInput("请选择");
            switch (choice) {
                case "1": viewWordbook(); break;
                case "2": addToWordbook(); break;
                case "3": markStudyStatus(); break;
                case "4": generateStudyPlan(); break;
                case "5": testEnglishToChinese(); break;
                case "6": testChineseToEnglish(); break;
                case "7": viewWrongBook(); break;
                case "8": viewStatistics(); break;
                case "0": return;
                default: System.out.println("[提示] 无效选项。");
            }
        }
    }

    private static void viewWordbook() {
        Map<String, List<Word>> grouped = studyAssistant.getWordbookByStatus();
        boolean empty = true;
        for (Map.Entry<String, List<Word>> entry : grouped.entrySet()) {
            List<Word> words = entry.getValue();
            if (!words.isEmpty()) {
                empty = false;
                System.out.println("\n【" + entry.getKey() + "】(" + words.size() + " 个):");
                for (Word w : words) {
                    System.out.println("  - " + w.getEnglish() + " [" + w.getMeaningsText() + "]");
                }
            }
        }
        if (empty) {
            System.out.println("单词本为空。请先查询单词并添加到单词本。");
        }
    }

    private static void addToWordbook() {
        String english = readInput("请输入要加入单词本的单词");
        try {
            studyAssistant.addToWordbook(english);
            System.out.println("[成功] 已添加到单词本。");
        } catch (DictionaryException e) {
            System.out.println("[错误] " + e.getMessage());
        }
    }

    private static void markStudyStatus() {
        String english = readInput("请输入单词");
        System.out.println("学习状态: 0-未背诵  1-背诵中  2-已掌握");
        String statusStr = readInput("请选择状态");
        try {
            int status = Integer.parseInt(statusStr);
            studyAssistant.markStudyStatus(english, status);
            System.out.println("[成功] 学习状态已更新。");
        } catch (NumberFormatException e) {
            System.out.println("[错误] 请输入有效数字。");
        } catch (DictionaryException e) {
            System.out.println("[错误] " + e.getMessage());
        }
    }

    private static void generateStudyPlan() {
        String countStr = readInput("请输入每日背诵数量");
        try {
            int count = Integer.parseInt(countStr);
            List<Word> plan = studyAssistant.generateStudyPlan(count);
            System.out.println("\n今日背诵清单 (" + plan.size() + " 个):");
            for (int i = 0; i < plan.size(); i++) {
                Word w = plan.get(i);
                System.out.println("  " + (i + 1) + ". " + w.getEnglish()
                        + " [" + (w.getPhonetic() != null ? w.getPhonetic() : "") + "] "
                        + w.getMeaningsText());
            }
        } catch (NumberFormatException e) {
            System.out.println("[错误] 请输入有效数字。");
        } catch (DictionaryException e) {
            System.out.println("[错误] " + e.getMessage());
        }
    }

    private static void testEnglishToChinese() {
        List<Word> words = studyAssistant.getWordbookWords();
        if (words.isEmpty()) {
            System.out.println("单词本为空，无法测试。");
            return;
        }
        Collections.shuffle(words);
        int total = Math.min(10, words.size());
        int correct = 0;

        System.out.println("\n═══ 英译中测试 (" + total + " 题) ═══");
        for (int i = 0; i < total; i++) {
            Word w = words.get(i);
            System.out.println("\n第 " + (i + 1) + " 题: " + w.getEnglish()
                    + (w.getPhonetic() != null ? " [" + w.getPhonetic() + "]" : ""));
            String answer = readInput("请输入中文释义");
            boolean isCorrect = studyAssistant.testEnglishToChinese(w, answer);
            if (isCorrect) {
                System.out.println("✓ 正确！");
                correct++;
            } else {
                System.out.println("✗ 错误。正确答案: " + w.getMeaningsText());
            }
        }
        System.out.println("\n测试结束！正确: " + correct + "/" + total
                + " 正确率: " + String.format("%.1f%%", correct * 100.0 / total));
    }

    private static void testChineseToEnglish() {
        List<Word> words = studyAssistant.getWordbookWords();
        if (words.isEmpty()) {
            System.out.println("单词本为空，无法测试。");
            return;
        }
        Collections.shuffle(words);
        int total = Math.min(10, words.size());
        int correct = 0;

        System.out.println("\n═══ 中译英测试 (" + total + " 题) ═══");
        for (int i = 0; i < total; i++) {
            Word w = words.get(i);
            System.out.println("\n第 " + (i + 1) + " 题: " + w.getMeaningsText()
                    + " (" + w.getPartOfSpeech() + ")");
            String answer = readInput("请输入英文单词");
            boolean isCorrect = studyAssistant.testChineseToEnglish(w, answer);
            if (isCorrect) {
                System.out.println("✓ 正确！");
                correct++;
            } else {
                System.out.println("✗ 错误。正确答案: " + w.getEnglish());
            }
        }
        System.out.println("\n测试结束！正确: " + correct + "/" + total
                + " 正确率: " + String.format("%.1f%%", correct * 100.0 / total));
    }

    private static void viewWrongBook() {
        List<Word> wrongWords = studyAssistant.getWrongBookWords();
        if (wrongWords.isEmpty()) {
            System.out.println("错题本为空。");
            return;
        }
        System.out.println("错题本 (" + wrongWords.size() + " 个):");
        for (int i = 0; i < wrongWords.size(); i++) {
            Word w = wrongWords.get(i);
            System.out.println("  " + (i + 1) + ". " + w.getEnglish() + " - " + w.getMeaningsText());
        }
        String clearChoice = readInput("是否清空错题本？(y/n)");
        if ("y".equalsIgnoreCase(clearChoice)) {
            studyAssistant.clearWrongBook();
            System.out.println("[成功] 错题本已清空。");
        }
    }

    private static void viewStatistics() {
        System.out.println(studyAssistant.generateStatisticsReport());
    }

    // ==================== 工具与设置菜单 ====================

    private static void handleToolsMenu() {
        while (true) {
            System.out.println("\n┌──────── 工具与设置 ────────────┐");
            System.out.println("│  1. 按首字母排序（升序）         │");
            System.out.println("│  2. 按首字母排序（降序）         │");
            System.out.println("│  3. 按查询频率排序               │");
            System.out.println("│  4. 查看操作日志                 │");
            System.out.println("│  5. 清空操作日志                 │");
            System.out.println("│  6. 保存所有数据                 │");
            System.out.println("│  0. 返回主菜单                   │");
            System.out.println("└────────────────────────────────┘");

            String choice = readInput("请选择");
            switch (choice) {
                case "1": showSorted(dictionaryManager.sortByAlphabetAsc(), "首字母升序"); break;
                case "2": showSorted(dictionaryManager.sortByAlphabetDesc(), "首字母降序"); break;
                case "3": showSorted(dictionaryManager.sortByQueryCount(), "查询频率"); break;
                case "4": viewLogs(); break;
                case "5": clearLogs(); break;
                case "6": saveAll(); break;
                case "0": return;
                default: System.out.println("[提示] 无效选项。");
            }
        }
    }

    private static void showSorted(List<Word> words, String sortType) {
        if (words.isEmpty()) {
            System.out.println("当前词库为空。");
            return;
        }
        System.out.println("排序方式: " + sortType + " (共 " + words.size() + " 条):");
        for (int i = 0; i < words.size(); i++) {
            Word w = words.get(i);
            System.out.println("  " + (i + 1) + ". " + w.getEnglish()
                    + " - " + w.getMeaningsText()
                    + " (查询: " + w.getQueryCount() + "次)");
        }
    }

    private static void viewLogs() {
        System.out.println("\n═══ 操作日志 ═══");
        System.out.println(LogUtil.readAll());
    }

    private static void clearLogs() {
        String confirm = readInput("确认清空操作日志？(y/n)");
        if ("y".equalsIgnoreCase(confirm)) {
            LogUtil.clear();
            System.out.println("[成功] 日志已清空。");
        }
    }

    private static void saveAll() {
        dictionaryManager.saveAll();
        System.out.println("[成功] 所有数据已保存。");
    }

    // ==================== 工具方法 ====================

    private static String readInput(String prompt) {
        System.out.print(prompt + ": ");
        String input = scanner.nextLine();
        return input != null ? input.trim() : "";
    }

    private static void exportSearchResults(List<Word> results) {
        String filePath = "data/export/search_" + com.dictionary.util.DateUtil.fileTimestamp() + ".csv";
        try {
            libraryManager.exportSearchResult(results, filePath);
            System.out.println("[成功] 查询结果已导出到: " + filePath);
        } catch (DictionaryException e) {
            System.out.println("[错误] " + e.getMessage());
        }
    }

    private static void viewLibraryMetadata() {
        System.out.println("\n词库元数据:");
        for (String name : dictionaryManager.getLibraryNames()) {
            System.out.println("--- " + name + " ---");
            System.out.println(com.dictionary.util.FileHandler.readMetadata(
                    dictionaryManager.getLibraries().get(name)));
        }
    }

    private static String padRight(String str, int length) {
        if (str == null) str = "";
        StringBuilder sb = new StringBuilder(str);
        while (sb.length() < length) {
            sb.append(" ");
        }
        return sb.toString();
    }
}
