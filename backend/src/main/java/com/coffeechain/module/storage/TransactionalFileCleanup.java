package com.coffeechain.module.storage;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

public final class TransactionalFileCleanup {

    private TransactionalFileCleanup() {}

    public static void deleteAfterCommit(FileStorageService storage, String url) {
        if (url == null) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                storage.delete(url);
            }
        });
    }

    public static void deleteOnRollback(FileStorageService storage, String url) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    storage.delete(url);
                }
            }
        });
    }
}
