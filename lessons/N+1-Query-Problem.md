# N+1 query problem

## Can **`cascade`** solve N+1 query problem?

This is a **very important misconception**, 
and you’re not alone — many developers confuse **`cascade`** with **fetching**.

Let’s clear it **once and for all**.

---

### 🔴 Short answer

> **`cascade = CascadeType.ALL` has NOTHING to do with the N+1 query problem.**

Cascade controls **entity lifecycle**,
N+1 is about **how data is fetched from the database**.

They are **orthogonal concepts**.

---

## 1️⃣ What `cascade = CascadeType.ALL` actually does

```java
@OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
private List<OrderItem> orderItems;
```

This means:

| Operation on Order | Effect on OrderItem |
| ------------------ | ------------------- |
| `persist(order)`   | persist orderItems  |
| `merge(order)`     | merge orderItems    |
| `remove(order)`    | delete orderItems   |
| `refresh(order)`   | refresh orderItems  |
| `detach(order)`    | detach orderItems   |

👉 **Cascade affects write operations only**  
👉 **No impact on SELECT queries**

---

## 2️⃣ What causes the N+1 problem

N+1 happens because of **LAZY fetching**:

```java
@OneToMany(fetch = FetchType.LAZY)
private List<OrderItem> orderItems;
```

Flow:

```java
List<Order> orders = orderRepo.findAll(); // 1 query

for (Order order : orders) {
    order.getOrderItems(); // N additional queries
}
```

Total:

```
1 + N queries
```

If `OrderItem.product` is LAZY too:

```
1 + N + N*M
```

🔥 Explosion.

---

## 3️⃣ Why cascade cannot fix this (conceptually)

Think in terms of **SQL**:

### Cascade affects:

```sql
INSERT
UPDATE
DELETE
```

### N+1 is caused by:

```sql
SELECT
```

Cascade has **zero control** over `SELECT`.

---

## 4️⃣ Common beginner confusion (very important)

### ❌ Incorrect assumption

> "If I cascade ALL, Hibernate will fetch everything automatically"

### ❌ WRONG

Hibernate still respects:

* `fetch = LAZY`
* Persistence context rules
* Proxy loading

---

## 5️⃣ Correct tools to solve N+1 (ONLY THESE)

### ✅ 1. `JOIN FETCH` (JPQL)

```java
@Query("""
    SELECT DISTINCT o
    FROM Order o
    JOIN FETCH o.orderItems oi
    JOIN FETCH oi.product
""")
List<Order> findAllWithItems();
```

---

### ✅ 2. `@EntityGraph` (cleanest)

```java
@EntityGraph(attributePaths = {
    "orderItems",
    "orderItems.product"
})
List<Order> findAll();
```

---

### ✅ 3. Batch fetching (secondary option)

```java
@BatchSize(size = 20)
@OneToMany(mappedBy = "order")
private List<OrderItem> orderItems;
```

Still not as good as fetch join.

---

## 6️⃣ Why `cascade = ALL` is still correct here

You SHOULD keep:

```java
@OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
private List<OrderItem> orderItems = new ArrayList<>();
```

Because:

✔ Order owns lifecycle of OrderItems  
✔ Deleting order removes items  
✔ Persist order persists items

But **this is about data integrity**, not performance.

---

## 7️⃣ Mental model (remember this forever)

| Concern                   | Tool                        |
| ------------------------- | --------------------------- |
| Persist / delete children | `cascade`                   |
| Load related entities     | `fetch`                     |
| Avoid N+1                 | `join fetch`, `EntityGraph` |
| Business consistency      | Service layer               |

---

## 8️⃣ One-liner takeaway

> **Cascade controls WHAT gets saved/deleted.  
> Fetch strategy controls WHAT gets loaded.  
> N+1 is a fetch problem, not a cascade problem.**

---

# Compare EAGER vs proper N+1 solutions clearly.

---

## 1️⃣ When **FetchType.EAGER** is WORSE than N+1 🔥

### ❌ Scenario: Multiple collections + EAGER

```java
@Entity
class Order {
    @OneToMany(fetch = FetchType.EAGER)
    List<OrderItem> items;

    @OneToMany(fetch = FetchType.EAGER)
    List<Payment> payments;
}
```

### What Hibernate must do

Hibernate **cannot join-fetch multiple `@OneToMany` collections** in one query.

So it does:

```
SELECT * FROM orders;
SELECT * FROM order_items WHERE order_id IN (...);
SELECT * FROM payments WHERE order_id IN (...);
```

Or worse:

* Cartesian explosion
* Huge duplicated result sets
* Massive memory overhead

👉 **Performance disaster even for small datasets**

---

## 2️⃣ EAGER loads data you DID NOT ASK FOR

### Example

```java
Order order = orderRepo.findById(id);
```

With EAGER:

* Loads order
* Loads all items
* Loads all products
* Loads images, descriptions, etc.

Even if your API only needs:

```json
{ "orderId": "ORD-1", "status": "PLACED" }
```

👉 **Wasted DB, RAM, and CPU**

---

## 3️⃣ EAGER breaks pagination (CRITICAL)

```java
Page<Order> page = orderRepo.findAll(pageable);
```

With EAGER collections:

* Hibernate fetches everything first
* Pagination happens **in memory**
* Page size ignored
* Memory spike

This alone disqualifies EAGER in real apps.

---

## 4️⃣ EAGER hides performance bugs

EAGER:

* Works “fine” in dev
* Explodes in prod
* Makes performance unpredictable

N+1 is visible and fixable
EAGER is **silent and deadly**

---

## 5️⃣ Why correct N+1 solutions are better

Let’s compare properly.

---

## 🟢 FetchType.EAGER

| Aspect               | EAGER    |
| -------------------- | -------- |
| Who decides data     | Entity   |
| Flexibility          | ❌ None   |
| Pagination           | ❌ Broken |
| Multiple collections | ❌ Broken |
| API-specific fetch   | ❌ No     |
| Predictability       | ❌ Low    |

---

## 🟢 JOIN FETCH / EntityGraph (Correct solutions)

### Example

```java
@EntityGraph(attributePaths = {
    "orderItems",
    "orderItems.product"
})
List<Order> findAll();
```

### Or

```java
SELECT o FROM Order o
JOIN FETCH o.orderItems oi
JOIN FETCH oi.product
```

| Aspect             | Fetch Join / EntityGraph |
| ------------------ | ------------------------ |
| Who decides data   | Repository               |
| Flexibility        | ✅ High                   |
| Pagination         | ⚠️ With care             |
| Multiple use cases | ✅ Yes                    |
| Predictability     | ✅ High                   |
| Performance        | ✅ Optimal                |

---

## 6️⃣ Key difference (VERY important)

### EAGER

> “Always load this relationship, no matter what”

### Fetch Join / EntityGraph

> “Load this relationship **only for this query**”

This difference is HUGE.

---

## 7️⃣ Why JPA defaults are correct

| Relationship | Default |
| ------------ | ------- |
| `@ManyToOne` | EAGER   |
| `@OneToMany` | LAZY    |

Because:

* `ManyToOne` → small object
* `OneToMany` → potentially huge

Even then, **many teams still override `ManyToOne` to LAZY**.

---

## 8️⃣ Real-world rule 

> **Entities should be LAZY by default.  
> Fetching is a query concern, not a mapping concern.**

---

## 9️⃣ When (if ever) EAGER is acceptable

✔ Small, fixed reference data  
✔ Truly always needed  
✔ Never paginated  
✔ Never nested  
✔ Never serialized  

Example:

```java
@ManyToOne(fetch = FetchType.EAGER)
@Enumerated(EnumType.STRING)
Status status;
```

Even then — think twice.

---

# 🔥 Final takeaway

> **EAGER is a blunt instrument.  
> Fetch Join / EntityGraph is a scalpel.**

If you remember one thing:

**Never fix N+1 by changing fetch type to EAGER.  
Fix it where queries are defined.**

---
# JOIN FETCH

Let’s walk through **exactly what happens behind the scenes** when this query runs.

---

## 1️⃣ The JPQL you wrote

```java
@Query("""
    SELECT DISTINCT o
    FROM Order o
    JOIN FETCH o.orderItems oi
    JOIN FETCH oi.product
""")
List<Order> findAllWithItems();
```

This is **JPQL**, not SQL. Hibernate must **translate** this into SQL.

---

## 2️⃣ What Hibernate *intends* to load

This query tells Hibernate:

> “Load `Order`
> AND at the same time load:
>
> * its `orderItems`
> * and each item’s `product`  
    >   in **one fetch plan**”

Key keyword: **`FETCH`**

Without `FETCH`, Hibernate would still join, but would **not populate the collections**.

---

## 3️⃣ The SQL Hibernate generates (simplified)

Hibernate will generate **ONE SQL query**, similar to:

```sql
SELECT
    o.id            AS o_id,
    o.order_id      AS o_order_id,
    o.customer_name,
    o.email,
    o.status,
    o.order_date,

    oi.id           AS oi_id,
    oi.quantity,
    oi.order_id     AS oi_order_id,
    oi.product_id,

    p.id            AS p_id,
    p.name,
    p.price,
    p.stock_quantity
FROM orders o
INNER JOIN order_item oi ON oi.order_id = o.id
INNER JOIN product p ON p.id = oi.product_id;
```

⚠️ Important:

* This result set is **FLAT**
* Orders are **repeated per order item**

---

## 4️⃣ Why `DISTINCT` is REQUIRED in JPQL

### Example DB rows

| o.id | oi.id | p.id |
| ---- | ----- | ---- |
| 1    | 10    | 100  |
| 1    | 11    | 101  |
| 2    | 12    | 102  |

Without `DISTINCT`:

* Hibernate would try to return **duplicate Order objects**

With `DISTINCT`:

* Hibernate ensures **one `Order` entity per ID**

📌 Note:

* `DISTINCT` is applied at the **Hibernate level**, not necessarily SQL
* Hibernate deduplicates entities in memory

---

## 5️⃣ How Hibernate rebuilds the object graph

Hibernate does **three phases** internally:

### Phase 1: Read rows

* Reads flat SQL rows

### Phase 2: Identity map (Persistence Context)

* Uses entity IDs as keys
* Ensures:

    * Only **one Order instance per ID**
    * Only **one Product instance per ID**

### Phase 3: Assemble relationships

* Adds `OrderItem` to `Order.orderItems`
* Sets `OrderItem.product`
* Sets `OrderItem.order`

Resulting object graph:

```
Order
 ├── OrderItem
 │    └── Product
 └── OrderItem
      └── Product
```

All done in **one SQL round-trip**.

---

## 6️⃣ Why this eliminates N+1

Without fetch join:

```
1 query → orders
N queries → order_items
N*M queries → products
```

With fetch join:

```
1 query → everything
```

No lazy loading happens afterward.

---

## 7️⃣ Why this is still dangerous for pagination ⚠️

Because the SQL result is **row-multiplied**:

* 10 orders × 20 items = **200 rows**
* Pagination applies to rows, not orders

Result:

* Missing orders
* Incorrect page sizes

👉 That’s why fetch joins + pagination require **special handling.**

---

## 8️⃣ When this query is PERFECT

✔ Small-to-medium result set  
✔ Read-only APIs  
✔ No pagination  
✔ Full graph needed

Typical use:

* Admin screens
* Order details
* Reports

---

## 9️⃣ When NOT to use this query

❌ Large datasets  
❌ Public APIs without pagination  
❌ Multiple `@OneToMany` collections  
❌ Mobile endpoints

---

## 🔑 One-sentence mental model

> **Fetch join creates a single flat SQL result,  
> then Hibernate reconstructs the object graph in memory.**

---

## 🔥 Final takeaway

* `JOIN FETCH` ≠ normal join
* It **forces eager loading only for this query**
* Solves N+1 **correctly**
* Must be used intentionally

---
# Mobile endpoints should not use JOIN FETCH

**“❌ Mobile endpoints”** is not an arbitrary rule — it’s about **network cost, payload size, latency, and battery**. Fetch-join APIs that look fine on web/admin screens can be **actively harmful for mobile clients**.

Let’s break it down clearly.

---

## 1️⃣ What is a “mobile endpoint”?

A **mobile endpoint** is typically:

* Used by iOS / Android apps
* Called **very frequently**
* Over **slow or unstable networks**
* Expected to return **small, fast responses**
* Often rendered as **lists**, not full object graphs

Example:

```http
GET /api/mobile/orders
```

What the mobile UI usually needs:

```json
[
  { "orderId": "ORD-1", "status": "PLACED", "date": "2026-01-10" },
  { "orderId": "ORD-2", "status": "SHIPPED", "date": "2026-01-11" }
]
```

❌ NOT this:

```json
Order
 ├── OrderItems (20)
 │    ├── Product (full object)
 │    │    ├── image (bytes)
 │    │    ├── description (long)
 │    │    └── ...
```

---

## 2️⃣ Why `JOIN FETCH` is dangerous for mobile 📱

### ❌ Payload explosion

Fetch join loads **everything**, even if mobile UI doesn’t need it.

| Client    | Needs           | Fetch Join Sends             |
| --------- | --------------- | ---------------------------- |
| Mobile    | orderId, status | orderItems, products, images |
| Web Admin | Full graph      | Full graph (OK)              |

➡ Over-fetching = wasted bandwidth.

---

## 3️⃣ Slower responses on mobile networks

Mobile networks suffer from:

* High latency
* Packet loss
* Lower throughput

A 500KB response:

* Fine on Wi-Fi
* Painful on 4G
* Terrible on roaming

Even worse:

* JSON parsing cost on low-power CPUs
* Increased GC pressure

---

## 4️⃣ Battery drain (real-world issue 🔋)

Larger payloads mean:

* More radio time
* More CPU cycles
* More memory allocations

Android/iOS aggressively punish apps that do this.

---

## 5️⃣ Serialization cost (hidden killer)

When you fetch join entities:

```java
Order -> OrderItem -> Product -> ...
```

Jackson will:

* Walk entire object graph
* Serialize everything not excluded
* Possibly trigger lazy loading (if misconfigured)

Mobile endpoints should **never serialize entities directly**.

---

## 6️⃣ Mobile UX patterns favor “thin” APIs

Mobile apps usually use:

* Infinite scroll
* List → detail navigation
* Cached summaries

### Correct pattern:

#### Step 1 – list endpoint (small DTO)

```http
GET /mobile/orders
```

```json
[
  { "orderId": "ORD-1", "status": "PLACED" }
]
```

#### Step 2 – detail endpoint (on demand)

```http
GET /mobile/orders/{id}
```

➡ Fetch join is OK **only for the detail endpoint**

---

## 7️⃣ Why projections beat fetch join for mobile

### Projection query

```java
@Query("""
    SELECT new com.app.dto.MobileOrderDto(
        o.orderId, o.status, o.orderDate
    )
    FROM Order o
""")
List<MobileOrderDto> findMobileOrders();
```

✔ One small SQL  
✔ Minimal payload  
✔ No entity graph  
✔ No serialization pitfalls  

---

## 8️⃣ Fetch join = server optimization

## Mobile endpoints = client optimization

These goals conflict.

Fetch join:

* Optimizes DB round trips

Mobile endpoints:

* Optimize **payload + latency**

For mobile:

> **Less data beats fewer queries**

---

## 9️⃣ Rule of thumb (senior-level rule)

> **Fetch joins are for server-side use cases (admin, reports, dashboards).  
> Mobile endpoints should use projections or tailored DTO queries.**

---

## 🔑 Final mental model

| Use case      | Strategy                |
| ------------- | ----------------------- |
| Admin UI      | Fetch join              |
| Reports       | Fetch join              |
| Mobile list   | Projection DTO          |
| Mobile detail | Fetch join (carefully)  |
| Public API    | Projection + pagination |

---

## 🔥 Final takeaway

> **Mobile endpoints should return exactly what the screen needs — no more.  
> Fetch join almost always violates this rule.**



