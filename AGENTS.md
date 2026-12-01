# SPEC-Driven Development 约束文档
- 参考 Notion Page ID: 37d0ec7a4b9280bd8c84c922f57f6d3e

# 全局研发环境与行为准则
- 参考 Notion Page ID: 37d0ec7a4b928005aee8d863af5b2518

# 开源车联网研发与行为准则
- 参考 Notion Page ID: 37d0ec7a4b92802d8915c7c310e24486

# 当前项目需求文档
- 参考 Notion Page ID: 4280ec7a4b928050afb4e0b7b084e0aa
- 变更记录 Notion Page ID: 4280ec7a4b928062ad35ec5ad0138114

# 当前项目设计文档
- 参考 Notion Page ID: 4280ec7a4b9280aaa631d98aca501408
- 变更记录 Notion Page ID: 4280ec7a4b92801da23fd93ad15a3b97

# 当前项目系统架构文档
- 参考 Notion Page ID: 4280ec7a4b9280f8a401fa6479534999

# 当前项目功能架构文档
- 参考 Notion Page ID: 4280ec7a4b92801aa119c3c2436db274

# 当前项目数据库文档
- 参考 Notion Page ID: 4280ec7a4b9280b391cbd501744a1085

# 当前项目错误码文档
- 参考 Notion Page ID: 4280ec7a4b9280bebc24c91599fcdb79

# graphify

This project has a graphify knowledge graph at graphify-out/.

Rules:
- Before answering architecture or codebase questions, read graphify-out/GRAPH_REPORT.md for god nodes and community structure
- If graphify-out/wiki/index.md exists, navigate it instead of reading raw files
- For cross-module "how does X relate to Y" questions, prefer `graphify query "<question>"`, `graphify path "<A>" "<B>"`, or `graphify explain "<concept>"` over grep — these traverse the graph's EXTRACTED + INFERRED edges instead of scanning files
- After modifying code files in this session, run `graphify update .` to keep the graph current (AST-only, no API cost)
