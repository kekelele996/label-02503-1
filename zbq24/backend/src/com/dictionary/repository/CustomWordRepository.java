package com.dictionary.repository;

import com.dictionary.entity.Word;
import com.dictionary.exception.DictionaryException;
import com.dictionary.util.LogUtil;
import com.dictionary.util.StringUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * 用户自定义词库实现
 * 用户手动添加的词条自动存入此词库
 */
public class CustomWordRepository implements WordRepository {

    private String libraryName;
    private final List<Word> words;
    private final String filePath;

    public CustomWordRepository() {
        this.libraryName = "用户自定义词库";
        this.words = new ArrayList<>();
        this.filePath = "data/custom_words.csv";
    }

    public CustomWordRepository(String libraryName, String filePath) {
        this.libraryName = libraryName;
        this.words = new ArrayList<>();
        this.filePath = filePath;
    }

    @Override
    public String getLibraryName() {
        return libraryName;
    }

    @Override
    public void setLibraryName(String name) {
        this.libraryName = name;
    }

    @Override
    public void addWord(Word word) throws DictionaryException {
        if (word == null || StringUtil.isBlank(word.getEnglish())) {
            throw new DictionaryException("词条不能为空", DictionaryException.ERR_INVALID_INPUT);
        }
        if (StringUtil.containsIllegalChars(word.getEnglish())) {
            throw new DictionaryException("单词包含非法字符: " + word.getEnglish(),
                    DictionaryException.ERR_INVALID_INPUT);
        }
        if (contains(word.getEnglish())) {
            throw new DictionaryException("该单词已存在: " + word.getEnglish(),
                    DictionaryException.ERR_WORD_EXISTS);
        }
        words.add(word);
        LogUtil.log("添加词条", "[" + libraryName + "] " + word.getEnglish(), "成功");
    }

    @Override
    public boolean removeWord(String english) throws DictionaryException {
        if (StringUtil.isBlank(english)) {
            throw new DictionaryException("单词不能为空", DictionaryException.ERR_INVALID_INPUT);
        }
        for (int i = 0; i < words.size(); i++) {
            if (words.get(i).getEnglish().equalsIgnoreCase(english)) {
                words.remove(i);
                LogUtil.log("删除词条", "[" + libraryName + "] " + english, "成功");
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean updateWord(Word word) throws DictionaryException {
        if (word == null || StringUtil.isBlank(word.getEnglish())) {
            throw new DictionaryException("词条不能为空", DictionaryException.ERR_INVALID_INPUT);
        }
        for (int i = 0; i < words.size(); i++) {
            if (words.get(i).getEnglish().equalsIgnoreCase(word.getEnglish())) {
                word.setQueryCount(words.get(i).getQueryCount());
                word.setStudyStatus(words.get(i).getStudyStatus());
                words.set(i, word);
                LogUtil.log("修改词条", "[" + libraryName + "] " + word.getEnglish(), "成功");
                return true;
            }
        }
        return false;
    }

    @Override
    public Word findByEnglish(String english) {
        if (StringUtil.isBlank(english)) return null;
        for (Word word : words) {
            if (word.getEnglish().equalsIgnoreCase(english)) {
                return word;
            }
        }
        return null;
    }

    @Override
    public List<Word> findByChinese(String chinese) {
        List<Word> result = new ArrayList<>();
        if (StringUtil.isBlank(chinese)) return result;
        for (Word word : words) {
            for (String meaning : word.getMeanings()) {
                if (meaning.contains(chinese)) {
                    result.add(word);
                    break;
                }
            }
        }
        return result;
    }

    @Override
    public List<Word> fuzzySearch(String keyword) {
        List<Word> result = new ArrayList<>();
        if (StringUtil.isBlank(keyword)) return result;
        for (Word word : words) {
            if (StringUtil.prefixMatch(word.getEnglish(), keyword)) {
                result.add(word);
            }
        }
        for (Word word : words) {
            if (!result.contains(word)) {
                for (String meaning : word.getMeanings()) {
                    if (StringUtil.fuzzyMatch(meaning, keyword)) {
                        result.add(word);
                        break;
                    }
                }
            }
        }
        return result;
    }

    @Override
    public List<Word> getAllWords() {
        return new ArrayList<>(words);
    }

    @Override
    public int size() {
        return words.size();
    }

    @Override
    public void clear() {
        int count = words.size();
        words.clear();
        LogUtil.log("清空词库", "[" + libraryName + "] 共清除 " + count + " 条", "成功");
    }

    @Override
    public boolean contains(String english) {
        if (StringUtil.isBlank(english)) return false;
        for (Word word : words) {
            if (word.getEnglish().equalsIgnoreCase(english)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String getFilePath() {
        return filePath;
    }
}
