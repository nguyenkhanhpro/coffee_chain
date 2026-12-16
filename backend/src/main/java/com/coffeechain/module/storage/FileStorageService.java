package com.coffeechain.module.storage;

import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {

    /**
     * Luu anh vao thu muc con {@code folder} (vd "branches", "products").
     * Chi nhan JPEG / PNG / WebP. Tra ve duong dan tuong doi de luu vao DB,
     * vd "/uploads/branches/3f2a....jpg".
     */
    String store(MultipartFile file, String folder);

    /** Xoa file theo duong dan da tra ve o {@link #store}; bo qua neu null hoac khong ton tai. */
    void delete(String url);
}