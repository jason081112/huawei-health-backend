# huawei-health-backend

[![CI](https://github.com/jason081112/huawei-health-backend/actions/workflows/ci.yml/badge.svg)](https://github.com/jason081112/huawei-health-backend/actions/workflows/ci.yml)

华为运动健康导出包的本地分析后端。

**本仓库只包含代码，不包含任何健康数据。** 数据通过本地路径读取，绝不提交。

## 原则

- 官方字典驱动：每次导入读取当次导出包内的 XLSX 数据字典。
- 原始 / 事件 / 快照分层：raw 不可变，events 可回算，snapshots 单独存。
- 可审计：任何汇总都能回溯到 事件 → 原始 JSON → ZIP 成员 → 字典版本。
- 本地优先：不上传，不做诊断，输出永远标注“筛查提示”。

## 目录

```
huawei-health-backend/
├── huawei_backend/       # 主代码
├── tests/                # 测试
├── vendor/reference/     # 借鉴源码的索引（NOTICE），不放数据
├── .gitignore            # 健康数据白名单式排除
└── README.md
```

## 数据位置

数据不放在仓库内。默认读取

```
/storage/emulated/0/Download/Browser/Health_data_*.zip
```

或已解压的合并目录（同样在仓库之外）。

## 许可

代码 MIT。数据永远不随仓库分发。
