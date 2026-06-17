package com.dictionary.repository;

import com.dictionary.entity.Word;
import com.dictionary.exception.DictionaryException;

import java.util.List;

/**
 * 词库操作接口
 * 定义统一的词条操作方法，不同词库实现类实现此接口
 */
public interface WordRepository {

    /**
     * 获取词库名称
     */
    String getLibraryName();

    /**
     * 设置词库名称
     */
    void setLibraryName(String name);

    /**
     * 添加词条
     */
    void addWord(Word word) throws DictionaryException;

    /**
     * 删除词条（按英文单词）
     */
    boolean removeWord(String english) throws DictionaryException;

    /**
     * 更新词条
     */
    boolean updateWord(Word word) throws DictionaryException;

    /**
     * 按英文精准查询
     */
    Word findByEnglish(String english);

    /**
     * 按中文释义精准查询
     */
    List<Word> findByChinese(String chinese);

    /**
     * 模糊查询（前缀匹配 + 包含匹配）
     */
    List<Word> fuzzySearch(String keyword);

    /**
     * 获取所有词条
     */
    List<Word> getAllWords();

    /**
     * 获取词条数量
     */
    int size();

    /**
     * 清空词库
     */
    void clear();

    /**
     * 判断词条是否存在
     */
    boolean contains(String english);

    /**
     * 获取词库文件路径
     */
    String getFilePath();
}
