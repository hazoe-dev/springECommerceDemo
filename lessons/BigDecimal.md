# BigDecimal

`BigDecimal` 
là **kiểu dữ liệu rất quan trọng trong Java**, 
đặc biệt khi bạn làm **tài chính, tiền tệ, tính toán chính xác cao**. 

---

## 1️⃣ BigDecimal là gì?

`BigDecimal` nằm trong package:

```java
import java.math.BigDecimal;
```

👉 Nó dùng để biểu diễn **số thập phân có độ chính xác tùy ý**
👉 Khắc phục hoàn toàn lỗi làm tròn của `float` và `double`

### Ví dụ lỗi kinh điển với `double`:

```java
double a = 0.1;
double b = 0.2;
System.out.println(a + b); // 0.30000000000000004 ❌
```

### Với `BigDecimal`:

```java
BigDecimal a = new BigDecimal("0.1");
BigDecimal b = new BigDecimal("0.2");
System.out.println(a.add(b)); // 0.3 ✅
```

---

## 2️⃣ Tại sao không dùng float / double?

| Kiểu         | Độ chính xác                            | Dùng cho     |
| ------------ | --------------------------------------- | ------------ |
| `float`      | Thấp                                    | Đồ họa, game |
| `double`     | Cao nhưng **không chính xác tuyệt đối** | Khoa học     |
| `BigDecimal` | **Chính xác tuyệt đối**                 | 💰 Tài chính |

📌 **Quy tắc vàng**:

> ❌ Không dùng `double` cho tiền
> ✅ Dùng `BigDecimal`

---

## 3️⃣ Cách tạo BigDecimal 

### ❌ Cách sai (dễ bug):

```java
BigDecimal bd = new BigDecimal(0.1); // SAI
```

### ✅ Cách đúng:

```java
BigDecimal bd1 = new BigDecimal("0.1");
BigDecimal bd2 = BigDecimal.valueOf(0.1);
```

👉 **Best practice**: dùng `String`

---

## 4️⃣ Các phép toán cơ bản

❗ BigDecimal **immutable** (bất biến) → mọi phép toán trả về object mới

### Cộng

```java
BigDecimal a = new BigDecimal("100.50");
BigDecimal b = new BigDecimal("20.25");

BigDecimal sum = a.add(b); // 120.75
```

### Trừ

```java
a.subtract(b);
```

### Nhân

```java
a.multiply(b);
```

### Chia (DỄ BUG NHẤT)

```java
a.divide(b); // có thể ArithmeticException ❌ và 1 / 3 = 0.333333333333... (vô hạn)
```

#### ✅ Cách an toàn:

```java
a.divide(b, 2, RoundingMode.HALF_UP);
```

---

## 5️⃣ RoundingMode 

| Mode        | Ý nghĩa           |
| ----------- | ----------------- |
| `HALF_UP`   | >=5 làm tròn lên  |
| `HALF_DOWN` | >5 mới lên        |
| `HALF_EVEN` | Banker's rounding |
| `DOWN`      | Cắt bỏ            |
| `UP`        | Luôn làm tròn lên |

📌 **Tài chính hay dùng**:

```java
RoundingMode.HALF_UP
```

---

## 6️⃣ scale & precision (liên quan DB/JPA)

### scale

👉 Số chữ số **sau dấu phẩy**

```java
new BigDecimal("123.45").scale(); // 2
```

### precision

👉 Tổng số chữ số

```java
new BigDecimal("123.45").precision(); // 5
```

### Trong JPA:

```java
@Column(precision = 19, scale = 2)
private BigDecimal price;
```

➡️ Lưu tối đa **19 số trước dấu phẩy**, **2 số sau dấu phẩy**  
Lỗi chỉ xảy ra khi lưu vào database nếu vượt quá giới hạn 
`@Column(precision, scale)`.

---

## 7️⃣ So sánh BigDecimal (RẤT DỄ SAI)

### ❌ Không dùng equals:

```java
new BigDecimal("10.0").equals(new BigDecimal("10")); // false ❌
```

### ✅ Dùng compareTo:

```java
a.compareTo(b) == 0  // bằng
a.compareTo(b) > 0   // lớn hơn
a.compareTo(b) < 0   // nhỏ hơn
```

---

## 8️⃣ Các hằng số hữu ích

```java
BigDecimal.ZERO
BigDecimal.ONE
BigDecimal.TEN
```

📌 Thay vì:

```java
new BigDecimal("0");
```

---

## 9️⃣ Thực tế trong project Spring Boot 

```java
@Entity
public class Product {

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

}
```

### Tính giảm giá:

```java
BigDecimal discount = new BigDecimal("0.10"); // 10%
BigDecimal finalPrice = price
        .subtract(price.multiply(discount))
        .setScale(2, RoundingMode.HALF_UP);
```

---

## 🔟 Những lỗi thường gặp

❌ `new BigDecimal(double)`  
❌ So sánh bằng `equals()`    
❌ Chia không set rounding  
❌ Quên immutable → không gán lại biến  

Ví dụ:  
```java
BigDecimal price = new BigDecimal("100.00");
BigDecimal discount = new BigDecimal("10.00");

price = price.subtract(discount);

System.out.println(price); // ✅ 90.00
```

📌 Luôn gán lại biến:  
BigDecimal là immutable, nên mọi phép toán đều trả về object mới. 
Nếu không gán lại biến, giá trị cũ không thay đổi, 
dẫn đến bug logic rất khó phát hiện.

---

## 1️⃣1️⃣ Giải thích @Digits vs @Column

`BigDecimal` chỉ là kiểu dữ liệu.  
`@Digits` dùng để validate dữ liệu ở application layer.  
`@Column(precision, scale)` dùng để giới hạn dữ liệu ở database layer.  
Best practice là dùng cả hai để chặn lỗi sớm và bảo vệ dữ liệu lâu dài.

```java
@Digits(integer = 17, fraction = 2)
@Column(precision = 19, scale = 2)
private BigDecimal amount;
```
## 1️⃣2️⃣ BigDecimal vs double

### a. BigDecimal vs double: bản chất

| Điểm         | double                      | BigDecimal                                   |
| ------------ | --------------------------- | -------------------------------------------- |
| Kiểu dữ liệu | primitive (64-bit IEEE 754) | class object (immutable)                     |
| Precision    | ~15 chữ số                  | chính xác tùy ý                              |
| Tốc độ       | cực nhanh (CPU native)      | chậm hơn nhiều (~10–100x)                    |
| Memory       | 8 bytes                     | nhiều bytes, phụ thuộc số chữ số             |
| Arithmetic   | CPU trực tiếp               | qua method (add, subtract, multiply, divide) |

---

### b. Vì sao BigDecimal chậm?

#### Object + immutable

```text
- Mỗi phép toán = tạo object mới
- Garbage collector phải dọn rác nhiều hơn
```

#### Không dùng CPU native

* double tính toán **trực tiếp trên register CPU**
* BigDecimal phải tính **trên các array digits**, dùng thuật toán **tính toán số lớn** (bignum arithmetic)

#### Phép chia + rounding

* BigDecimal phải:

    1. Tính số thập phân
    2. Cắt scale
    3. Áp rounding mode
* double chỉ tính 1 phép toán trực tiếp → nhanh hơn

---

### c. Ví dụ minh họa

```java
BigDecimal a = new BigDecimal("1.1");
BigDecimal b = new BigDecimal("2.2");
BigDecimal sum = a.add(b); // method call, object mới
```

vs

```java
double x = 1.1;
double y = 2.2;
double sum = x + y; // CPU tính trực tiếp, cực nhanh
```

💥 Nếu tính 1 triệu phép toán, BigDecimal sẽ **chậm hơn gấp nhiều lần**.

---

### d. Khi nào chậm đáng kể

* Lặp hàng triệu phép toán
* Tính toán phức tạp với scale/rounding
* Streaming dữ liệu real-time (game, graphics)

---

### e. Khi nào vẫn phải dùng BigDecimal

* Tài chính, tiền tệ 💰
* Kế toán
* Banking / Payment
* E-commerce giá sản phẩm
* Bất kỳ phép toán nào **không thể sai số** (~double gây lỗi rounding)

📌 Ngược lại, double dùng cho:

* Vật lý, khoa học
* Game, đồ họa
* Simulation

---

### f. Mẹo tối ưu khi dùng BigDecimal

1. **Re-use object** nếu có thể

   ```java
   static final BigDecimal TAX = new BigDecimal("0.1");
   ```
2. **Tránh scale quá cao** → giảm tính toán
3. **Tránh lặp nhiều phép toán nhỏ**, dùng multiply/add tổng hợp
4. **Immutable = phải gán lại biến** → tránh tạo object thừa

---

### g. Summary

> BigDecimal chậm hơn double vì nó là object immutable, 
> tính toán bằng thuật toán bignum trên mảng chữ số, 
> phải xử lý scale & rounding, trong khi double là primitive, 
> tính toán trực tiếp bằng CPU.

---


