Full-text search
---

### 1️⃣ Full-text search là gì? 

> **Full-text search là cách PostgreSQL tìm kiếm theo “từ có nghĩa”, bằng cách chuẩn hóa text thành vector và search trên vector đó, không search trực tiếp trên text.**

---

### 2️⃣ Concepts

#### 🔹 Text search configuration

* Ví dụ: `english`, `simple`
* Quy định **cách chuẩn hóa text**
* ⚠️ Phải dùng **1 config duy nhất**

---

#### 🔹 Token

* Từ sau khi tách khỏi câu

---

#### 🔹 Lexeme ⭐

* Dạng gốc của token
* Thứ **thực sự được lưu & so sánh**

```
headphones → headphon
```

---

#### 🔹 Stop words

* Từ vô nghĩa bị loại (`the`, `for`, `is`)

---

#### 🔹 `tsvector`

* Text đã được chuẩn hóa
* Dùng để **lưu + index**

---

#### 🔹 `tsquery`

* Keyword search đã chuẩn hóa

---

#### 🔹 `@@`

* Toán tử so:

```
tsvector @@ tsquery
```

---

### 3️⃣ How PostgreSQL full-text search works (standard flow)

```
TEXT (name, desc)
   ↓ to_tsvector(config)
TSVECTOR (lexeme)
   ↓ GIN INDEX
SEARCH keyword
   ↓ to_tsquery(config)
TSQUERY
   ↓ @@
RESULT
```

👉 **Chuẩn hóa lúc lưu = chuẩn hóa lúc search**

---

### 4️⃣ `simple` vs `english` 

|                   | simple | english |
| ----------------- | ------ | ------- |
| Lowercase         | ✅      | ✅       |
| Stop words        | ❌      | ✅       |
| Stemming          | ❌      | ✅       |
| Search theo nghĩa | ❌      | ✅       |

👉 **Không được trộn**

---

### 5️⃣ Khi nào vector được cập nhật?

👉 **KHÔNG tự động**

Chỉ update khi:

* INSERT / UPDATE **và**
* bạn dùng:

    * **trigger**, hoặc
    * **generated column**

---

### 6️⃣ 2 cách thiết kế CHUẨN

#### ✅ Cách 1 (khuyên dùng – Postgres ≥ 12)

```sql
search_vector tsvector
GENERATED ALWAYS AS (to_tsvector('english', ...)) STORED
```

* ❌ Không trigger
* ✅ Tự sync

---

#### ✅ Cách 2 (cũ nhưng OK)

* `tsvector` thường
* Trigger `BEFORE INSERT OR UPDATE`

---

⚠️ **KHÔNG bao giờ dùng cả 2 cùng lúc**

---

### 7️⃣ Cách search chuẩn

```sql
WHERE search_vector @@ plainto_tsquery('english', :keyword)
```

Hoặc:

```sql
websearch_to_tsquery('english', :keyword)
```

---

### 8️⃣ Index (bắt buộc)

```sql
CREATE INDEX idx_product_search
ON product USING GIN(search_vector);
```

---

### 9️⃣ Ưu / Nhược điểm

#### ✅ Ưu điểm

* Search theo nghĩa
* Rất nhanh
* Không phân biệt hoa thường
* Có ranking

#### ❌ Nhược điểm

* Không search substring (`iph`)
* Không chịu typo
* Phụ thuộc ngôn ngữ

---

### 🔟 Những lỗi chết người cần tránh

❌ Trộn `simple` và `english`  
❌ Quên index  
❌ Vector không được update  
❌ Dùng trigger + generated column  
❌ Search trên text thay vì vector  

---

## 🧠 Summary

> **PostgreSQL full-text search không tìm trên text, mà tìm trên vector đã được chuẩn hóa – và mọi thứ chỉ đúng khi chuẩn hóa lúc lưu và lúc search giống hệt nhau.**

---


