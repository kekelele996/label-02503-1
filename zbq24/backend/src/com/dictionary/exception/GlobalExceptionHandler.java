package com.dictionary.exception;

import com.dictionary.util.LogUtil;

/**
 * 全局异常处理器
 * 捕获所有未处理的异常，记录日志并给出友好提示
 * 通过 Thread.setDefaultUncaughtExceptionHandler 注册
 */
public class GlobalExceptionHandler implements Thread.UncaughtExceptionHandler {

    @Override
    public void uncaughtException(Thread t, Throwable e) {
        String threadName = t.getName();

        if (e instanceof DictionaryException) {
            DictionaryException de = (DictionaryException) e;
            System.err.println("[业务异常] " + de.getMessage() + " (错误码: " + de.getErrorCode() + ")");
            LogUtil.log("全局异常捕获", "业务异常 [线程: " + threadName + "]", de.getMessage());
        } else if (e instanceof OutOfMemoryError) {
            System.err.println("[严重错误] 内存不足，请检查数据量或增加JVM内存。");
            LogUtil.log("全局异常捕获", "内存溢出 [线程: " + threadName + "]", e.getMessage());
        } else if (e instanceof StackOverflowError) {
            System.err.println("[严重错误] 栈溢出，可能存在无限递归。");
            LogUtil.log("全局异常捕获", "栈溢出 [线程: " + threadName + "]", e.getMessage());
        } else {
            System.err.println("[系统异常] 发生未预期的错误: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            System.err.println("请查看日志文件获取详细信息。");
            LogUtil.log("全局异常捕获",
                    e.getClass().getName() + " [线程: " + threadName + "]",
                    e.getMessage() != null ? e.getMessage() : "无详细信息");

            // 记录堆栈到日志
            StringBuilder stack = new StringBuilder();
            for (StackTraceElement element : e.getStackTrace()) {
                stack.append("    at ").append(element.toString()).append("\n");
            }
            LogUtil.log("异常堆栈", threadName, stack.toString());
        }
    }

    /**
     * 注册全局异常处理器
     */
    public static void register() {
        Thread.setDefaultUncaughtExceptionHandler(new GlobalExceptionHandler());
    }
}
