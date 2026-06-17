package com.dictionary.util;

import com.dictionary.entity.Word;
import com.dictionary.exception.DictionaryException;
import com.dictionary.repository.WordRepository;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 文件IO工具类
 * 处理词库的导入导出、备份恢复
 */
public class FileHandler {

    private static final String BACKUP_DIR = "data/backup";
    private static final String EXPORT_DIR = "data/export";
    private static final String CSV_HEADER = "英文,音标,词性,中文释义,例句,搭配短语,查询次数,学习状态";
    private static final String META_FILE_SUFFIX = ".meta";

    private FileHandler() {}

    /**
     * 从CSV文件批量导入词条到指定词库
     * 格式: 英文,音标,词性,中文释义(分号分隔多释义),例句(分号分隔)
     * @return 成功导入的数量
     */
    public static int importFromCsv(String filePath, WordRepository repository) throws DictionaryException {
        File file = new File(filePath);
        if (!file.exists()) {
            throw new DictionaryException("文件不存在: " + filePath, DictionaryException.ERR_FILE_IO);
        }
        if (!filePath.toLowerCase().endsWith(".csv") && !filePath.toLowerCase().endsWith(".txt")) {
            throw new DictionaryException("不支持的文件格式，仅支持CSV/TXT: " + filePath,
                    DictionaryException.ERR_INVALID_FORMAT);
        }

        int successCount = 0;
        int failCount = 0;
        int lineNum = 0;
        BufferedReader reader = null;

        try {
            reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                lineNum++;
                line = line.trim();
                // 跳过空行和表头
                if (line.isEmpty() || (lineNum == 1 && isHeaderLine(line))) {
                    continue;
                }

                try {
                    Word word = parseCsvLineToWord(line, lineNum);
                    if (word != null) {
                        if (repository.contains(word.getEnglish())) {
                            // 已存在则跳过
                            failCount++;
                            continue;
                        }
                        repository.addWord(word);
                        successCount++;
                    }
                } catch (DictionaryException e) {
                    failCount++;
                } catch (Exception e) {
                    failCount++;
                }
            }
        } catch (IOException e) {
            throw new DictionaryException("读取文件失败: " + e.getMessage(),
                    DictionaryException.ERR_FILE_IO, e);
        } finally {
            closeQuietly(reader);
        }

        LogUtil.log("导入词库", "文件: " + filePath + " 成功: " + successCount + " 失败: " + failCount, "完成");
        return successCount;
    }

    /**
     * 将词条列表导出为CSV文件
     */
    public static void exportToCsv(List<Word> words, String filePath) throws DictionaryException {
        if (words == null || words.isEmpty()) {
            throw new DictionaryException("没有可导出的词条", DictionaryException.ERR_INVALID_INPUT);
        }
        ensureDir(filePath);
        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new OutputStreamWriter(
                    new FileOutputStream(filePath), "UTF-8"));
            writer.write(CSV_HEADER);
            writer.newLine();
            for (Word word : words) {
                writer.write(word.toCsvLine());
                writer.newLine();
            }
        } catch (IOException e) {
            throw new DictionaryException("导出文件失败: " + e.getMessage(),
                    DictionaryException.ERR_FILE_IO, e);
        } finally {
            closeQuietly(writer);
        }
        LogUtil.log("导出词库", "文件: " + filePath + " 共 " + words.size() + " 条", "成功");
    }

    /**
     * 将词库保存到其对应的文件
     */
    public static void saveRepository(WordRepository repository) throws DictionaryException {
        List<Word> words = repository.getAllWords();
        if (words.isEmpty()) {
            // 词库为空时写入仅含表头的文件，避免exportToCsv抛异常
            ensureDir(repository.getFilePath());
            BufferedWriter writer = null;
            try {
                writer = new BufferedWriter(new OutputStreamWriter(
                        new FileOutputStream(repository.getFilePath()), "UTF-8"));
                writer.write(CSV_HEADER);
                writer.newLine();
            } catch (IOException e) {
                throw new DictionaryException("保存空词库失败: " + e.getMessage(),
                        DictionaryException.ERR_FILE_IO, e);
            } finally {
                closeQuietly(writer);
            }
            return;
        }
        exportToCsv(words, repository.getFilePath());
    }

    /**
     * 从文件加载词条到词库
     */
    public static int loadRepository(WordRepository repository) throws DictionaryException {
        File file = new File(repository.getFilePath());
        if (!file.exists()) {
            return 0;
        }
        return importFromCsv(repository.getFilePath(), repository);
    }

    /**
     * 备份词库文件
     * @return 备份文件路径
     */
    public static String backup(WordRepository repository) throws DictionaryException {
        ensureDirExists(BACKUP_DIR);
        String backupFileName = BACKUP_DIR + "/" + sanitizeFileName(repository.getLibraryName())
                + "_" + DateUtil.fileTimestamp() + ".csv";

        List<Word> words = repository.getAllWords();
        if (words.isEmpty()) {
            throw new DictionaryException("词库为空，无需备份", DictionaryException.ERR_INVALID_INPUT);
        }

        // 使用字节流复制实现备份
        exportToCsv(words, backupFileName);
        LogUtil.log("备份词库", "[" + repository.getLibraryName() + "] -> " + backupFileName, "成功");
        return backupFileName;
    }

    /**
     * 从备份文件恢复词库
     */
    public static int restore(String backupFilePath, WordRepository repository) throws DictionaryException {
        File file = new File(backupFilePath);
        if (!file.exists()) {
            throw new DictionaryException("备份文件不存在: " + backupFilePath,
                    DictionaryException.ERR_FILE_IO);
        }
        repository.clear();
        int count = importFromCsv(backupFilePath, repository);
        LogUtil.log("恢复词库", "[" + repository.getLibraryName() + "] <- " + backupFilePath + " 共 " + count + " 条", "成功");
        return count;
    }

    /**
     * 列出所有备份文件
     */
    public static List<String> listBackups() {
        List<String> backups = new ArrayList<>();
        File dir = new File(BACKUP_DIR);
        if (!dir.exists() || !dir.isDirectory()) {
            return backups;
        }
        File[] files = dir.listFiles(new FilenameFilter() {
            @Override
            public boolean accept(File dir, String name) {
                return name.endsWith(".csv");
            }
        });
        if (files != null) {
            for (File f : files) {
                backups.add(f.getName() + " (" + formatFileSize(f.length()) + ", " + DateUtil.format(new java.util.Date(f.lastModified()), "yyyy-MM-dd HH:mm:ss") + ")");
            }
        }
        return backups;
    }

    /**
     * 解析CSV行为Word对象（支持扩展格式：含queryCount和studyStatus）
     */
    private static Word parseCsvLineToWord(String line, int lineNum) throws DictionaryException {
        List<String> fields = StringUtil.parseCsvLine(line);
        if (fields.size() < 4) {
            throw new DictionaryException("第 " + lineNum + " 行格式不正确，至少需要4个字段（英文,音标,词性,中文释义）",
                    DictionaryException.ERR_INVALID_FORMAT);
        }

        String english = StringUtil.safeTrim(fields.get(0));
        String phonetic = StringUtil.safeTrim(fields.get(1));
        String partOfSpeech = StringUtil.safeTrim(fields.get(2));
        String meaningsStr = StringUtil.safeTrim(fields.get(3));
        String examplesStr = fields.size() > 4 ? StringUtil.safeTrim(fields.get(4)) : "";
        String phrasesStr = fields.size() > 5 ? StringUtil.safeTrim(fields.get(5)) : "";

        if (StringUtil.isBlank(english)) {
            throw new DictionaryException("第 " + lineNum + " 行英文单词为空",
                    DictionaryException.ERR_INVALID_FORMAT);
        }
        if (StringUtil.isBlank(meaningsStr)) {
            throw new DictionaryException("第 " + lineNum + " 行中文释义为空",
                    DictionaryException.ERR_INVALID_FORMAT);
        }

        List<String> meanings = StringUtil.splitBySemicolon(meaningsStr);
        List<String> examples = StringUtil.splitBySemicolon(examplesStr);
        List<String> phrases = StringUtil.splitBySemicolon(phrasesStr);

        Word word = new Word(english, phonetic, partOfSpeech, meanings, examples, phrases);

        // 解析扩展字段：查询次数和学习状态
        if (fields.size() > 6) {
            try {
                word.setQueryCount(Integer.parseInt(StringUtil.safeTrim(fields.get(6))));
            } catch (NumberFormatException ignored) {}
        }
        if (fields.size() > 7) {
            try {
                word.setStudyStatus(Integer.parseInt(StringUtil.safeTrim(fields.get(7))));
            } catch (NumberFormatException ignored) {}
        }

        return word;
    }

    private static boolean isHeaderLine(String line) {
        String lower = line.toLowerCase();
        return lower.contains("英文") || lower.contains("english") || lower.contains("单词");
    }

    private static String sanitizeFileName(String name) {
        if (name == null) return "unknown";
        return name.replaceAll("[^a-zA-Z0-9\\u4e00-\\u9fa5_\\-]", "_");
    }

    private static String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + "B";
        if (bytes < 1024 * 1024) return String.format("%.1fKB", bytes / 1024.0);
        return String.format("%.1fMB", bytes / (1024.0 * 1024));
    }

    /**
     * 保存词库元数据（最近修改时间、版本号、词条数量）
     */
    public static void saveMetadata(WordRepository repository) {
        String metaPath = repository.getFilePath() + META_FILE_SUFFIX;
        ensureDir(metaPath);
        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new OutputStreamWriter(
                    new FileOutputStream(metaPath), "UTF-8"));
            writer.write("词库名称: " + repository.getLibraryName());
            writer.newLine();
            writer.write("最近修改时间: " + DateUtil.now());
            writer.newLine();
            writer.write("词条数量: " + repository.size());
            writer.newLine();
            writer.write("文件路径: " + repository.getFilePath());
            writer.newLine();
        } catch (IOException e) {
            System.err.println("[元数据保存失败] " + e.getMessage());
        } finally {
            closeQuietly(writer);
        }
    }

    /**
     * 读取词库元数据
     */
    public static String readMetadata(WordRepository repository) {
        String metaPath = repository.getFilePath() + META_FILE_SUFFIX;
        File file = new File(metaPath);
        if (!file.exists()) {
            return "暂无元数据记录。";
        }
        StringBuilder sb = new StringBuilder();
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(
                    new FileInputStream(file), "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
        } catch (IOException e) {
            sb.append("[元数据读取失败] ").append(e.getMessage());
        } finally {
            closeQuietly(reader);
        }
        return sb.toString();
    }

    private static void ensureDir(String filePath) {
        File file = new File(filePath);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
    }

    private static void ensureDirExists(String dirPath) {
        File dir = new File(dirPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    private static void closeQuietly(Closeable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (IOException ignored) {}
        }
    }
}
