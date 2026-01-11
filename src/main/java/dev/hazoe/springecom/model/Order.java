package dev.hazoe.springecom.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders") // explicitly name table
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String orderId;

    private String customerName;
    private String email;
    private String status;
    private LocalDate orderDate;

    //Default fetch is Lazy, risk for N+1 query problem
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    private List<OrderItem> orderItems = new ArrayList<>();

    public void addOrderItem(OrderItem item) {
        orderItems.add(item);   // keeps Java object graph consistent
        item.setOrder(this);    // updates owning side (what JPA cares about)
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Order)) return false;
        Order order = (Order) o;
        //equals only compares id -> No risk of recursion, safe for collections.
        return id != null && id.equals(order.id);
    }

    @Override
    public int hashCode() {
        //hashCode is fixed because id may be null before persistence.
        return 31;
    }

}
