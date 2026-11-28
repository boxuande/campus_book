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

1. 建库建表：执行 `sql/campus_book.sql`（含 4 张表 + 索引）
2. 修改 `src/main/resources/application.yaml` 中的 MySQL 密码
3. 启动：`mvn spring-boot:run`，端口 8080
4. 静态资源：上传的图片存 `./uploads/<日期>/<uuid>.<ext>`，经 `/uploads/**` 映射可直接访问

### 关键配置（application.yaml）

| 配置项 | 说明 |
|---|---|
| `spring.datasource.password` | MySQL 密码 |
| `jwt.secret` | JWT 签名密钥（HS 族，长度须 ≥32 字节） |
| `jwt.expire-days` | token 有效期（默认 7 天） |
| `file.upload-path` | 图片存储根目录（默认 `./uploads`） |
| `spring.servlet.multipart.max-file-size` | 上传上限 10MB（业务层再限 5MB） |

## 统一约定

- **返回体** `Result<T>`：`{ code, msg, data }`；HTTP 状态码恒为 200，业务成败看 `code`
  - 200 成功 / 400 参数或业务错 / 401 未登录 / 403 无权限 / 409 并发冲突 / 500 服务器错
- **登录态**：请求头 `Authorization` 携带 token（兼容裸 token 与 `Bearer ` 前缀）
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
| POST | `/login` | 否 | 登录，返回 token + 用户信息（不含密码） |
| GET | `/me` | 是 | 当前登录用户信息 |

### 文件 /api/file

| 方法 | 路径 | 登录 | 说明 |
|---|---|---|---|
| POST | `/upload` | 是 | 图片上传，仅 jpg/jpeg/png ≤5MB，返回 `/uploads/<日期>/<uuid>.<ext>` |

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

### 私信 /api/message（纯 MySQL 实现，前端轮询）

| 方法 | 路径 | 登录 | 说明 |
|---|---|---|---|
| POST | `/send` | 是 | 发私信（不能发自己；bookId 可选关联商品） |
| GET | `/conversations` | 是 | 会话列表：IF 归一化分组合并双向消息，MAX(id) 取最新，批量统计未读（一条聚合 SQL，无 N+1） |
| GET | `/chat/{otherUserId}` | 是 | 聊天记录（页内 id 正序，最新一页优先）；返回后自动标记已读（失败不影响返回） |
| GET | `/unread-count` | 是 | 未读总数（单条 COUNT，走 idx_to_read 覆盖索引，供轮询） |

## 数据库

`campus_book` 库，4 张表（详见 `sql/campus_book.sql`）：

- `user`：username 唯一，credit_score 默认 100，逻辑删除
- `book`：status 0下架/1在售/2已售出，version 乐观锁，联合索引 (status, category)
- `orders`：order_no 唯一，status 0待付款/1待自提/2已完成/3已取消，联合索引 (buyer_id, status)
- `message`：组合索引 (from_user_id,to_user_id)、(to_user_id,is_read)、create_time

## 项目结构

```
com.bx
├── common        Result / BusinessException / GlobalExceptionHandler
├── config        MybatisPlusConfig(分页) / MyMetaObjectHandler(填充) / WebMvcConfig(拦截器+静态映射)
├── controller    User / Book / Order / Message / File / Test(验收占位)
├── dto           RegisterDTO / LoginDTO / BookPublishDTO / BookQueryDTO / BookUpdateDTO / OrderCreateDTO / MessageSendDTO
├── entity        User / Book / Orders / Message（TableLogic、填充、乐观锁说明见各类）
├── enums         OrderStatus（状态机：EnumSet 流转 + checkTransfer）
├── interceptor   JwtInterceptor（/api/** 拦截，login/register/book 列表详情 放行）
├── mapper        UserMapper / BookMapper(条件UPDATE扣减/释放/浏览量) / OrdersMapper / MessageMapper(聚合SQL)
├── service       UserService / BookService / OrderService / MessageService
├── util          JwtUtil / UserContext(ThreadLocal)
└── vo            Result 分页与各业务 VO（UserVO/BookVO/BookDetailVO/MyBookVO/LoginVO/PageResult/OrderVO/OrderDetailVO/MessageVO/ConversationVO）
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

- `TestController`（/test/exception）为后端验收占位，前端联调前可删除
- user 表 username 唯一索引 + 逻辑删除并存：删除用户的用户名无法被重新注册
- 私信为轮询实现，如需实时推送，后续可平滑升级 WebSocket（表结构不变）
