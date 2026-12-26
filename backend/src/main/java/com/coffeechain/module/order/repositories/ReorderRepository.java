package com.coffeechain.module.order.repositories;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
@SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection"})
public class ReorderRepository {
    private final JdbcClient jdbc;

    public record OldOrder(long branchId, String fulfillmentType, Long addressId) {}
    public record OldItem(long id, long productId, int quantity, String note) {}
    public record ProductState(String name, boolean active, long basePrice, Long priceOverride,
                               boolean available, boolean soldOut) {}

    public Optional<OldOrder> findOrder(Long orderId, Long userId) {
        return jdbc.sql("SELECT branch_id, fulfillment_type, address_id FROM orders WHERE id = :id AND user_id = :u")
                .param("id", orderId).param("u", userId)
                .query((rs, n) -> { long a = rs.getLong("address_id");
                    return new OldOrder(rs.getLong("branch_id"), rs.getString("fulfillment_type"), rs.wasNull() ? null : a); })
                .optional();
    }
    public boolean branchActive(long branchId) {
        return jdbc.sql("SELECT active FROM branches WHERE id = :id").param("id", branchId)
                .query(Boolean.class).optional().orElse(false);
    }
    public boolean addressActive(long addressId, long userId) {
        return jdbc.sql("SELECT active FROM delivery_addresses WHERE id = :id AND user_id = :u")
                .param("id", addressId).param("u", userId).query(Boolean.class).optional().orElse(false);
    }
    public List<OldItem> items(Long orderId) {
        return jdbc.sql("SELECT id, product_id, quantity, note FROM order_items WHERE order_id = :o ORDER BY id")
                .param("o", orderId)
                .query((rs, n) -> new OldItem(rs.getLong("id"), rs.getLong("product_id"), rs.getInt("quantity"), rs.getString("note")))
                .list();
    }
    public List<Long> optionIds(long orderItemId) {
        return jdbc.sql("SELECT option_id FROM order_item_options WHERE order_item_id = :i ORDER BY option_id")
                .param("i", orderItemId).query(Long.class).list();
    }
    public Optional<ProductState> productState(long branchId, long productId) {
        return jdbc.sql("""
                SELECT p.name, p.active, p.base_price, bp.price_override,
                       COALESCE(bp.available, TRUE) AS available, COALESCE(bp.sold_out, FALSE) AS sold_out
                FROM products p
                LEFT JOIN branch_products bp ON bp.product_id = p.id AND bp.branch_id = :b
                WHERE p.id = :p""").param("b", branchId).param("p", productId)
                .query((rs, n) -> { long po = rs.getLong("price_override"); boolean nul = rs.wasNull();
                    return new ProductState(rs.getString("name"), rs.getBoolean("active"), rs.getLong("base_price"),
                            nul ? null : po, rs.getBoolean("available"), rs.getBoolean("sold_out")); })
                .optional();
    }
    /** Phụ thu hiện tại của tùy chọn nếu nó vẫn thuộc một nhóm của món, ngược lại null. */
    public Long currentExtra(long productId, long optionId) {
        return jdbc.sql("""
                SELECT o.extra_price FROM options o
                JOIN product_option_groups pog ON pog.group_id = o.group_id
                WHERE pog.product_id = :p AND o.id = :o""").param("p", productId).param("o", optionId)
                .query(Long.class).optional().orElse(null);
    }
}

