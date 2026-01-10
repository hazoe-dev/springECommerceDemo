# UUID

Use UUID for generating orderID that represents on UI side.
```shell
E:\>jshell
|  Welcome to JShell -- Version 11.0.18
|  For an introduction type: /help intro

jshell> import java.util.UUID;

jshell> System.out.println(UUID.randomUUID());
4fe761cd-3fea-4817-a55d-df2552ed7887

jshell> System.out.println(UUID.randomUUID().toString().substring(0,8).toUpperCase());
7A4CC30D

jshell>
```

## Tổng quan

UUID trong Java là một chủ đề **rất hay gặp trong project thực tế** 
(Spring Boot, microservices, distributed system). 

---

## 1. UUID là gì?

**UUID (Universally Unique Identifier)** là một định danh **128-bit**, được thiết kế để:

* **Gần như không bao giờ trùng**
* Sinh ra **không cần trung tâm cấp phát** (không cần DB, không cần sequence)

Ví dụ:

```
550e8400-e29b-41d4-a716-446655440000
```

👉 Xác suất trùng thấp đến mức có thể **bỏ qua trong thực tế**.

---

## 2. UUID trong Java

### Class chính

```java
import java.util.UUID;
```

### Tạo UUID phổ biến nhất

```java
UUID uuid = UUID.randomUUID();
```

---

## 3. Các version của UUID 

| Version | Cách tạo        | Đặc điểm      | Dùng khi nào       |
| ------- | --------------- | ------------- | ------------------ |
| **v1**  | Timestamp + MAC | Có thứ tự     | ❌ Lộ info, ít dùng |
| **v2**  | DCE Security    | Hiếm          | ❌                  |
| **v3**  | MD5(name)       | Deterministic | ⚠️ Legacy          |
| **v4**  | Random          | Phổ biến nhất | ✅ **90% project**  |
| **v5**  | SHA-1(name)     | Deterministic | 🔥 Business key    |

👉 `UUID.randomUUID()` = **UUID v4**

---

## 4. UUID v4 hoạt động thế nào?

* Random 122 bits (trừ bit version & variant)
* Số lượng có thể sinh:

```
2^122 ≈ 5.3 × 10^36
```

➡️ Sinh **1 tỷ UUID / giây trong 100 năm** vẫn chưa lo trùng.

---

## 5. Dùng UUID làm ID trong JPA / Hibernate

### Entity ví dụ

```java
@Entity
public class Order {

    @Id
    @GeneratedValue
    private UUID id;

    private String customerName;
}
```

Hibernate tự map sang DB (Postgres / MySQL)

---

### Hoặc chủ động sinh

```java
@Id
private UUID id;

@PrePersist
void prePersist() {
    if (id == null) {
        id = UUID.randomUUID();
    }
}
```

---

## 6. UUID trong Database – cần biết!

### PostgreSQL (RẤT TỐT)

```sql
id UUID PRIMARY KEY
```

* Native UUID
* Index tốt
* Storage: **16 bytes**

### MySQL

* Không có UUID native
* Hay dùng:

```sql
CHAR(36)
```

hoặc

```sql
BINARY(16)   -- tốt nhất
```

👉 **Best practice MySQL**:

```sql
BINARY(16)
```

---

## 7. UUID vs Long (Auto Increment)

| Tiêu chí     | UUID       | Long |
| ------------ | ---------- | ---- |
| Phân tán     | ✅          | ❌    |
| Không cần DB | ✅          | ❌    |
| Dễ đoán      | ❌          | ✅    |
| URL public   | ✅          | ❌    |
| Performance  | ❌ chậm hơn | ✅    |
| Index        | ❌          | ✅    |

---

### Khi nào nên dùng UUID

✅ Microservices  
✅ Public API  
✅ Object expose ra URL  
✅ Offline sync  
✅ Event sourcing  

### Khi **không** nên dùng UUID

❌ Table lớn, query nặng  
❌ Join nhiều  
❌ Performance cực cao  
❌ Log/audit nội bộ  

---

## 8. Vấn đề hiệu năng (quan trọng)

UUID v4:

* **Random hoàn toàn**
* Gây **index fragmentation**
* Insert chậm hơn auto-increment

### Giải pháp:

* UUID **time-ordered**
* UUID v7 (RFC 4122 draft → phổ biến dần)

---

## 9. UUID v7 – xu hướng mới 🔥

UUID v7:

* Time-based
* Vẫn unique
* Index-friendly

Java (Java 21+ hoặc lib):

```java
UUID uuid = UuidCreator.getTimeOrderedEpoch();
```

👉 Nếu DB lớn → **UUID v7 > v4**

---

## 10. UUID trong REST API

### URL

```
GET /api/orders/550e8400-e29b-41d4-a716-446655440000
```

### Controller

```java
@GetMapping("/{id}")
public Order get(@PathVariable UUID id) {
    return service.findById(id);
}
```

Spring tự parse String → UUID

---

## 11. equals & hashCode với UUID (😉)

```java
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Order {

    @EqualsAndHashCode.Include
    private UUID id;
}
```

⚠️ **Chỉ dùng UUID khi đã immutable**

* UUID **OK**
* Nhưng id = null trước persist → cẩn thận khi dùng HashSet

---

## 12. Best Practices SUMMARY

✅ Dùng `UUID` type thay vì `String`  
✅ Dùng **PostgreSQL UUID native** nếu có thể  
✅ API public → UUID  
✅ DB lớn → UUID v7  
❌ Không dùng UUID cho table join-heavy  
❌ Không dùng UUID v4 cho index write-heavy  

---



