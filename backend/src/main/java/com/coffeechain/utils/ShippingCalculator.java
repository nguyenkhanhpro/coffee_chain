package com.coffeechain.utils;

import com.coffeechain.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection"})
public class ShippingCalculator {
    private final JdbcClient jdbc;

    @Value("${app.order.shipping-fee:15000}") private long baseFee;
    @Value("${app.shipping.base-km:2}")       private double baseKm;
    @Value("${app.shipping.per-km:5000}")     private long perKm;
    @Value("${app.shipping.max-km:15}")       private double maxKm;

    private record Point(Double lat, Double lng) {}

    /** Phí giao của đơn từ chi nhánh đến địa chỉ. Thiếu tọa độ thì tính phí cơ bản. */
    public long fee(Long branchId, Long addressId) {
        Point b = point("SELECT latitude, longitude FROM branches WHERE id = :id", branchId);
        Point a = point("SELECT latitude, longitude FROM delivery_addresses WHERE id = :id", addressId);
        if (b == null || a == null || b.lat() == null || b.lng() == null || a.lat() == null || a.lng() == null)
            return baseFee;
        double km = haversineKm(b.lat(), b.lng(), a.lat(), a.lng());
        if (km > maxKm) throw new BadRequestException("order.delivery.tooFar", (long) maxKm);
        if (km <= baseKm) return baseFee;
        return baseFee + (long) Math.ceil(km - baseKm) * perKm;
    }

    private Point point(String sql, Long id) {
        return jdbc.sql(sql).param("id", id)
                .query((rs, n) -> {
                    double la = rs.getDouble("latitude"); boolean laNull = rs.wasNull();
                    double lo = rs.getDouble("longitude"); boolean loNull = rs.wasNull();
                    return new Point(laNull ? null : la, loNull ? null : lo);
                }).optional().orElse(null);
    }

    static double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        double r = 6371.0088;
        double p1 = Math.toRadians(lat1), p2 = Math.toRadians(lat2);
        double dp = p2 - p1, dl = Math.toRadians(lng2 - lng1);
        double h = Math.sin(dp / 2) * Math.sin(dp / 2) + Math.cos(p1) * Math.cos(p2) * Math.sin(dl / 2) * Math.sin(dl / 2);
        return 2 * r * Math.asin(Math.sqrt(h));
    }
}