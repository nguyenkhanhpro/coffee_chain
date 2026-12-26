package com.coffeechain.module.voucher.services;

import com.coffeechain.models.dto.requests.voucher.IssueVoucherRequest;
import com.coffeechain.models.dto.requests.voucher.MyVoucherSearchRequest;
import com.coffeechain.models.dto.requests.voucher.VoucherRequest;
import com.coffeechain.models.dto.requests.voucher.VoucherSearchRequest;
import com.coffeechain.models.dto.responses.voucher.*;
import org.springframework.data.domain.Page;

import java.util.Collection;
import java.util.List;

public interface VoucherService {
    VoucherResponse create(VoucherRequest r);
    VoucherResponse update(Long id, VoucherRequest r);
    void delete(Long id);
    VoucherResponse get(Long id);
    Page<VoucherResponse> search(VoucherSearchRequest r, int page, int size);
    IssueResultResponse issue(Long voucherId, IssueVoucherRequest r);
    IssueResultResponse issueForCampaign(Long voucherId, Long campaignId, Collection<Long> userIds);

    List<RedeemableVoucherResponse> redeemable(Long userId);
    UserVoucherResponse redeem(Long userId, Long voucherId);
    Page<UserVoucherResponse> mySearch(Long userId, MyVoucherSearchRequest r, int page, int size);
    UserVoucherResponse myDetail(Long userId, Long userVoucherId);
    DiscountPreviewResponse preview(Long userId, Long userVoucherId, long orderAmount);

    /** Dành cho module đơn hàng: kiểm tra, đánh dấu USED, trả về số tiền giảm. */
    long apply(Long userId, Long userVoucherId, long orderAmount);
    /** Dành cho module đơn hàng: hủy đơn thì trả voucher về UNUSED. */
    void release(Long userVoucherId);
}
