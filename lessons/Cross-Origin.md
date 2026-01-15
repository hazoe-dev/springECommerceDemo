# Cross-Origin (CORS)
Cross-Origin (**CORS**) 
là chủ đề **rất hay bị dùng sai** trong dự án Spring, 
nên mình tóm lại theo hướng **“bắt buộc phải nắm để không cấu hình nhầm”**, kèm **ngữ cảnh Spring / Spring Security** nhé.
- **CORS - Cross-Origin Resource Sharing**: là cơ chế của trình duyệt cho phép hoặc chặn web page 
ở một origin truy cập tài nguyên ở origin khác, dựa trên các HTTP headers do server trả về.

---

## 1. Cross-Origin là gì 

**Cross-Origin = khác Origin**

> Origin = `scheme + host + port`

Ví dụ:

* `http://localhost:3000`
* `http://localhost:8080`

→ **KHÁC origin** vì khác port ❌

---

### CORS không phải là bảo mật phía server

⚠️ **Điểm cực kỳ quan trọng**

* CORS là **cơ chế bảo vệ của browser**
* Server **chỉ khai báo cho browser biết**:  
  “Request từ origin này có được phép đọc response hay không”

➡️ **Postman / curl / backend → backend không bị CORS chặn**

---

## 2. Khi nào CORS xảy ra?

Chỉ xảy ra khi:

1. **Request từ browser**
2. **Origin khác**
3. **Browser phát hiện cần kiểm tra CORS**

---

### 2 loại request

### 🔹 Simple Request (ít bị để ý nhưng vẫn cần hiểu)

Điều kiện:

* Method: `GET`, `POST`, `HEAD`
* Headers giới hạn (`Content-Type` đơn giản)
* Không có credentials phức tạp

➡️ Browser **gửi request thẳng**  
➡️ Server **trả header `Access-Control-Allow-Origin`**

---

### 🔹 Preflight Request (quan trọng nhất)

Khi:

* `PUT`, `DELETE`, `PATCH`
* `Content-Type: application/json`
* Có `Authorization` header
* Có credentials

➡️ Browser gửi **OPTIONS request trước**  
➡️ Nếu **OPTIONS fail → request chính không bao giờ được gửi**

⚠️ **Rất nhiều bug Spring Security nằm ở đây**

---

## 3. Những CORS headers BẮT BUỘC phải hiểu

### 1️⃣ `Access-Control-Allow-Origin`

```http
Access-Control-Allow-Origin: http://localhost:3000
```

❌ KHÔNG được dùng `*` khi:

* Có cookie
* Có Authorization
* `allowCredentials = true`

---

### 2️⃣ `Access-Control-Allow-Methods`

```http
GET, POST, PUT, DELETE
```

➡️ Phải chứa method mà frontend gọi

---

### 3️⃣ `Access-Control-Allow-Headers`

```http
Authorization, Content-Type
```

➡️ Nếu thiếu `Authorization` → **JWT fail ngầm**

---

### 4️⃣ `Access-Control-Allow-Credentials`

```http
true
```

➡️ Bắt buộc khi dùng:

* Cookie
* Session
* `withCredentials: true`

⚠️ Khi `true` → `Allow-Origin` **không được là `*`**

---

### 5️⃣ `Access-Control-Max-Age`

Cache kết quả preflight (tối ưu performance)

---

## 4. Những hiểu lầm CHẾT NGƯỜI

### ❌ “Fix CORS bằng @CrossOrigin là đủ”

→ **SAI trong Spring Security**

`@CrossOrigin`:

* Chỉ áp dụng **MVC layer**
* **Không chặn được** khi request bị Spring Security block trước

➡️ Dùng Spring Security → **phải cấu hình ở SecurityFilterChain**

---

### ❌ “Disable CSRF thì hết CORS”

→ **Hoàn toàn khác khái niệm**

| CSRF              | CORS               |
| ----------------- | ------------------ |
| Server protection | Browser protection |
| Liên quan session | Liên quan origin   |
| Token             | Header             |

---

## 5. CORS trong ngữ cảnh Spring (cực kỳ quan trọng)

### Thứ tự filter trong Spring Security

```
Browser
 ↓
CORS Filter   👈 PHẢI xử lý trước
 ↓
Spring Security Filters
 ↓
Controller
```

➡️ Nếu CORS không nằm trước Security → **OPTIONS bị 401/403**

---

## 6. Cấu hình CORS ĐÚNG trong Spring Security

### Cách chuẩn (khuyến nghị)

```java
@Bean
SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    return http
        .csrf(csrf -> csrf.disable())
        .cors(Customizer.withDefaults()) // 🔥 BẮT BUỘC
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
            .anyRequest().authenticated()
        )
        .build();
}
```

---

### Cấu hình nguồn CORS

```java
@Bean
CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();

    config.setAllowedOrigins(List.of("http://localhost:3000"));
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
    config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
    config.setAllowCredentials(true);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    return source;
}
```

---

## 7. Các case thực tế hay gặp

### Case 1: JWT trong header

➡️ **BẮT BUỘC**

```text
Allow-Headers: Authorization
```

---

### Case 2: Cookie / Session auth

➡️ Frontend:

```js
fetch(url, { credentials: "include" })
```

➡️ Backend:

```java
allowCredentials = true
allowOrigin != "*"
```

---

### Case 3: OPTIONS bị 401

➡️ Do Spring Security chưa permit OPTIONS

```java
.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
```

---

## 8. Checklist CORS trước khi blame frontend 😄

✔ Request từ browser hay không?  
✔ Có preflight OPTIONS không?  
✔ OPTIONS có bị 401/403 không?  
✔ `Allow-Headers` có thiếu không?  
✔ `Allow-Origin` có match chính xác không?  
✔ Có dùng cookie/JWT không?

---

## 9. Tóm tắt “bắt buộc phải nhớ”

👉 CORS là **browser concern**, không phải server security  
👉 Preflight OPTIONS là nguyên nhân số 1 gây lỗi  
👉 Spring Security phải xử lý CORS **trước auth**  
👉 `@CrossOrigin` **không đủ** khi dùng Spring Security  
👉 Cookie/JWT + CORS = cấu hình cực kỳ cẩn thận

---

# ❌ LỖI KINH ĐIỂN:
Ok, mình phân tích **một lỗi kinh điển nhất của Preflight (OPTIONS)** theo kiểu **“đọc log là thấy nguyên nhân”**, đặt trong **ngữ cảnh Spring + Spring Security**.

**Browser gửi OPTIONS → bị 401 / 403 → request chính không bao giờ chạy**

---

## 1. Triệu chứng (rất dễ bị đánh lừa)

### Frontend (Chrome DevTools)

* API call **không thấy trong Network tab**
* Hoặc chỉ thấy **OPTIONS** → màu đỏ ❌
* Console báo:

```text
CORS policy: Response to preflight request doesn't pass access control check
```

➡️ Dev thường nghĩ:

> “Backend chưa viết API này?”

❌ Sai hoàn toàn.

---

## 2. Browser đang làm gì?

Ví dụ frontend call:

```http
POST /api/jobs
Authorization: Bearer eyJhbGci...
Content-Type: application/json
```

Browser thấy:

* `Authorization` header
* `Content-Type: application/json`
* Method `POST`

➡️ **Không phải simple request**  
➡️ Browser gửi **OPTIONS trước**

---

### OPTIONS request trông như thế nào?

```http
OPTIONS /api/jobs
Origin: http://localhost:3000
Access-Control-Request-Method: POST
Access-Control-Request-Headers: authorization, content-type
```

⚠️ **OPTIONS không mang JWT**  
⚠️ **OPTIONS không có cookie auth**

---

## 3. Điều gì xảy ra trong Spring Security?

### Cấu hình rất hay gặp (sai)

```java
http
    .authorizeHttpRequests(auth -> auth
        .anyRequest().authenticated()
    );
```

➡️ OPTIONS cũng là request  
➡️ Spring Security cố authenticate  
➡️ Không có token  
➡️ **401 / 403**

➡️ Browser kết luận:

> “Server không cho phép CORS”  
> ➡️ **Request POST thật không bao giờ được gửi**

---

## 4. Dấu hiệu nhận biết trong log backend

```text
o.s.s.w.a.AnonymousAuthenticationFilter
o.s.s.a.AuthenticationCredentialsNotFoundException
```

Hoặc:

```text
Rejecting request since it is not allowed
```

➡️ **Backend reject OPTIONS**

---

## 5. Nguyên nhân gốc rễ (Root cause)

👉 **Preflight OPTIONS không phải request business**  
👉 **Nó không bao giờ mang auth**  
👉 **Nếu bắt authenticate → chắc chắn fail**

---

## 6. Cách fix ĐÚNG (bắt buộc nhớ)

### 6.1 Permit OPTIONS

```java
.authorizeHttpRequests(auth -> auth
    .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
    .anyRequest().authenticated()
)
```

📌 Đây là fix **bắt buộc**.

---

### 6.2 Bật CORS trong SecurityFilterChain

❌ Sai:

```java
// chỉ cấu hình CorsConfigurationSource nhưng quên cors()
```

✅ Đúng:

```java
http
    .cors(Customizer.withDefaults());
```

➡️ Nếu thiếu dòng này → Spring Security **không dùng CORS config**

---

### 6.3 Khai báo đúng headers frontend sẽ gửi

```java
config.setAllowedHeaders(List.of(
    "Authorization",
    "Content-Type"
));
```

❌ Thiếu `Authorization` → OPTIONS pass nhưng POST fail ❌

---

## 7. Vì sao @CrossOrigin KHÔNG cứu được case này?

```java
@CrossOrigin(origins = "http://localhost:3000")
@PostMapping("/api/jobs")
```

➡️ OPTIONS **không bao giờ tới Controller**  
➡️ Bị block tại **Security Filter**

👉 **@CrossOrigin chỉ là MVC-level**

---

## 8. Flow đúng vs flow sai

### ❌ Sai

```
Browser
 → OPTIONS
   → Spring Security (auth)
     → 401
```

---

### ✅ Đúng

```
Browser
 → OPTIONS
   → CORS Filter (permit)
     → 200 + CORS headers
 → POST thật
   → Security
     → Controller
```

---

## 9. Checklist debug nhanh (thực tế dùng)

1️⃣ Mở Network → filter `OPTIONS`  
2️⃣ OPTIONS status ≠ 200? → backend lỗi  
3️⃣ Response có:

* `Access-Control-Allow-Origin`
* `Access-Control-Allow-Methods`
* `Access-Control-Allow-Headers`

4️⃣ OPTIONS có bị Security log reject không?

---

## 10. Cấu hình MẪU hoàn chỉnh (chuẩn thực tế)

```java
@Bean
SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    return http
        .csrf(csrf -> csrf.disable())
        .cors(Customizer.withDefaults())
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
            .anyRequest().authenticated()
        )
        .build();
}

@Bean
CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();
    config.setAllowedOrigins(List.of("http://localhost:3000"));
    config.setAllowedMethods(List.of("GET","POST","PUT","DELETE"));
    config.setAllowedHeaders(List.of("Authorization","Content-Type"));
    config.setAllowCredentials(true);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    return source;
}
```

---

## 11. Câu chốt để nhớ lâu

> **Preflight OPTIONS không phải request thật → đừng bao giờ bắt auth nó**

---

