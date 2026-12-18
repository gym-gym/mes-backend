# MES 生产工单与报工系统

面向离散制造的小型 MES 后端：产品、生产工单、工单工序、生产报工、设备台账、产量统计。重点实现**工单状态机**、**报工防超报/防重复**、**Spring AOP 幂等/操作日志**、**CXF WebService**，并用 **Arthas** 做过接口 trace。

## 技术栈

- Java 17 / Spring Boot 3.2.5 / Spring MVC
- MyBatis-Plus 3.5.5 / MySQL 8.0
- Redis（报工幂等键）
- Spring AOP
- Apache CXF 4.2.1（JAX-WS / SOAP）
- Knife4j 4.4.0（OpenAPI 文档）
- Maven / PowerShell 5.1 冒烟测试脚本

## 已实现功能

| 模块 | 功能 |
| --- | --- |
| 产品 | 产品编码/名称/规格/单位 CRUD、分页/关键词查询 |
| 工单 | 新建（带工序）、分页/详情、下达、关闭；工单状态机 |
| 工序 | 工单下多道工序（序列号、工序名、工位、计划数、完成数、状态） |
| 报工 | 报工单号幂等、数量校验、防超报、前道工序数量校验、工单进度推进 |
| 设备 | 设备台账 CRUD/分页（按车间筛选） |
| 统计 | 按日产量/良品率聚合；工单详情含进度百分比 |
| SOAP | `WorkOrderWebService`：`queryWorkOrder` / `syncWorkOrder`（模拟 ERP） |
| 测试 | `scripts/smoke-test.ps1` 自动化冒烟测试，当前 21 项检查全部通过 |

规模：**6 张业务表**（product / work_order / work_order_process / report / equipment / operation_log）；**17 个 REST 接口** + **2 个 SOAP 操作**；**2 个 AOP 切面**。

## 状态机与核心实现

```text
工单：0 待下达 → 1 已下达 → 2 生产中 → 3 已完工 → 4 已关闭
工序：0 待生产 → 1 生产中 → 2 已完工
```

- **报工防重复**：`@Idempotent(prefix="mes:report", key="#dto.reportNo")` 用 Redis SETNX 拦截重复请求；`mes_report.report_no` 唯一索引兜底；业务失败时切面删除幂等键，允许重试。
- **防超报**：事务内条件更新工序完成数，只有 `completed_qty + qty <= plan_qty` 且工序未完工才会成功；更新成功后插入报工记录并推进工单进度。
- **工序顺序校验**：后道工序的累计完成数不能超过前道工序完成数；冒烟脚本验证了“前道只报 60 时，后道报 70 返回 400”。
- **工单进度**：工单 `completed_qty` 取最后一道工序的累计完成数；最后一道工序达到计划数时工单变为 `3 已完工`，之后才能 `close` 为 `4`。
- **操作日志**：`@OperationLog` 切面写入 `mes_operation_log`，记录操作人（请求头 `X-Operator`）、动作、方法、耗时；写日志失败不影响业务。
- **接口返回**：统一 `Result<T>`（code/message/data）；异常统一处理。

## 快速启动

前置：Java 17+、Maven 3.8+、MySQL 8、Redis（本项目不依赖 Seata）。

```powershell
# 1) 初始化 mes 库（幂等）
mysql -uroot -p123456 --default-character-set=utf8mb4 < sql/init.sql

# 2) 启动（数据库/Redis 配置见 src/main/resources/application.yml）
mvn spring-boot:run
# 或： mvn clean package -DskipTests; java -jar target\mes-1.0.0.jar
```

启动后：

- Knife4j：<http://localhost:8082/doc.html>
- 工单 WSDL：<http://localhost:8082/ws/work-order?wsdl>
- OpenAPI：<http://localhost:8082/v3/api-docs>（已导出到 `docs/openapi.json`，可直接导入 Postman）
- 冒烟测试：`powershell -ExecutionPolicy Bypass -File scripts\smoke-test.ps1`

> 本机验证环境：JDK 21（编译目标 17）、MySQL 8（root/123456）、Redis 6379；验证日期 2026-12-16。

## API 概要

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET/POST/PUT/DELETE | `/api/products`（及 `/{id}`） | 产品 CRUD |
| GET/POST/PUT/DELETE | `/api/equipments`（及 `/{id}`） | 设备 CRUD，`workshop` 筛选 |
| POST | `/api/work-orders` | 新建工单（带工序） |
| GET | `/api/work-orders` | 工单分页（productId/status/keyword） |
| GET | `/api/work-orders/{id}` | 工单详情（含工序与进度） |
| POST | `/api/work-orders/{id}/release` | 下达工单 |
| POST | `/api/work-orders/{id}/close` | 关闭工单（必须已完工） |
| POST | `/api/reports` | 生产报工（幂等/防超报/顺序校验） |
| GET | `/api/reports` | 报工记录分页 |
| GET | `/api/stats/daily?start=&end=` | 按日报工量与良品率 |
| GET | `/api/stats/work-orders/{id}` | 工单进度详情 |
| SOAP | `/ws/work-order?wsdl` | ERP 查询/同步工单 |

请求头 `X-Operator` 用于记录操作人；没有登录鉴权，演示用途。

## 验证记录（2026-12-16）

- 冒烟测试：**21/21 PASS**。
- 幂等：同一 `reportNo` 重复报工立即返回 **409**，工序完成数不会重复累计。
- 顺序校验：前道 60、后道直接报 70 → **400**。
- 超报：工序已完工后再报 → **400**。
- 状态机：最后一道工序报满 → 工单状态从 2 变为 **3 已完工**；`close` 后变为 **4**；之后报工被拒绝。
- SOAP：`queryWorkOrder` 返回 `orderNo|status|planQty|completedQty|progress`；`syncWorkOrder` 可通过 `orderNo/productCode/planQty/processNames` 创建工单。
- Arthas 4.3.6 trace 证据保存在 `docs/arthas-report-create-trace.txt`：`ReportController.create` 代理耗时约 **28.93 ms**，其中 `ReportService.create` 约 **24.68 ms**。

## 已知限制

- 未接入 Seata（WMS 项目已覆盖）；若要与 WMS 联动，可在“报工完工 → WMS 成品入库”场景再引入全局事务。
- 未做 BOM 展开、工艺路线模板、APS 排产、质量检验/SPC 等模块。
- 设备点检未实现（目前只有设备台账）。
- 没有登录鉴权与前端页面；操作人来自 `X-Operator`。
- 测试为 PowerShell 冒烟脚本，不是 JUnit 单元测试。

## 简历写法（已验证事实）

```text
MES 生产工单与报工系统 | 后端开发（独立完成） | 2026.12
技术栈：Spring Boot 3.2.5 / Java 17 / MyBatis-Plus / MySQL 8 / Redis / Spring AOP / Apache CXF

- 设计产品-工单-工序-报工模型与工单状态机，实现 6 张业务表、17 个 REST 接口；
- 通过条件更新实现报工防超报与工序状态推进，并校验前道工序完成数量；
- 通过 Spring AOP + Redis 实现报工幂等与操作日志，重复报工返回 409 且不重复计数；
- 使用 CXF 发布工单 WebService 接口，支持模拟 ERP 同步/查询工单；使用 Arthas trace 分析报工接口耗时。
```

## 可继续改进

- 接入 WMS 库存服务，用 Seata AT 实现“报工完工 + 成品入库”的联动。
- 设备点检/维修工单、BOM 与工艺路线模板。
- 登录/RBAC、JUnit 集成测试与 CI。
- 工单/报工列表的索引与批量查询优化。

## 相关文件

- 冒烟测试：`scripts/smoke-test.ps1`
- OpenAPI / Postman 导入：`docs/openapi.json`
- Arthas trace：`docs/arthas-report-create-trace.txt`
- 数据库脚本：`sql/init.sql`

## 参考

- [Apache CXF Spring Boot Starter](https://central.sonatype.com/artifact/org.apache.cxf/cxf-spring-boot-starter-jaxws)
- [Arthas 文档](https://arthas.aliyun.com/doc/)
- [Apache Seata 文档](https://seata.apache.org/zh-cn/docs/overview/what-is-seata/)（WMS 联动时参考）
