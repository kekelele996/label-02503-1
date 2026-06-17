package com.dictionary.entity;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 词条实体类
 * 封装单词的所有属性信息
 */
public class Word implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 英文单词 */
    private String english;

    /** 音标 */
    private String phonetic;

    /** 词性（名词/动词/形容词等） */
    private String partOfSpeech;

    /** 中文释义列表（支持多释义） */
    private List<String> meanings;

    /** 典型例句列表 */
    private List<String> examples;

    /** 搭配短语列表 */
    private List<String> phrases;

    /** 查询频率 */
    private int queryCount;

    /** 学习状态: 0-未背诵 1-背诵中 2-已掌握 */
    private int studyStatus;

    public Word() {
        this.meanings = new ArrayList<>();
        this.examples = new ArrayList<>();
        this.phrases = new ArrayList<>();
        this.queryCount = 0;
        this.studyStatus = 0;
    }

    public Word(String english, String phonetic, String partOfSpeech,
                List<String> meanings, List<String> examples, List<String> phrases) {
        this.english = english;
        this.phonetic = phonetic;
        this.partOfSpeech = partOfSpeech;
        this.meanings = meanings != null ? meanings : new ArrayList<>();
        this.examples = examples != null ? examples : new ArrayList<>();
        this.phrases = phrases != null ? phrases : new ArrayList<>();
        this.queryCount = 0;
        this.studyStatus = 0;
    }

    public String getEnglish() {
        return english;
    }

    public void setEnglish(String english) {
        this.english = english;
    }

    public String getPhonetic() {
        return phonetic;
    }

    public void setPhonetic(String phonetic) {
        this.phonetic = phonetic;
    }

    public String getPartOfSpeech() {
        return partOfSpeech;
    }

    public void setPartOfSpeech(String partOfSpeech) {
        this.partOfSpeech = partOfSpeech;
    }

    public List<String> getMeanings() {
        return meanings;
    }

    public void setMeanings(List<String> meanings) {
        this.meanings = meanings;
    }

    public List<String> getExamples() {
        return examples;
    }

    public void setExamples(List<String> examples) {
        this.examples = examples;
    }

    public List<String> getPhrases() {
        return phrases;
    }

    public void setPhrases(List<String> phrases) {
        this.phrases = phrases;
    }

    public int getQueryCount() {
        return queryCount;
    }

    public void setQueryCount(int queryCount) {
        this.queryCount = queryCount;
    }

    public void incrementQueryCount() {
        this.queryCount++;
    }

    public int getStudyStatus() {
        return studyStatus;
    }

    public void setStudyStatus(int studyStatus) {
        this.studyStatus = studyStatus;
    }

    /**
     * 获取学习状态的中文描述
     */
    public String getStudyStatusText() {
        switch (studyStatus) {
            case 0: return "未背诵";
            case 1: return "背诵中";
            case 2: return "已掌握";
            default: return "未知";
        }
    }

    /**
     * 获取中文释义的拼接字符串
     */
    public String getMeaningsText() {
        if (meanings == null || meanings.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < meanings.size(); i++) {
            if (i > 0) sb.append("; ");
            sb.append(meanings.get(i));
        }
        return sb.toString();
    }

    /**
     * 转为CSV行格式（扩展格式）
     * 格式: 英文,音标,词性,中文释义(分号分隔),例句(分号分隔),搭配短语(分号分隔),查询次数,学习状态
     */
    public String toCsvLine() {
        StringBuilder sb = new StringBuilder();
        sb.append(escapeCsv(english)).append(",");
        sb.append(escapeCsv(phonetic)).append(",");
        sb.append(escapeCsv(partOfSpeech)).append(",");
        sb.append(escapeCsv(getMeaningsText())).append(",");
        sb.append(escapeCsv(joinList(examples))).append(",");
        sb.append(escapeCsv(joinList(phrases))).append(",");
        sb.append(queryCount).append(",");
        sb.append(studyStatus);
        return sb.toString();
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private String joinList(List<String> list) {
        if (list == null || list.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append("; ");
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        sb.append("  单词: ").append(english).append("\n");
        sb.append("  音标: ").append(phonetic != null ? phonetic : "无").append("\n");
        sb.append("  词性: ").append(partOfSpeech != null ? partOfSpeech : "无").append("\n");
        sb.append("  释义: ").append(getMeaningsText()).append("\n");
        if (examples != null && !examples.isEmpty()) {
            sb.append("  例句:\n");
            for (String ex : examples) {
                sb.append("    - ").append(ex).append("\n");
            }
        }
        if (phrases != null && !phrases.isEmpty()) {
            sb.append("  短语:\n");
            for (String ph : phrases) {
                sb.append("    - ").append(ph).append("\n");
            }
        }
        sb.append("  查询次数: ").append(queryCount).append("\n");
        sb.append("  学习状态: ").append(getStudyStatusText()).append("\n");
        sb.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        return sb.toString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Word word = (Word) obj;
        return english != null && english.equalsIgnoreCase(word.english);
    }

    @Override
    public int hashCode() {
        return english != null ? english.toLowerCase().hashCode() : 0;
    }
}
