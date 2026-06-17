package com.dictionary.util;

import java.io.*;

/**
 * 操作日志工具类
 * 记录关键操作（增删改、导入导出、测试结果等）
 * 日志格式: 时间 | 操作 | 内容 | 结果
 */
public class LogUtil {

    private static final String LOG_DIR = "data/logs";
    private static final String LOG_FILE = LOG_DIR + "/operation.log";

    private LogUtil() {}

    /**
     * 记录操作日志
     * @param operation 操作类型（如：添加词条、删除词条、导入词库等）
     * @param content   操作内容
     * @param result    操作结果（成功/失败/具体信息）
     */
    public static void log(String operation, String content, String result) {
        ensureLogDir();
        String logLine = DateUtil.now() + " | " + operation + " | " + content + " | " + result;
        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new OutputStreamWriter(
                    new FileOutputStream(LOG_FILE, true), "UTF-8"));
            writer.write(logLine);
            writer.newLine();
        } catch (IOException e) {
            System.err.println("[日志写入失败] " + e.getMessage());
        } finally {
            closeQuietly(writer);
        }
    }

    /**
     * 读取所有日志内容
     */
    public static String readAll() {
        File file = new File(LOG_FILE);
        if (!file.exists()) {
            return "暂无操作日志。";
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
            sb.append("[日志读取失败] ").append(e.getMessage());
        } finally {
            closeQuietly(reader);
        }
        return sb.toString();
    }

    /**
     * 清空日志文件
     */
    public static void clear() {
        File file = new File(LOG_FILE);
        if (file.exists()) {
            BufferedWriter writer = null;
            try {
                writer = new BufferedWriter(new OutputStreamWriter(
                        new FileOutputStream(file, false), "UTF-8"));
                writer.write("");
            } catch (IOException e) {
                System.err.println("[日志清空失败] " + e.getMessage());
            } finally {
                closeQuietly(writer);
            }
        }
        log("系统操作", "清空日志", "成功");
    }

    private static void ensureLogDir() {
        File dir = new File(LOG_DIR);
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
