
# Optimistic Locking & Pessimistic Locking trong Spring Data JPA

## 1. Tổng quan
- **Optimistic Locking (`@Version`)**: không khóa DB, phát hiện xung đột khi commit
- **Pessimistic Locking (`@Lock(PESSIMISTIC_WRITE)`)**: khóa row ngay khi đọc

➡️ Hệ thống thực tế **ưu tiên Optimistic Locking** vì performance & scalability

---

## 2. @Version (Optimistic Locking)

### 2.1 Khai báo
```java
@Entity
public class Product {

    @Id
    private Long id;

    private int stock;

    @Version
    private Long version;
}
````

### 2.2 Cách hoạt động

#### Read

```sql
SELECT id, stock, version FROM product WHERE id = 1;
```

* Không lock
* Nhiều transaction đọc song song

#### Update

```sql
UPDATE product
SET stock = ?, version = version + 1
WHERE id = ? AND version = 3;
```

➡️ Chỉ update thành công nếu `version` **chưa bị thay đổi**

---

### 2.3 Khi có xung đột

* Update không ảnh hưởng row nào
* **Hibernate** ném `OptimisticLockException`
* Transaction rollback

---

### 2.4 Đặc điểm

| Ưu điểm         | Nhược điểm  |
| --------------- | ----------- |
| Không lock DB   | Có thể fail |
| Scale tốt       | Cần retry   |
| Performance cao |             |

---

### 2.5 Retry pattern (best practice)

```java
@Transactional
public void updateStock(Long productId, int qty) {

    int retry = 0;

    while (true) {
        try {
            Product p = repo.findById(productId).orElseThrow();

            if (p.getStock() < qty) {
                throw new RuntimeException("Out of stock");
            }

            p.setStock(p.getStock() - qty);
            return;

        } catch (OptimisticLockException e) {
            if (++retry > 3) {
                throw e;
            }
        }
    }
}
```

---

## 3. PESSIMISTIC_WRITE (Pessimistic Locking)

### 3.1 Khai báo

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT p FROM Product p WHERE p.id = :id")
Optional<Product> findByIdForUpdate(Long id);
```

### 3.2 SQL thực tế

```sql
SELECT * FROM product WHERE id = ? FOR UPDATE;
```

### 3.3 Đặc điểm

| Ưu              | Nhược            |
| --------------- | ---------------- |
| Không oversell  | Block request    |
| Không retry     | Performance thấp |
| Consistency cao | Dễ nghẽn         |

---

## 4. Performance so sánh

| Tiêu chí  | Optimistic | Pessimistic |
| --------- | ---------- | ----------- |
| Lock DB   | ❌          | ✅           |
| Song song | ✅          | ❌           |
| TPS       | Cao        | Thấp        |
| Scale     | Tốt        | Kém         |

---

## 5. Atomic SQL (giải pháp tốt nhất cho stock)

```sql
UPDATE product
SET stock = stock - :qty
WHERE id = :id AND stock >= :qty;
```

* 1 câu SQL
* Không lock lâu
* Scale rất tốt
* Khó áp dụng business phức tạp

---

## 6. Khi nào dùng cái gì?

### Nên dùng @Version

* CRUD thông thường
* Update profile
* Order status
* Admin update

### Nên dùng Atomic SQL

* Inventory nóng
* Flash sale
* Stock lớn

### Nên dùng PESSIMISTIC_WRITE

* Money
* Payment
* Inventory cực kỳ quan trọng

---

## 7. Rule vàng

* Transaction **càng ngắn càng tốt**
* Không call API ngoài khi giữ lock
* Retry tối đa 2–3 lần với optimistic lock
* Không lạm dụng pessimistic lock

---

## 8. Ghi nhớ 1 câu

> Optimistic Locking = **fail fast, scale tốt**  
> Pessimistic Locking = **khóa trước cho chắc, chậm hơn**  

---

Câu hỏi này là **đúng “điểm đau” của hệ thống thật** 👍
Mình trả lời **rõ ràng – không nước đôi** và kèm **rule chọn giải pháp**.

---

# 👉 **Cập nhật số lượng sản phẩm (stock)** trong hệ thống thực tế:

| Trường hợp                                            | Giải pháp nên dùng                               |
| ----------------------------------------------------- | ------------------------------------------------ |
| Stock **bị tranh chấp cao** (order nhiều, flash sale) | ✅ **Atomic SQL (`UPDATE ... WHERE stock >= ?`)** |
| Stock **tranh chấp thấp / business phức tạp**         | ✅ **`@Version` (Optimistic Lock)**               |
| Tiền / tồn kho cực kỳ quan trọng, ít request          | ⚠️ `PESSIMISTIC_WRITE` (hạn chế)                 |

➡️ **90% hệ thống lớn KHÔNG dùng @Version cho stock nóng**

---

# 1. Vì sao KHÔNG nên dùng @Version cho stock nóng?

### Ví dụ flash sale

* 1000 request / giây
* 1 product
* stock = 10

Với `@Version`:

* 1 request thành công
* 999 request → `OptimisticLockException`
* Retry → lại fail → **storm retry**

💥 **DB & app đều mệt**

---

# 2. Giải pháp TỐT NHẤT: Atomic SQL (chuẩn production)

### SQL chuẩn

```sql
UPDATE product
SET stock = stock - :qty
WHERE id = :id
  AND stock >= :qty;
```

### Ý nghĩa

* ❌ Không oversell
* ❌ Không lock lâu
* ❌ Không retry
* ✅ 1 round-trip DB
* ✅ Scale rất tốt

---

### Spring Data JPA implementation

```java
@Modifying
@Query("""
    UPDATE Product p
    SET p.stock = p.stock - :qty
    WHERE p.id = :id AND p.stock >= :qty
""")
int decreaseStock(@Param("id") Long id, @Param("qty") int qty);
```

### Service

```java
@Transactional
public void placeOrder(Long productId, int qty) {
    int updated = productRepo.decreaseStock(productId, qty);

    if (updated == 0) {
        throw new RuntimeException("Out of stock");
    }
}
```

📌 **`updated == 1` → OK**
📌 **`updated == 0` → hết hàng**

---

# 3. Khi nào nên dùng @Version cho stock?

✅ Stock **ít tranh chấp**
✅ Update không quá thường xuyên
✅ Có logic phức tạp quanh stock

```java
@Version
private Long version;
```

* retry 1–2 lần là đủ.

---

# 4. Khi nào mới dùng PESSIMISTIC_WRITE?

⚠️ RẤT HẠN CHẾ

Dùng khi:

* Stock = 1 (vé cuối)
* Business **không chấp nhận retry**
* Số request thấp

❌ Không dùng cho flash sale

---

# 5. So sánh nhanh 3 cách (để quyết)

| Tiêu chí    | Atomic SQL | @Version | Pessimistic |
| ----------- | ---------- | -------- | ----------- |
| Performance | ⭐⭐⭐⭐⭐      | ⭐⭐⭐⭐     | ⭐           |
| Scale       | ⭐⭐⭐⭐⭐      | ⭐⭐⭐⭐     | ⭐           |
| Oversell    | ❌          | ❌        | ❌           |
| Retry       | ❌          | ✅        | ❌           |
| Độ phức tạp | Trung      | Thấp     | Thấp        |

---

# 6. Rule thực tế để nhớ

> **Stock = số học → dùng SQL**  
> **Business logic = object → dùng JPA**

---

# 7. Gợi ý kiến trúc thực tế (bonus)

### Hệ lớn:

* Atomic SQL để trừ stock
* Event (Kafka) sync sang read model
* Cache (Redis) cho read

---
# `@Modifying` 
- Là annotation trong **Spring Data JPA** dùng để
**đánh dấu một query KHÔNG phải SELECT**, mà là **UPDATE / DELETE / INSERT**.

Nói ngắn gọn:

> ❗ Nếu dùng `@Query` để **UPDATE / DELETE** mà **không có `@Modifying` 
> → query sẽ KHÔNG chạy**

---

# 1. Vì sao cần `@Modifying`?

Mặc định, Spring Data JPA **nghĩ rằng mọi `@Query` là SELECT**.

Ví dụ ❌ SAI:

```java
@Query("UPDATE Product p SET p.stock = p.stock - :qty WHERE p.id = :id")
int decreaseStock(Long id, int qty);
```

➡️ Runtime error:

```
InvalidDataAccessApiUsageException
```

---

# 2. Cách dùng ĐÚNG

```java
@Modifying
@Query("""
    UPDATE Product p
    SET p.stock = p.stock - :qty
    WHERE p.id = :id AND p.stock >= :qty
""")
int decreaseStock(@Param("id") Long id, @Param("qty") int qty);
```

➡️ Spring hiểu:

* Đây là **DML**
* Không map kết quả về entity
* Trả về **số row bị ảnh hưởng**

---

# 3. @Modifying làm những gì?

### 1️⃣ Báo cho Spring Data

> “Đây là UPDATE / DELETE, đừng expect result set”

---

### 2️⃣ Cho phép return `int`

```java
int rows = decreaseStock(...);
```

* `0` → không update được
* `1` → update thành công

---

### 3️⃣ Không trigger dirty checking

❗ Query này **bỏ qua EntityManager cache**

➡️ DB update **trực tiếp**

---

# 4. @Modifying + @Transactional (bắt buộc)

### ❌ SAI (rất hay gặp)

```java
@Modifying
@Query("UPDATE Product p SET p.stock = p.stock - 1 WHERE p.id = :id")
int decreaseStock(Long id);
```

➡️ Có thể **không commit**

---

### ✅ ĐÚNG

```java
@Transactional
@Modifying
@Query("UPDATE Product p SET p.stock = p.stock - 1 WHERE p.id = :id")
int decreaseStock(Long id);
```

📌 Hoặc:

* `@Transactional` ở **Service layer** (best practice)

---

# 5. clearAutomatically & flushAutomatically

```java
@Modifying(clearAutomatically = true, flushAutomatically = true)
```

### flushAutomatically

* Flush pending changes trước khi chạy query

### clearAutomatically

* Clear persistence context sau khi chạy
* Tránh dữ liệu stale trong EntityManager

📌 **Nên dùng khi update stock**

---

# 6. Khi nào NÊN dùng @Modifying?

✅ Atomic update (stock, counter, view count)  
✅ Bulk update  
✅ Performance critical  
✅ Tránh optimistic/pessimistic lock  

---

# 7. Khi nào KHÔNG nên dùng?

❌ Update entity phức tạp  
❌ Cần trigger entity lifecycle  
❌ Cần @Version auto increment  

---

# 8. So sánh với cách update bằng Entity

| Cách           | @Modifying | Entity update |
| -------------- | ---------- | ------------- |
| Dirty checking | ❌          | ✅             |
| @Version       | ❌          | ✅             |
| Performance    | 🚀         | 🐢            |
| Business logic | Ít         | Nhiều         |

---

# 9. Ghi nhớ 1 câu

> **`@Modifying` = bật chế độ DML cho `@Query`**

---
# 👍`clearAutomatically` & `flushAutomatically` 
- Là **2 flag rất quan trọng nhưng hay bị bỏ qua** 
khi dùng `@Modifying`. Nếu hiểu sai → **bug rất khó tìm**.

---

# 1. Trước hết: Persistence Context (PC) là gì?

👉 **Persistence Context = bộ nhớ cache cấp 1 của JPA (EntityManager)**

* Entity được load → nằm trong PC
* JPA **ưu tiên đọc từ PC**, không đọc DB
* PC **KHÔNG tự biết** bạn vừa chạy SQL update trực tiếp

📌 `@Modifying` **update thẳng DB**, **bỏ qua PC**

---

# 2. `flushAutomatically = true`

### ❓ Nó làm gì?

👉 **Flush tất cả thay đổi đang pending trong PC 
xuống DB trước khi chạy query @Modifying**

---

### ❌ Vấn đề nếu KHÔNG flush

```java
@Transactional
public void placeOrder() {

    Product p = repo.findById(1L).get();
    p.setPrice(new BigDecimal("100")); // chưa flush

    productRepo.decreaseStock(1L, 1); // @Modifying query
}
```

➡️ DB flow (KHÔNG flush):

1. `decreaseStock` chạy trước
2. DB update stock
3. Cuối transaction mới flush `price`

⚠️ **Thứ tự update bị đảo**  
⚠️ Có thể vi phạm constraint / logic

---

### ✅ Có flushAutomatically

```java
@Modifying(flushAutomatically = true)
```

➡️ JPA:

1. Flush toàn bộ dirty entity
2. Chạy query @Modifying

📌 **An toàn hơn**

---

### 👉 Khi nào nên bật `flushAutomatically`?

✅ Trong transaction có:

* Update entity bằng JPA
* Rồi chạy `@Modifying`

---

# 3. `clearAutomatically = true`

### ❓ Nó làm gì?

👉 **Clear toàn bộ Persistence Context sau khi chạy query**

➡️ Mọi entity đang managed → detached

---

### ❌ Bug kinh điển nếu KHÔNG clear

```java
@Transactional
public void test() {

    Product p = repo.findById(1L).get(); // stock = 10 (PC)

    productRepo.decreaseStock(1L, 1); // DB stock = 9

    System.out.println(p.getStock()); // ❌ vẫn 10
}
```

⚠️ **Dữ liệu stale**  
➡️ Logic phía sau dùng sai stock

---

### ✅ Có clearAutomatically

```
@Modifying(clearAutomatically = true)
```

➡️ PC bị clear  
➡️ Lần đọc tiếp theo → query DB

---

### 👉 Khi nào nên bật `clearAutomatically`?

✅ Khi:

* Sau `@Modifying`
* Vẫn dùng entity trong cùng transaction

❌ Không bật nếu:

* Transaction kết thúc ngay
* Không đọc entity nữa

---

# 4. Kết hợp chuẩn nhất (BEST PRACTICE)

```java
@Modifying(
    flushAutomatically = true,
    clearAutomatically = true
)
@Query("""
    UPDATE Product p
    SET p.stock = p.stock - :qty
    WHERE p.id = :id AND p.stock >= :qty
""")
int decreaseStock(Long id, int qty);
```

📌 **Chuẩn production cho stock / counter**

---

# 5. Timeline so sánh (rất quan trọng)

### ❌ Không flush / không clear

```
PC: stock = 10
DB: stock = 10

@Modifying → DB stock = 9

PC: stock = 10 ❌
```

---

### ✅ flush + clear

```
flush → DB sync
@Modifying → DB stock = 9
clear → PC rỗng
```

---

# 6. Rule nhớ nhanh

| Flag               | Giải quyết vấn đề    |
| ------------------ | -------------------- |
| flushAutomatically | Thứ tự & consistency |
| clearAutomatically | Tránh dữ liệu stale  |

---

# 7. Kết luận

> **`@Modifying` = SQL trực tiếp → phải tự lo sync PC**

---

