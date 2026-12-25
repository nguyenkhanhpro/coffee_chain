package com.coffeechain.module.order.repositories;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalTime;
import java.util.*;

@Repository
@RequiredArgsConstructor
@SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection"})
public class OrderCatalogRepository {

    private final JdbcClient jdbc;

    public record BranchRow(Long id, boolean active, LocalTime openTime, LocalTime closeTime) {}
    public record ProductRow(Long id, String name, long basePrice, boolean active,
                             Boolean available, Long priceOverride, Boolean soldOut) {}
    public record GroupRow(Long id, String name, boolean required, int maxChoices) {}
    public record OptionRow(Long id, String name, long extraPrice, Long groupId) {}

    public Optional<BranchRow> branch(Long id) {
        return jdbc.sql("select id, active, open_time, close_time from branches where id = :id")
                .param("id", id)
                .query((rs, i) -> new BranchRow(rs.getLong("id"), rs.getBoolean("active"),
                        rs.getObject("open_time", LocalTime.class), rs.getObject("close_time", LocalTime.class)))
                .optional();
    }

    public Optional<ProductRow> product(Long branchId, Long productId) {
        return jdbc.sql("""
                select p.id, p.name, p.base_price, p.active, bp.available, bp.price_override, bp.sold_out
                from products p
                left join branch_products bp on bp.product_id = p.id and bp.branch_id = :branchId
                where p.id = :id""")
                .param("branchId", branchId).param("id", productId)
                .query((rs, i) -> new ProductRow(rs.getLong("id"), rs.getString("name"), rs.getLong("base_price"),
                        rs.getBoolean("active"), rs.getObject("available", Boolean.class),
                        rs.getObject("price_override", Long.class), rs.getObject("sold_out", Boolean.class)))
                .optional();
    }

    public List<GroupRow> groups(Long productId) {
        return jdbc.sql("""
                select g.id, g.name, g.is_required, g.max_choices
                from option_groups g join product_option_groups pog on pog.group_id = g.id
                where pog.product_id = :pid and g.active = true""")
                .param("pid", productId)
                .query((rs, i) -> new GroupRow(rs.getLong("id"), rs.getString("name"),
                        rs.getBoolean("is_required"), rs.getInt("max_choices")))
                .list();
    }

    public List<OptionRow> options(Long productId, Collection<Long> ids) {
        return jdbc.sql("""
                select o.id, o.name, o.extra_price, o.group_id
                from options o
                join option_groups g on g.id = o.group_id
                join product_option_groups pog on pog.group_id = o.group_id
                where pog.product_id = :pid and o.id in (:ids) and o.active = true and g.active = true""")
                .param("pid", productId).param("ids", ids)
                .query((rs, i) -> new OptionRow(rs.getLong("id"), rs.getString("name"),
                        rs.getLong("extra_price"), rs.getLong("group_id")))
                .list();
    }

    public Map<Long, String> productNames(Collection<Long> ids) { return names("products", ids); }
    public Map<Long, String> optionNames(Collection<Long> ids) { return names("options", ids); }

    private Map<Long, String> names(String table, Collection<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        Map<Long, String> m = new HashMap<>();
        jdbc.sql("select id, name from " + table + " where id in (:ids)")   // table là hằng số nội bộ
                .param("ids", ids)
                .query((rs, i) -> { m.put(rs.getLong("id"), rs.getString("name")); return null; })
                .list();
        return m;
    }

    public long walletBalance(Long userId) {
        return jdbc.sql("select balance from wallets where user_id = :u").param("u", userId)
                .query(Long.class).optional().orElse(0L);
    }

    public boolean ownsAddress(Long addressId, Long userId) {
        return jdbc.sql("select count(*) from delivery_addresses where id = :a and user_id = :u and active = true")
                .param("a", addressId).param("u", userId).query(Long.class).single() > 0;
    }

    public Optional<Long> customerIdByPhone(String phone) {
        return jdbc.sql("""
                select u.id from users u join roles r on r.id = u.role_id
                where u.phone = :p and u.active = true and r.name = 'CUSTOMER'""")
                .param("p", phone).query(Long.class).optional();
    }
}
