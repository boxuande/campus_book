# CampusBook 校园二手书系统

前后端分离的校园二手书交易平台（后端）。当前为后端 v1 完整版，前端待开发。

## 技术栈

- Java 17 + Spring Boot 4.0.10（spring-boot-starter-webmvc）
- MyBatis-Plus 3.5.18.1（**spring-boot4-starter** + mybatis-plus-jsqlparser 分页插件）
- MySQL 8.0（utf8mb4）
- spring-security-crypto（仅 BCrypt，未引入完整 Spring Security）
- jjwt 0.12.6（JWT 签发/解析）
- Lombok

## 快速开始

1. 建库建表：执行 `sql/campus_book.sql`（含 4 张表 + 索引 + 内置管理员）；已有旧库则执行 `sql/upgrade_admin.sql`（user 表加 role/status 字段 + 种子管理员）
2. 配置环境变量（无默认值，必须设置）：`MYSQL_PASSWORD`（MySQL 密码）、`JWT_SECRET`（JWT 签名密钥，长度 ≥32 字节）
3. 启动：`mvn spring-boot:run`，端口 8080
4. 静态资源：上传的图片存 `./uploads/<日期>/<uuid>.<ext>`，经 `/uploads/**` 映射可直接访问
5. 内置管理员：`admin / admin123`（部署后请尽快修改密码）

```powershell
$env:MYSQL_PASSWORD = "your-mysql-password"
$env:JWT_SECRET = "a-random-secret-at-least-32-bytes-long"
mvn spring-boot:run
```

### 关键配置（application.yaml）

| 配置项 | 环境变量 | 说明 |
|---|---|---|
| `spring.datasource.password` | `MYSQL_PASSWORD` | MySQL 密码（必填，无默认值） |
| `jwt.secret` | `JWT_SECRET` | JWT 签名密钥（必填，HS 族，长度须 ≥32 字节，无默认值） |
| `jwt.expire-days` | — | token 有效期（默认 7 天） |
| `file.upload-path` | — | 图片存储根目录（默认 `./uploads`） |
| `spring.servlet.multipart.max-file-size` | — | 上传上限 10MB（业务层再限 5MB） |

## 统一约定

- **返回体** `Result<T>`：`{ code, msg, data }`；HTTP 状态码恒为 200，业务成败看 `code`
  - 200 成功 / 400 参数或业务错 / 401 未登录 / 403 无权限 / 409 并发冲突 / 500 服务器错
- **登录态**：请求头 `Authorization` 携带 token（兼容裸 token 与 `Bearer ` 前缀）
- **角色与封禁**：`user.role`（0普通用户/1管理员）、`user.status`（1正常/0封禁）。登录拦截器每请求回查用户：封禁账号的已签发 token 立即失效（403「账号已被封禁」），注销用户 token 同步失效（401）；`/api/admin/**` 再经管理员拦截器校验 role=1，非管理员 403「无权访问」
- **分页返回** `PageResult<T>`：`{ list, total, pageNum, pageSize }`；pageSize 默认值见接口，统一上限 50
- **全局异常** `GlobalExceptionHandler`：BusinessException 按其 code 返回；参数校验错误拼接为一条 400；兜底 500
- **时间字段**：`LocalDateTime`，由 `MyMetaObjectHandler` 按注解自动填充 createTime/updateTime
- **逻辑删除**：`deleted` 字段，MyBatis-Plus `@TableLogic` 自动追加 `deleted=0`
- **乐观锁**：商品扣减/释放走**手写条件 UPDATE**（不使用 `@Version` 注解，避免双重自增）

## 接口清单

### 用户 /api/user

| 方法 | 路径 | 登录 | 说明 |
|---|---|---|---|
| POST | `/register` | 否 | 注册（username 3-20 位、password 6-20 位、nickname/phone 选填，phone 填则须 1 开头 11 位），BCrypt 入库，返回用户 id |
| POST | `/login` | 否 | 登录，返回 token + 用户信息（不含密码）。登录/注册限流：每 IP 60 秒最多 10 次，超出返回 429 |
| GET | `/me` | 是 | 当前登录用户信息 |
| PUT | `/update` | 是 | 更新资料（nickname/avatar/phone 选填，仅更新提供的字段），返回最新用户信息 |
| PUT | `/password` | 是 | 修改密码（校验旧密码），返回新 token + 用户信息；旧 token 无黑名单仍有效，前端改密后应强制重新登录 |

### 文件 /api/file

| 方法 | 路径 | 登录 | 说明 |
|---|---|---|---|
| POST | `/upload` | 是 | 图片上传，仅 jpg/jpeg/png ≤5MB 且校验文件头魔数（防改后缀传任意文件），返回 `/uploads/<日期>/<uuid>.<ext>` |

### 图书 /api/book

| 方法 | 路径 | 登录 | 说明 |
|---|---|---|---|
| POST | `/publish` | 是 | 发布图书（title/price/coverImg/category 必填，sellerId 取自 token） |
| GET | `/list` | 否 | 分页列表：keyword(title/description 模糊)、category、minPrice/maxPrice、sortBy(newest/price_asc/price_desc，白名单)；只查在售 |
| GET | `/detail/{id}` | 可选 | 详情（带有效 token 额外返回 sellerPhone）；viewCount 原子自增 |
| PUT | `/update/{id}` | 是 | 编辑（部分更新非 null 字段，已售出不可编辑，仅卖家） |
| PUT | `/offline/{id}` | 是 | 下架（有未完成订单不可下架，仅卖家） |
| PUT | `/online/{id}` | 是 | 重新上架（仅已下架商品，已售出不可上架，仅卖家） |
| PUT | `/sold/{id}` | 是 | 标记已售出（仅卖家） |
| DELETE | `/{id}` | 是 | 删除（逻辑删除；有未完成订单不可删，仅卖家） |
| GET | `/my` | 是 | 我发布的列表（status 可筛，statusText 文字） |

### 订单 /api/order

| 方法 | 路径 | 登录 | 说明 |
|---|---|---|---|
| POST | `/create` | 是 | 下单：条件 UPDATE 乐观锁扣减商品（被抢返回 409），22 位订单号 + 6 位取货码 |
| PUT | `/pay/{id}` | 是 | 买家付款 UNPAID→TO_PICKUP |
| PUT | `/finish/{id}` | 是 | 买家确认完成 TO_PICKUP→FINISHED，记录 finishTime |
| PUT | `/cancel/{id}` | 是 | 取消（买卖双方），同事务释放商品回在售 |
| GET | `/detail/{id}` | 是 | 订单详情（买卖双方，含取货码/双方联系方式） |
| GET | `/my-buy` | 是 | 我买到的（分页，status 可筛） |
| GET | `/my-sell` | 是 | 我卖出的（分页，status 可筛） |

订单状态机（`OrderStatus`）：`UNPAID→TO_PICKUP/CANCELLED`、`TO_PICKUP→FINISHED/CANCELLED`，FINISHED/CANCELLED 为终态。所有变更必须过 `checkTransfer`，跳状态返回 400「订单当前为【x】，不能变更为【y】」；落库用条件 UPDATE（`WHERE id AND status=旧状态`），并发下后到者 affected=0 返回 409「订单状态已变化，请刷新后重试」，状态机校验真正原子。

超时自动取消：定时任务 `OrderExpireTask`（启动 1 分钟后首跑、之后每 10 分钟一轮）扫描下单超 30 分钟仍 UNPAID 的订单，自动置为已取消并释放商品回在售。

### 管理端 /api/admin（全部要求管理员角色，非管理员 403）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/admin/stats` | 数据概览：用户/图书/订单计数、成交总额（已完成订单金额合计）、今日新增、近 7 天每日新增用户/订单趋势（缺数补零） |
| GET | `/api/admin/user/list` | 用户列表：keyword 模糊用户名/昵称、status 筛账号状态 |
| PUT | `/api/admin/user/ban/{id}` | 封禁用户：即时生效（登录与全部接口 403）；管理员账号不可封禁（403）；重复封幂等 |
| PUT | `/api/admin/user/unban/{id}` | 解封用户 |
| GET | `/api/admin/book/list` | 全量图书列表：keyword 模糊书名、status/category 筛选，含卖家昵称与状态文字 |
| PUT | `/api/admin/book/offline/{id}` | 下架违规图书：已售出或存在待付款/待自提订单时 400 提示先处理订单；重复下架幂等 |
| PUT | `/api/admin/book/online/{id}` | 恢复上架（已售出不可上架） |
| DELETE | `/api/admin/book/{id}` | 删除图书（逻辑删除；有未完成订单不可删） |
| GET | `/api/admin/order/list` | 全量订单列表：status 筛选 + orderNo 前缀查询，含买卖双方昵称 |
| PUT | `/api/admin/order/cancel/{id}` | 强制取消订单：仅待付款/待自提可取消（终态 400），同事务释放商品回在售 |

### 私信 /api/message（纯 MySQL 实现，前端轮询）

| 方法 | 路径 | 登录 | 说明 |
|---|---|---|---|
| POST | `/send` | 是 | 发私信（不能发自己；bookId 可选关联商品） |
| GET | `/conversations` | 是 | 会话列表：IF 归一化分组合并双向消息，MAX(id) 取最新，批量统计未读（一条聚合 SQL，无 N+1） |
| GET | `/chat/{otherUserId}` | 是 | 聊天记录（页内 id 正序，最新一页优先）；返回后自动标记已读（失败不影响返回） |
| GET | `/unread-count` | 是 | 未读总数（单条 COUNT，走 idx_to_read 覆盖索引，供轮询） |

## 数据库

`campus_book` 库，4 张表（详见 `sql/campus_book.sql`）：

- `user`：username 唯一，credit_score 默认 100，role 0普通用户/1管理员，status 1正常/0封禁，逻辑删除
- `book`：status 0下架/1在售/2已售出，version 乐观锁，联合索引 (status, category)
- `orders`：order_no 唯一，status 0待付款/1待自提/2已完成/3已取消，联合索引 (buyer_id, status)
- `message`：组合索引 (from_user_id,to_user_id)、(to_user_id,is_read)、create_time

## 项目结构

```
com.bx
├── common        Result / BusinessException / GlobalExceptionHandler
├── config        MybatisPlusConfig(分页) / MyMetaObjectHandler(填充) / WebMvcConfig(拦截器+缓存头静态映射)
├── controller    User / Book / Order / Message / File；admin/ 下 AdminStats / AdminUser / AdminBook / AdminOrder
├── dto           RegisterDTO / LoginDTO / UpdateUserDTO / UpdatePasswordDTO / BookPublishDTO / BookQueryDTO / BookUpdateDTO / OrderCreateDTO / MessageSendDTO
├── entity        User / Book / Orders / Message（TableLogic、填充、乐观锁说明见各类）
├── enums         OrderStatus（状态机：EnumSet 流转 + checkTransfer）
├── interceptor   JwtInterceptor（/api/** 拦截 + 每请求回查用户：封禁 403 / 注销 401）/ AdminInterceptor（/api/admin/** 校验 role=1）/ RateLimitInterceptor（login/register 每 IP 60s 10 次）
├── mapper        UserMapper / BookMapper(条件UPDATE扣减/释放/浏览量) / OrdersMapper / MessageMapper(聚合SQL) / AdminMapper(管理端聚合统计SQL)
├── service       UserService / BookService / OrderService / MessageService / AdminService
├── task          OrderExpireTask(每10分钟自动取消超时未付款订单)
├── util          JwtUtil / UserContext(ThreadLocal: userId + role)
└── vo            Result 分页与各业务 VO（UserVO/BookVO/BookDetailVO/MyBookVO/LoginVO/PageResult/OrderVO/OrderDetailVO/MessageVO/ConversationVO）；管理端 AdminUserVO/AdminBookVO/AdminOrderVO/AdminStatsVO/AdminCountVO/AdminDayCountVO
```

## 面向前端开发的对接要点

1. 所有响应先判 `code==200`，否则取 `msg` 展示
2. 登录后把 token 存本地，后续请求带 `Authorization: <token>`
3. 登录态接口在无 token/过期时返回 `{code:401}`，前端据此跳登录页
4. 下单时 409 表示并发被抢，可引导刷新列表
5. 私信采用轮询：页面持有会话列表时定期调 `/api/message/unread-count`，进聊天页调 `/chat/{peerId}` 会自动清未读
6. 图片上传返回的相对路径可直接拼在 `<img src>`（服务端已做静态映射）
7. 价格字段为字符串形式的小数（BigDecimal 序列化），展示时无需再格式化精度

## 已知事项

- user 表 username 唯一索引 + 逻辑删除并存：删除用户的用户名无法被重新注册
- 私信为轮询实现，如需实时推送，后续可平滑升级 WebSocket（表结构不变）
- `/uploads/**` 带 `Cache-Control: max-age=31536000, public`（文件名 UUID 不可变）；本地开发改图后如见旧图，强刷即可
- 登录/注册限流为单机内存实现（每 IP 60s 10 次），重启即清零；多实例部署需换集中式存储
