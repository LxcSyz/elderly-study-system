# Git 发布前检查

源码、测试、数据库迁移、部署模板和 `assets/seed` 中的预置课程图片可以提交。开发配置、真实密钥、日志、构建产物、用户上传、音频缓存、个人简历和文档导出产物不提交。

预置媒体的清单为 `deploy/seed-assets.json`。发布工具优先从 `assets/seed/uploads/` 读取它们，避免依赖开发机运行目录或把用户上传一并打包。

提交前在项目根目录运行：

```powershell
python tools/audit_git.py --worktree
python tools/audit_git.py
```

第一个检查可见的工作目录文件；第二个检查实际 Git 索引（下一次提交的快照），同时检查是否仍在跟踪已忽略的文件和是否包含大于20MiB的文件。审计输出仅包含路径和规则，不打印匹配到的凭据。可通过 `--json-output work/git-audit.json` 保存详细报告。它采用规则扫描，不能保证发现所有形式的敏感数据。

如果要检查历史主配置：

```powershell
python tools/audit_git.py --history --json-output work/git-history-audit.json
```

当前待提交快照干净，不代表已有历史干净。旧的主配置历史曾包含真实凭据，`.gitignore`、删除文件或新增脱敏提交都不会撤销它们。必须在服务端实际轮换旧凭据；公开旧仓库前还需决定清理历史或从审查后的源码创建独立的干净仓库。历史重写会影响协作者和远程分支，不应在普通清理中自动执行。

本次索引整理不删除本地运行文件，不自动创建提交，不推送远程，也不改写旧历史。
