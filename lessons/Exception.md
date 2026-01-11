# Exception trong Java

## 1. Exception là gì?

**Exception** là lỗi xảy ra **trong lúc chương trình đang chạy (runtime)** làm luồng xử lý bị gián đoạn.

Ví dụ:

```java
int a = 10 / 0; // ArithmeticException
```

---

## 2. Phân loại Exception trong Java

### 2.1 Checked Exception

👉 **Bắt buộc phải xử lý** (try–catch hoặc throws)

Ví dụ:

* `IOException`
* `SQLException`

```java
public void readFile() throws IOException {
    FileReader reader = new FileReader("test.txt");
}
```

---

### 2.2 Unchecked Exception (RuntimeException)

👉 **Không bắt buộc xử lý**, thường là lỗi logic

Ví dụ:

* `NullPointerException`
* `IllegalArgumentException`
* `IndexOutOfBoundsException`

```java
String s = null;
s.length(); // NullPointerException
```

---

### 2.3 Error (KHÔNG nên catch)

👉 Lỗi nghiêm trọng của JVM

Ví dụ:

* `OutOfMemoryError`
* `StackOverflowError`

---

## 3. try – catch – finally

### 3.1 Cấu trúc cơ bản

```java
try {
    int result = 10 / 0;
} catch (ArithmeticException e) {
    System.out.println("Lỗi chia cho 0");
} finally {
    System.out.println("Luôn chạy");
}
```

---

### 3.2 Nhiều catch

```java
try {
    // code
} catch (NullPointerException e) {
} catch (Exception e) {
}
```

⚠️ **catch cụ thể → catch tổng quát**

---

### 3.3 Multi-catch (Java 7+)

```java
catch (IOException | SQLException e) {
    log.error(e.getMessage());
}
```

---

## 4. throw vs throws

### 4.1 throw (ném exception)

```java
if (age < 18) {
    throw new IllegalArgumentException("Age must be >= 18");
}
```

---

### 4.2 throws (khai báo có thể ném)

```java
public void save() throws SQLException {
}
```

---

## 5. Custom Exception (rất hay dùng trong project)

### 5.1 Tạo custom exception

```java
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
```

---

### 5.2 Dùng custom exception

```java
Product product = productRepo.findById(id)
    .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
```

---

## 6. Exception trong Spring Boot (BEST PRACTICE)

### 6.1 Không try–catch trong service lung tung ❌

```java
// KHÔNG NÊN
try {
    repo.save(entity);
} catch (Exception e) {
    return null;
}
```

---

### 6.2 Dùng @ControllerAdvice để xử lý tập trung ✅

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<String> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ex.getMessage());
    }
}
```

---

## 7. Khi nào nên dùng loại exception nào?

| Tình huống             | Exception                   |
| ---------------------- | --------------------------- |
| Validate input         | `IllegalArgumentException`  |
| Không tìm thấy dữ liệu | `ResourceNotFoundException` |
| Vi phạm business rule  | `BusinessException`         |
| Lỗi DB                 | `DataAccessException`       |
| Lỗi hệ thống           | `RuntimeException`          |

---

## 8. Best Practices khi dùng Exception

✅ **NÊN**

* Throw exception sớm (fail-fast)
* Dùng RuntimeException cho business
* Message rõ ràng
* Log tại 1 chỗ (Global handler)

❌ **KHÔNG NÊN**

* Catch rồi nuốt lỗi
* Dùng Exception chung chung
* Dùng exception cho flow control

---

## 9. Ví dụ hoàn chỉnh (Service → Controller)

```java
// Service
public Product getProduct(Long id) {
    return repo.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Product " + id + " not found"));
}
```

```java
// Global handler
@ExceptionHandler(ResourceNotFoundException.class)
public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex) {
    return ResponseEntity.status(404)
        .body(new ApiError(404, ex.getMessage()));
}
```

---

## 10. Tóm tắt nhanh

* `throw` → ném lỗi
* `throws` → khai báo
* Checked → bắt buộc xử lý
* Runtime → business logic
* Spring Boot → **ControllerAdvice + Custom Exception**

---

## 👉`@ExceptionHandler`

Trong Spring Service:

* ❌ Không cần `try-catch`
* ❌ Không cần `throws`
  **KHÔNG phải vì có `@ExceptionHandler`**  
  👉 mà vì bạn đang dùng **RuntimeException**

`@ExceptionHandler` **chỉ là nơi “đón” exception**, **không phải lý do** khiến bạn không cần `try-catch`.

---

## 1. Vì sao Service KHÔNG cần `throws`?

### Java rule cốt lõi:

| Loại exception    | Có cần `throws` không |
| ----------------- | --------------------- |
| Checked Exception | ✅ Bắt buộc            |
| RuntimeException  | ❌ Không cần           |

### Spring Service thường:

```java
throw new ResourceNotFoundException("Product not found");
```

```java
public class ResourceNotFoundException extends RuntimeException
```

➡️ **RuntimeException ⇒ không cần `throws`**

📌 Đây là **quyết định thiết kế của Spring**, không phải magic.

---

## 2. Vì sao Service KHÔNG cần try–catch?

### ❌ Cách sai (nuốt lỗi)

```java
try {
    repo.save(entity);
} catch (Exception e) {
    return null;
}
```

→ Controller không biết có lỗi
→ Client nhận response sai
→ Debug cực khổ

---

### ✅ Cách đúng (ném lên trên)

```java
public Product getProduct(Long id) {
    return repo.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Not found"));
}
```

➡️ Service **chỉ chịu trách nhiệm business**  
➡️ Không xử lý HTTP, không format response

---

## 3. Vai trò THẬT sự của `@ExceptionHandler`

### Luồng xử lý thực tế:

```
Service
  ↓ (throw RuntimeException)
Controller
  ↓ (không catch)
DispatcherServlet
  ↓
@ControllerAdvice
  ↓
@ExceptionHandler
  ↓
HTTP Response
```

👉 `@ExceptionHandler` **KHÔNG làm cho exception “biến mất”**  
👉 Nó chỉ **mapping exception → HTTP response**

---

## 4. Nếu KHÔNG có `@ExceptionHandler` thì sao?

```java
throw new ResourceNotFoundException("Product not found");
```

➡️ Spring trả về:

```
500 Internal Server Error
Whitelabel Error Page
```

👉 Có nghĩa là:

* Service **vẫn không cần try-catch**
* Nhưng **response xấu**

---

## 5. Khi nào Service CẦN try–catch?

### 5.1 Convert exception (RẤT hay dùng)

```java
try {
    repo.save(order);
} catch (DataIntegrityViolationException e) {
    throw new BusinessException("Email already exists");
}
```

👉 **Bắt để đổi nghĩa business**

---

### 5.2 External service (API, Kafka, File…)

```java
try {
    paymentGateway.pay();
} catch (TimeoutException e) {
    throw new PaymentFailedException("Payment timeout");
}
```

---

## 6. Khi nào Service CẦN `throws`?

### Gần như **KHÔNG BAO GIỜ** trong Spring Boot

❌ Không nên:

```java
public void save() throws SQLException
```

✅ Nên:

```java
throw new DatabaseException("Cannot save order");
```

Spring đã wrap sẵn:

* `SQLException` → `DataAccessException` (Runtime)

---

## 7. Tóm lại (cực quan trọng)

| Câu hỏi                             | Trả lời                             |
| ----------------------------------- | ----------------------------------- |
| Vì sao Service không cần try-catch? | Vì **ném RuntimeException**         |
| Vì sao không cần throws?            | RuntimeException **không bắt buộc** |
| `@ExceptionHandler` dùng làm gì?    | Mapping exception → HTTP            |
| Service có biết HTTP không?         | ❌ Không                             |
| Ai xử lý lỗi cho client?            | `@ControllerAdvice`                 |

---

## 8. Một câu để nhớ cả đời 😄

> **Service throw – ControllerAdvice handle – Controller clean**

---
