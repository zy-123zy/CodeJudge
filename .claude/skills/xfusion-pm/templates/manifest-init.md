# Manifest 初始化模板

首次运行时创建 `manifest/` 目录及以下 5 个文件：

### 1. manifest/harness-manifest.json（主调度索引）
```json
{
  "$schema": "harness-manifest/v1",
  "project": {
    "name": "<项目名>", "description": "", "version": "1.0",
    "created_at": "<ISO 8601>", "updated_at": "<ISO 8601>", "status": "active"
  },
  "phase_timeline": [],
  "documents": {},
  "stats": {
    "dev": { "total_tasks": 0, "completed_tasks": 0, "total_steps": 0, "completed_steps": 0,
             "total_files_created": 0, "total_lines_written": 0, "total_unit_tests": 0,
             "overall_coverage_pct": 0, "abort_count": 0 },
    "review": { "total_review_docs": 0, "total_issues": 0,
                "issues_by_severity": { "critical": 0, "high": 0, "medium": 0, "low": 0 },
                "review_rounds_total": 0, "reopen_count": 0, "final_closed": 0 }
  }
}
```

### 2-5. 其余 4 个文件
- `manifest/harness-chain.jsonl` — 空文件（append-only 执行日志）
- `manifest/steps.json` — 内容 `{}`
- `manifest/reviews.json` — 内容 `{}`
- `manifest/meta.json` — 内容 `{}`
