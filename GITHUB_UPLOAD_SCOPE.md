# GitHub 上传范围建议

这份项目里真正占空间的是前端构建产物、课程视频、依赖目录和运行时上传目录；核心源码、SQL、配置文件其实很小。建议把 GitHub 仓库定位为“可继续开发的源码仓库”，视频和运行时素材放到对象存储、网盘或 Git LFS。

> 注意：当前仓库的 `.git/objects` 里已经有约 4.94GiB 的历史对象，主要来自 `SecLab-FrontEnd-2/public/video/*.mp4`。如果直接 `git push` 当前历史，GitHub 仍然会收到这些大对象。最安全做法是新建一个干净仓库/干净分支，只提交下面建议保留的源码文件。

## 必须上传

| 路径 | 价值 | 和后续数据库/人物画像的关联 |
| --- | --- | --- |
| `数据库文件/` | 数据库结构与初始化脚本的主副本 | 包含 `user-service.sql`、`course.sql`、`init_database.sql`、`exper-iment-module-service.sql`，后续改用户、班级、课程、模块关系都要看这里 |
| `SecLab-FrontEnd-2/src/` | 前端核心源码 | `pages/User/Profile`、`pages/Admin/ClassProfile`、`api.ts`、`types/user.ts`、`router` 直接关联个人中心、班级画像、用户资料、课程与模块展示 |
| `SecLab-FrontEnd-2/public/` 中的图片资源 | 头像、课程封面、默认图 | 保留 `student*`、`example.png`、课程封面、logo；不要上传 `public/video/` |
| `SecLab-FrontEnd-2/package.json`、`package-lock.json`、`vite.config.ts`、`tsconfig*.json`、`tailwind.config.ts`、`postcss.config.js` | 前端构建与依赖复现 | 保证别人 clone 后能安装依赖并继续开发画像和课程页面 |
| `SecLab-FrontEnd-2/Dockerfile`、`docker-compose.yml`、`nginx.conf`、`README.md`、`install.md` | 前端部署与说明 | 后续联调服务地址、部署方式会用到 |
| `seclab/seclab/ai-agent-service/` | AI 辅助与实验事件分析服务 | 和学习过程分析、学生行为提示、后续画像能力有关 |

## 建议上传，按后续开发需要保留

| 路径 | 价值 | 备注 |
| --- | --- | --- |
| `seclab/seclab/gateway/` | 网关配置 | 目前主要是 Gradle、Docker、`application.yml`，体积小，联调后端服务时有用 |
| `seclab/seclab/eureka/` | 服务注册中心配置 | 如果微服务架构还要保留，就上传 |
| `seclab/seclab/user-service/` | 用户服务工程壳和配置 | 当前没有扫到 `src/main/java` 业务源码，但和用户画像数据库最相关，建议保留配置 |
| `seclab/seclab/experiment-module-service/` | 课程/模块服务工程壳和配置 | 和课程、模块、实验记录扩展相关 |
| `seclab/seclab/image-service/` | 图片服务工程壳和配置 | 和头像、课程图片、上传图片相关 |
| `seclab/seclab/docker-service/` | 靶场容器管理配置 | 如果前端启动靶场或 AI 分析容器日志，需要保留 |
| `seclab/seclab/*-lab/`、`seclab/seclab/command-inject/` | 实验靶场源码 | 保留每个靶场的 `Dockerfile`、`docker-compose.yml`、`init.sql`、`web/files/conf`，这些和模块实验内容有关 |
| `seclab/seclab/README.md`、`settings.gradle.kts`、根级 Docker/脚本文件 | 项目启动入口 | 保留能说明和启动项目的脚本；过时脚本可后续再清理 |
| `SecLab系统部署说明文档.md` | 部署文档 | 可以上传，便于别人还原环境 |

## 不建议上传

| 路径/规则 | 原因 |
| --- | --- |
| `SecLab-FrontEnd-2/dist/` | 构建产物，可重新生成，当前约 5GB |
| `SecLab-FrontEnd-2/node_modules/` | 依赖目录，可通过 `npm install` 生成 |
| `SecLab-FrontEnd-2/public/video/` 和所有 `*.mp4` | 视频文件太大，GitHub 普通仓库不适合放 |
| `SecLab-FrontEnd-2/.env`、`seclab/seclab/ai-agent-service/.env` | 可能包含私密配置，只上传 `.env.example` |
| `.venv/`、`.vscode/` | 本地环境和 IDE 配置 |
| `seclab/seclab/upload-dir/` | 运行时上传目录，当前约 17MB，内容应从数据库或对象存储恢复 |
| `seclab/seclab/.gradle/`、各服务 `build/`、`bin/`、`.gradle/` | 构建缓存和编译输出 |
| `项目容器文件/` | 和 `seclab/seclab/*-lab/` 有重复，建议只保留一份靶场源码 |
| `seclab/` 根目录下重复的 `*.sql` | 内容大小和 `数据库文件/` 同名脚本一致，建议以 `数据库文件/` 为主副本 |

## 建议的仓库目录骨架

```text
SecLab/
├─ 数据库文件/
├─ SecLab-FrontEnd-2/
│  ├─ src/
│  ├─ public/              # 保留图片，排除 public/video
│  ├─ package.json
│  ├─ package-lock.json
│  ├─ vite.config.ts
│  ├─ tsconfig*.json
│  ├─ tailwind.config.ts
│  ├─ postcss.config.js
│  ├─ Dockerfile
│  ├─ docker-compose.yml
│  └─ nginx.conf
├─ seclab/
│  └─ seclab/
│     ├─ ai-agent-service/
│     ├─ gateway/
│     ├─ eureka/
│     ├─ user-service/
│     ├─ experiment-module-service/
│     ├─ image-service/
│     ├─ docker-service/
│     ├─ sqli-lab/
│     ├─ xss-lab/
│     ├─ csrf-lab/
│     ├─ file-upload-lab/
│     ├─ directory-traversal-lab/
│     ├─ command-inject/
│     ├─ README.md
│     └─ settings.gradle.kts
├─ SecLab系统部署说明文档.md
├─ .gitignore
└─ GITHUB_UPLOAD_SCOPE.md
```

## 上传前检查

```powershell
git status --ignored --short
git add . --dry-run
git status --short
```

重点看 dry-run 里是否还有 `dist/`、`node_modules/`、`public/video/`、`.env`、`.gradle/`、`build/`、`upload-dir/`。如果还有，就先调整 `.gitignore`，不要硬上传。

## 推荐的干净上传流程

如果你还没有远程仓库，建议不要复用当前 `.git` 历史。可以把允许上传的文件整理到一个新目录，然后在新目录里创建仓库：

```powershell
# 在当前 D:\SecLab 里先确认 dry-run 只剩源码、SQL、配置和图片
git add . --dry-run

# 然后到干净的新目录中执行
git init
git add .
git commit -m "feat: initialize SecLab source"
git branch -M main
git remote add origin <your-github-repo-url>
git push -u origin main
```

如果你必须沿用当前仓库，则需要用 `git filter-repo` 或新建 orphan 分支清理历史；这一步会改写 Git 历史，执行前先备份。
