# 智能英汉双语词典系统

Smart English-Chinese Dictionary System

工程名：zbq24（按实训要求命名：姓名拼音首字母 + 学号末两位）

## How to Run

### 方式一：Docker 运行（推荐）

```bash
# 进入工程目录
cd zbq24

# 构建并启动交互模式（首次运行自动构建镜像）
docker-compose run --name smart-dictionary dictionary

# 代码修改后重新构建并启动
docker-compose run --name smart-dictionary --build dictionary

# 仅运行单元测试（非交互）
docker-compose run --rm --entrypoint "java -cp /app/classes -Dfile.encoding=UTF-8 com.dictionary.test.DictionaryTest" dictionary
```

注意：请使用 `docker-compose run` 而非 `docker-compose up`，后者不会转发键盘输入，无法与菜单交互。

容器内产生的文件（导出、备份、日志等）可通过 `docker cp` 命令拷贝到宿主机（退出程序后执行）：

```bash
# 拷贝导出文件到宿主机
docker cp smart-dictionary:/app/data/export ./backend/data/export
# 拷贝备份文件
docker cp smart-dictionary:/app/data/backup ./backend/data/backup
# 拷贝日志文件
docker cp smart-dictionary:/app/data/logs ./backend/data/logs

# 拷贝完成后删除容器（下次运行前必须删除，否则容器名冲突）
docker rm smart-dictionary
```

### 方式二：直接编译运行

Linux / macOS：

```bash
cd zbq24/backend
mkdir -p classes
javac -encoding UTF-8 -d classes -sourcepath src src/com/dictionary/main/MainApp.java
javac -encoding UTF-8 -d classes -sourcepath src src/com/dictionary/test/DictionaryTest.java
java -cp classes -Dfile.encoding=UTF-8 com.dictionary.main.MainApp
# 运行单元测试
java -cp classes -Dfile.encoding=UTF-8 com.dictionary.test.DictionaryTest
```

Windows（CMD）：

```cmd
cd zbq24\backend
if not exist classes mkdir classes
javac -encoding UTF-8 -d classes -sourcepath src src\com\dictionary\main\MainApp.java
javac -encoding UTF-8 -d classes -sourcepath src src\com\dictionary\test\DictionaryTest.java
java -cp classes -Dfile.encoding=UTF-8 com.dictionary.main.MainApp
:: 运行单元测试
java -cp classes -Dfile.encoding=UTF-8 com.dictionary.test.DictionaryTest
```

## Services

| 服务名 | 说明 | 端口 | 备注 |
|--------|------|------|------|
| dictionary | 智能英汉双语词典主程序 | 无（控制台应用） | 通过 docker-compose 启动，stdin 交互 |

本项目为纯后端控制台应用，无 HTTP 服务端口，通过标准输入输出进行交互。

## 测试账号

本项目为本地控制台应用，无需登录账号。启动后直接通过菜单操作即可使用全部功能。

## 题目内容

推荐项目：智能英汉双语词典系统 
一、项目核心适配性 
本项目以 “实用工具 + 多场景功能扩展” 为核心，完全符合实训要求：基于 Java 开发，突破传统词典 “单纯查询” 的单一功能，整合词库管理、学习辅助、数据统计等复合功能，未涉及教材示例或常见简单程序；全面覆盖面向对象编程、集合框架、IO 流、异常处理等核心技术，模块拆分清晰，难度梯度合理，单人 26 课时可独立完成完整开发流程，提交资料可满足 “设计文档 + 源代码 + 测试用例 + 实训报告” 的全要求。 
二、项目核心功能（复合化设计，避免单一） 
（一）基础词典功能模块 
词条管理（核心）： 
词条属性：包含英文单词、音标、词性（名词 / 动词 / 形容词等）、中文释义（支持多释义）、典型例句（1-2 句）、搭配短语； 
增删改查：支持手动添加自定义词条、删除冗余词条、修改错误释义 / 例句，支持按 “英文单词”“中文释义” 双向精准查询（如输入 “apple” 查中文，或输入 “苹果” 查英文）。 
模糊查询与联想：输入单词前缀 / 中文关键词时，显示匹配的候选词条（如输入 “app”，联想 “apple”“application”“apply”），提升查询效率，锻炼集合遍历与字符串匹配能力。 
（二）词库管理模块 
多词库切换：内置 “基础核心词库”（默认加载，含 2000 常用词）和 “用户自定义词库”（用户添加的词条自动存入），支持词库切换、重命名、清空等操作。 
批量导入导出： 
导入：支持从 CSV/TXT 文件批量导入词条（按 “英文，音标，词性，中文释义，例句” 格式解析），自动校验格式合法性，跳过无效数据； 
导出：支持将指定词库（或查询结果）导出为 CSV 文件（可自定义保存路径），便于备份或打印学习。 
词库备份与恢复：自动记录词库修改时间，支持手动备份词库文件，可通过备份文件恢复历史版本，避免误操作导致数据丢失，充分锻炼文件 IO 流的读写与异常处理能力。 
（三）学习辅助模块 
单词本功能：支持将查询过的重点单词加入 “单词本”，单词本内可标记学习状态（未背诵 / 背诵中 / 已掌握），按状态分类展示。 
背诵计划与测试： 
计划制定：用户可设置每日背诵数量（如 10 个），系统从单词本中随机抽取未掌握单词生成背诵清单； 
自测功能：支持 “英译中”“中译英” 两种测试模式，用户答题后即时判断对错，显示正确答案与解析，自动记录错题并加入 “错题本”。 
学习进度统计：按周 / 月统计用户的查询次数、新增词条数、背诵完成率、测试正确率，生成简易统计报表（文字版），锻炼集合统计与数据处理能力。 
（四）附加实用模块 
词条排序：支持按 “单词首字母（升序 / 降序）”“查询频率” 排序词条，学习时可按顺序梳理，查询时可快速定位高频词。 
异常处理与数据校验：对空值输入、文件格式错误、词条重复添加、非法字符输入等场景进行捕获与提示（如 “该单词已存在，是否覆盖释义？”），确保程序健壮性。 
操作日志记录：自动记录关键操作（如添加 / 删除词条、导入导出文件、测试结果），日志包含操作时间、操作内容、结果状态，存储在本地日志文件中，支持查看与清空。 
三、技术栈选型（精准匹配实训要求） 
核心技术： 
面向对象编程：设计 Word （词条实体类，封装词条属性与 get/set 方法）、 DictionaryManager （核心业务类，实现词条增删改查 / 词库管理）、 FileHandler （IO 工具类，处理文件导入导出 / 备份）、 StudyAssistant （学习辅助类，实现单词本 / 测试 / 统计），通过接口（如 WordRepository ）定义统一方法，不同词库实现类（ CoreWordRepository / CustomWordRepository ）实现接口，体现封装、继承与多态。 
集合框架：使用 ArrayList<Word> 存储词条列表， HashMap<String, List<Word>> 存储多词库（键为词库名称，值为词条列表）， HashSet<String> 记录已掌握单词，高效实现数据的增删改查、排序与统计。 
IO 流：采用 BufferedReader/BufferedWriter 处理文本文件读写， FileInputStream/FileOutputStream 实现词库备份与恢复，支持 CSV/TXT 两种格式解析，充分锻炼字符流与字节流的综合运用。 
辅助技术： 
异常处理：自定义 DictionaryException （词典业务异常），结合 try-catch-finally 处理文件读写、数据校验中的异常，确保程序稳定运行； 
字符串处理：运用 String.split() 解析 CSV 文件、 String.contains() 实现模糊查询、 Collections.sort() 结合 Comparator 实现词条排序； 
工具类设计：将文件操作、数据校验、统计计算等功能封装为独立工具类（如 StringUtil / DateUtil ），提升代码可重用性与可读性。 
四、开发流程适配（贴合 32 课时实训安排） 
（一）项目准备阶段（2 课时） 
需求分析：明确各模块功能边界、词条字段定义、文件格式规范，撰写 1 页纸需求说明书； 
技术方案确定：确定 “实体类 + 业务类 + 工具类” 的三层架构，数据存储采用 “内存集合 + 本地文件” 双存储模式，编码规范统一（类名首字母大写、方法名驼峰命名、注释覆盖率≥60%）； 
环境搭建：配置 JDK 1.8+、IntelliJ IDEA，创建工程（按要求命名：姓名拼音首字母 + 学号末两位，如 “zbq24”），搭建包结构（ entity 、 service 、 util 、 test 、 main ）。 
（二）项目设计阶段（2 课时） 
概要设计：绘制系统架构图（包结构与类关系）、功能模块结构图（基础词典→词库管理→学习辅助→附加模块）； 
详细设计： 
类设计：定义每个类的属性、方法及参数（如 Word 类包含 english “phonetic”“partOfSpeech” 等属性， DictionaryManager 类包含 addWord() “searchWord ()` 等方法）； 
算法流程图：绘制核心模块流程图（如词条查询流程图、文件导入流程图、测试功能流程图）； 
数据格式设计：定义 CSV 文件存储格式（“英文，音标，词性，中文释义，例句”）、日志文件格式（“时间 操作 内容 结果”）。 
（三）项目编码阶段（26 课时） 
第 1-4 课时：实现 Word 实体类、 DictionaryManager 基础业务类（词条增删改查），完成基础查询功能的单元测试； 
第 5-10 课时：实现 FileHandler 工具类，完成词库导入导出、备份恢复功能，测试文件 IO 流的异常处理（如文件不存在、权限不足）； 
第 11-18 课时：实现 StudyAssistant 类，完成单词本、背诵计划、自测功能，开发学习进度统计模块，锻炼集合统计与数据处理； 
第 19-24 课时：实现模糊查询、词条排序、操作日志记录功能，优化代码结构，修复前期 bug（如查询结果重复、导入格式校验不严）； 
第 25-26 课时：系统集成测试，模拟用户使用场景（如批量导入 100 条词条→查询→添加到单词本→测试→导出），确保各模块协作正常，完善代码注释。 
（四）项目总结阶段（2 课时） 
成果整理：整理完整工程文件（确保可直接编译运行）、测试用 CSV 词库文件、操作日志文件、备份文件示例； 
文档撰写：完成需求说明书、概要设计说明书（含架构图）、详细设计说明书（含类设计、流程图）、测试用例（覆盖各模块核心场景）、实训报告； 
成果展示：准备演示脚本（按 “导入词库→查询单词→添加到单词本→制定背诵计划→测试→查看统计报表” 流程演示），讲解核心技术实现（如多态的运用、IO 流的封装）。 
五、项目核心优势（贴合实训评分标准） 
功能复合性：突破传统词典的单一查询功能，整合词库管理、学习辅助、数据统计等实用模块，完全满足 “功能不单一” 要求，且贴近学习场景，实用性强； 
技术覆盖率：全面覆盖实训要求的核心技术（面向对象三大特性、集合框架、IO 流、异常处理、字符串处理），技术运用场景丰富，能充分展现编程能力； 
独立可实现性：模块拆分清晰，从基础功能到扩展功能难度逐步提升，26 课时编码时间充足，无需团队协作，符合 “每人 1 组” 要求； 
文档完整性：可产出全套提交资料（源代码、设计文档、测试用例、数据文件、实训报告），满足 “成果展示 + 文档提交” 的评分要求； 
扩展性适中：核心功能稳定后，可灵活增加 “单词发音（调用第三方 API）”“例句音频”“同义词 / 反义词查询” 等小功能，提升实践成绩亮点。 
六、工程命名与提交资料规范 
工程名：严格按要求命名为 “姓名拼音首字母 + 学号末两位”（如 “zbq24”）； 
提交资料清单： 
源代码：完整工程文件（含 entity 、 service 、 util 、 test 、 main 包及所有.java 文件）； 
设计文档：需求说明书、概要设计说明书（含架构图）、详细设计说明书（含类设计、流程图）； 
数据文件：测试用 CSV 词库文件（基础核心词库示例）、操作日志文件、备份文件示例； 
测试资料：单元测试用例（含输入数据、预期输出、实际输出）； 
实训报告：按规定格式撰写，包含实训目的、实施流程、问题与解决方案、心得体会等。

## 项目简介

基于 Java 开发的智能英汉双语词典系统，整合词库管理、学习辅助、数据统计等复合功能。采用"实体类(entity) + 数据仓库(repository) + 业务类(service) + 工具类(util)"四层架构，数据存储采用"内存集合 + 本地文件"双存储模式。

## 功能模块

### 基础词典功能
- 词条管理（增删改查）
- 英文查中文 / 中文查英文双向精准查询
- 模糊查询与联想（前缀匹配 + 关键词匹配）

### 词库管理
- 多词库切换（基础核心词库 / 用户自定义词库）
- 词库重命名、清空
- CSV/TXT 批量导入导出
- 词库备份与恢复

### 学习辅助
- 单词本（标记学习状态：未背诵/背诵中/已掌握）
- 背诵计划（自定义每日数量，随机抽取）
- 自测功能（英译中 / 中译英）
- 错题本自动记录
- 学习进度统计报表（按周/月统计查询次数、背诵完成率、测试正确率）

### 附加功能
- 词条排序（首字母升序/降序、查询频率）
- 操作日志记录与查看
- 异常处理与数据校验

## 使用指南

启动程序后进入主菜单，按数字选择功能，按 `0` 返回上级或退出。

### 典型操作流程

1. 启动程序 → 自动加载基础核心词库（2000 常用词）和用户自定义词库
2. 主菜单选 `1` 进入词典查询 → 输入英文或中文进行查询
3. 查询结果支持直接导出为 CSV（输入 `y` 确认）
4. 主菜单选 `1` → `4` 添加词条 → 自动写入"用户自定义词库"
5. 主菜单选 `2` 进入词库管理 → 可切换词库、批量导入 CSV、备份/恢复
6. 主菜单选 `3` 进入学习辅助 → 添加单词到单词本 → 生成背诵计划 → 自测
7. 主菜单选 `4` 查看排序、操作日志、手动保存数据
8. 输入 `0` 退出系统 → 自动保存所有数据

### 菜单结构

```
主菜单
├── 1. 词典查询与管理
│   ├── 1. 英文查中文          ← 输入英文，跨词库精准查询
│   ├── 2. 中文查英文          ← 输入中文，跨词库匹配
│   ├── 3. 模糊查询/联想       ← 输入前缀或关键词，联想候选词
│   ├── 4. 添加词条            ← 新词自动写入用户自定义词库
│   ├── 5. 修改词条
│   ├── 6. 删除词条
│   └── 7. 浏览当前词库
├── 2. 词库管理
│   ├── 1. 查看所有词库
│   ├── 2. 切换词库
│   ├── 3. 重命名词库
│   ├── 4. 清空当前词库
│   ├── 5. 批量导入（CSV/TXT）
│   ├── 6. 导出词库为CSV
│   ├── 7. 备份当前词库
│   ├── 8. 从备份恢复
│   ├── 9. 查看备份列表
│   └── 10. 查看词库元数据
├── 3. 学习辅助
│   ├── 1. 查看单词本          ← 按学习状态分类展示
│   ├── 2. 添加单词到单词本
│   ├── 3. 标记学习状态        ← 未背诵/背诵中/已掌握
│   ├── 4. 生成背诵计划        ← 随机抽取未掌握单词
│   ├── 5. 英译中测试
│   ├── 6. 中译英测试
│   ├── 7. 查看错题本
│   └── 8. 学习进度统计        ← 按周/月统计报表
├── 4. 工具与设置
│   ├── 1-3. 词条排序（升序/降序/频率）
│   ├── 4. 查看操作日志
│   ├── 5. 清空操作日志
│   └── 6. 保存所有数据
└── 0. 退出系统                ← 自动保存后退出
```

### CSV 导入格式要求

导入文件需为 `.csv` 或 `.txt` 格式，每行一个词条：

```
英文,音标,词性,中文释义,例句,搭配短语,查询次数,学习状态
hello,/həˈloʊ/,interj.,你好,Hello everyone!,say hello; hello world,0,0
```

- 至少包含前 4 个字段（英文、音标、词性、中文释义）
- 第 5~8 列（例句、搭配短语、查询次数、学习状态）为可选字段，兼容旧版 5 列格式
- 第一行如果是表头会自动跳过
- 重复词条自动跳过，格式错误的行会被忽略并计入失败数
- 示例文件见 `zbq24/backend/data/example/import_example.csv`

## 技术栈

- **语言**: Java 8+
- **核心技术**: 面向对象编程、集合框架（ArrayList/HashMap/HashSet）、IO流（BufferedReader/Writer）、异常处理
- **架构**: 实体类(entity) + 数据仓库(repository) + 业务类(service) + 工具类(util) 四层架构
- **数据存储**: 内存集合 + CSV本地文件双存储
- **容器化**: Docker + Docker Compose

## 项目结构

```
zbq24/
├── docker-compose.yml                      # Docker Compose 配置
├── docs/
│   ├── 需求说明书.md
│   ├── 概要设计.md
│   ├── 详细设计.md
│   ├── 测试用例文档.md
│   └── 实训报告.md
└── backend/
    ├── Dockerfile
    ├── src/
    │   └── com/dictionary/
    │       ├── entity/
    │       │   └── Word.java              # 词条实体类
    │       ├── repository/
    │       │   ├── WordRepository.java     # 词库操作接口
    │       │   ├── CoreWordRepository.java # 基础核心词库实现
    │       │   └── CustomWordRepository.java # 用户自定义词库实现
    │       ├── service/
    │       │   ├── DictionaryManager.java  # 词典核心业务管理
    │       │   ├── WordLibraryManager.java # 词库管理服务
    │       │   └── StudyAssistant.java     # 学习辅助服务
    │       ├── util/
    │       │   ├── FileHandler.java        # 文件IO工具类
    │       │   ├── LogUtil.java            # 操作日志工具类
    │       │   ├── StringUtil.java         # 字符串工具类
    │       │   └── DateUtil.java           # 日期工具类
    │       ├── exception/
    │       │   ├── DictionaryException.java # 自定义业务异常
    │       │   └── GlobalExceptionHandler.java # 全局异常处理器
    │       ├── test/
    │       │   └── DictionaryTest.java     # 单元测试
    │       └── main/
    │           └── MainApp.java            # 主程序入口
    └── data/
        ├── core_words.csv                  # 基础核心词库数据
        ├── example/
        │   ├── import_example.csv          # CSV导入格式示例
        │   └── log_example.txt             # 操作日志格式示例
        ├── logs/                           # 操作日志目录（运行后自动生成）
        └── stats/                          # 统计数据目录（运行后自动生成）

README.md                                       # 项目说明文档（根目录）
.gitignore                                      # Git 忽略规则（根目录）
```

## CSV 词库文件格式

```
英文,音标,词性,中文释义,例句,搭配短语,查询次数,学习状态
apple,/ˈæpl/,n.,苹果,I eat an apple every day.,apple pie; apple juice,5,2
```

- 中文释义支持多释义，用分号分隔：`放弃; 抛弃`
- 例句支持多句，用分号分隔
- 搭配短语支持多个，用分号分隔
- 搭配短语、查询次数和学习状态为扩展字段，导入时可选（兼容旧5列/7列格式）
- 导入时自动校验格式，跳过无效数据

## 操作日志格式

```
时间 | 操作 | 内容 | 结果
2026-02-26 10:00:00 | 添加词条 | [用户自定义词库] hello | 成功
```

## 提交资料清单

| 序号 | 资料类型 | 文件/目录 | 说明 |
|------|----------|-----------|------|
| 1 | 源代码 | `zbq24/backend/src/com/dictionary/` | 完整工程文件，含 entity/repository/service/util/exception/test/main 包 |
| 2 | 主程序入口 | `zbq24/backend/src/com/dictionary/main/MainApp.java` | 可直接编译运行 |
| 3 | 单元测试 | `zbq24/backend/src/com/dictionary/test/DictionaryTest.java` | 覆盖实体类、Repository、IO、异常处理等核心场景 |
| 4 | 核心词库数据 | `zbq24/backend/data/core_words.csv` | 基础核心词库（2000 常用词） |
| 5 | 示例导入文件 | `zbq24/backend/data/example/import_example.csv` | CSV 导入格式示例 |
| 6 | 示例日志文件 | `zbq24/backend/data/example/log_example.txt` | 操作日志格式示例 |
| 7 | Docker 配置 | `zbq24/backend/Dockerfile` + `zbq24/docker-compose.yml` | 容器化部署配置 |
| 8 | 项目说明 | `README.md` | 项目介绍、运行方式、功能说明、提交清单 |
| 9 | 版本控制 | `.gitignore` | Git 忽略规则 |
| 10 | 需求说明书 | `zbq24/docs/需求说明书.md` | 功能需求、非功能需求、数据需求 |
| 11 | 概要设计 | `zbq24/docs/概要设计.md` | 系统架构、包/类关系图、接口设计 |
| 12 | 详细设计 | `zbq24/docs/详细设计.md` | 类说明、主要流程图、关键技术点 |
| 13 | 测试用例文档 | `zbq24/docs/测试用例文档.md` | 56项测试用例（含输入/预期/实际） |
| 14 | 实训报告 | `zbq24/docs/实训报告.md` | 项目总结、技术要点、问题与解决 |
| 15 | 运行时生成 | `zbq24/backend/data/logs/` | 操作日志文件（运行后自动生成） |
| 16 | 运行时生成 | `zbq24/backend/data/stats/` | 统计数据（查询历史/测试记录/新增记录 CSV） |
| 17 | 运行时生成 | `zbq24/backend/data/backup/` | 词库备份文件（用户操作后生成） |
| 18 | 运行时生成 | `zbq24/backend/data/wordbook/` | 单词本与错题本数据（运行后自动生成） |
| 19 | 运行时生成 | `zbq24/backend/data/export/` | 导出的 CSV 文件（用户操作后生成） |
| 20 | 运行时生成 | `zbq24/backend/data/*.meta` | 词库元数据文件（记录修改时间、版本等） |
