package com.petmin.learn.store;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StoreAdminMetrics {
    private final StorePackageRepository packages;
    private final PurchaseOrderRepository orders;

    public StoreAdminMetrics(StorePackageRepository packages, PurchaseOrderRepository orders) {
        this.packages = packages;
        this.orders = orders;
    }

    public record Snapshot(long publishedPackages, long pendingReview, long approvedOrders, long customers) {}

    @Transactional(readOnly = true)
    public Snapshot snapshot() {
        return new Snapshot(packages.countByQuestionCountAndCourseIsNotNullAndTopicIsNotNull(150),
                orders.countByModeAndStatus("DEMO", "PENDING"), orders.countByStatus("APPROVED"),
                orders.countCustomersWithApprovedOrders());
    }
}
