package com.forehapp.store.promotionModule;

import com.forehapp.store.donationModule.domain.ports.out.IDonationFoundationDao;
import com.forehapp.store.general.exceptions.BadRequestException;
import com.forehapp.store.general.exceptions.ConflictException;
import com.forehapp.store.promotionModule.application.dto.ValidateCouponRequestDto;
import com.forehapp.store.promotionModule.application.usecases.PromotionModuleServiceImpl;
import com.forehapp.store.promotionModule.application.usecases.PromotionServiceImpl;
import com.forehapp.store.promotionModule.domain.model.Coupon;
import com.forehapp.store.promotionModule.domain.model.DiscountType;
import com.forehapp.store.promotionModule.domain.model.PromotionStatus;
import com.forehapp.store.promotionModule.domain.ports.out.ICouponDao;
import com.forehapp.store.storeModule.domain.model.Store;
import com.forehapp.store.storeModule.domain.model.StoreMembership;
import com.forehapp.store.storeModule.domain.ports.out.IStoreDao;
import com.forehapp.store.storeModule.domain.ports.out.IStoreMembershipDao;
import com.forehapp.store.userModule.domain.ports.out.IStoreProfileDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CouponManagementTest {

    private static final long STORE_ID = 7L;
    private static final long USER_ID = 3L;

    private final ICouponDao couponDao = mock(ICouponDao.class);
    private final IStoreMembershipDao membershipDao = mock(IStoreMembershipDao.class);
    private PromotionModuleServiceImpl service;
    private Coupon coupon;

    @BeforeEach
    void setUp() {
        service = new PromotionModuleServiceImpl(couponDao, membershipDao,
                mock(IStoreProfileDao.class), mock(IStoreDao.class), mock(IDonationFoundationDao.class));
        when(membershipDao.findActiveByStoreIdAndUserId(STORE_ID, USER_ID))
                .thenReturn(Optional.of(new StoreMembership()));

        Store store = new Store();
        store.setId(STORE_ID);
        store.setName("Tienda");
        coupon = new Coupon();
        coupon.setId(1L);
        coupon.setStore(store);
        coupon.setCode("SPORT20");
        coupon.setDiscountType(DiscountType.PERCENTAGE);
        coupon.setDiscountValue(new BigDecimal("20"));
        coupon.setValidFrom(LocalDate.now().minusDays(10));
        coupon.setStatus(PromotionStatus.INACTIVE);
        when(couponDao.findById(1L)).thenReturn(Optional.of(coupon));
        when(couponDao.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void reactivatesAnInactiveCoupon() {
        assertEquals("ACTIVE", service.activateCoupon(STORE_ID, USER_ID, 1L).status());
    }

    @Test
    void doesNotReactivateAnExpiredCoupon() {
        coupon.setValidUntil(LocalDate.now().minusDays(1));
        assertThrows(BadRequestException.class, () -> service.activateCoupon(STORE_ID, USER_ID, 1L));
        assertEquals(PromotionStatus.INACTIVE, coupon.getStatus());
    }

    @Test
    void deletesACouponNobodyUsed() {
        when(couponDao.countRedemptionsByCouponId(1L)).thenReturn(0L);
        service.deleteCoupon(STORE_ID, USER_ID, 1L);
        verify(couponDao).delete(coupon);
    }

    @Test
    void keepsAUsedCoupon() {
        coupon.setUsesCount(2);
        assertThrows(ConflictException.class, () -> service.deleteCoupon(STORE_ID, USER_ID, 1L));
        verify(couponDao, never()).delete(any());
    }

    @Test
    void noPerBuyerLimitWhenMaxUsesPerUserIsNull() {
        coupon.setStatus(PromotionStatus.ACTIVE);
        coupon.setMaxUsesPerUser(null);
        when(couponDao.findByCode("SPORT20")).thenReturn(Optional.of(coupon));
        when(couponDao.countRedemptionsByCouponIdAndGuestEmail(1L, "ana@mail.com")).thenReturn(5L);

        PromotionServiceImpl promotions = new PromotionServiceImpl(couponDao, mock(IStoreProfileDao.class));
        var result = promotions.validateCouponAsGuest("ana@mail.com",
                new ValidateCouponRequestDto("sport20", STORE_ID, new BigDecimal("100000"), BigDecimal.ZERO));

        assertTrue(result.valid());
    }

    @Test
    void perBuyerLimitStillApplies() {
        coupon.setStatus(PromotionStatus.ACTIVE);
        coupon.setMaxUsesPerUser(1);
        when(couponDao.findByCode("SPORT20")).thenReturn(Optional.of(coupon));
        when(couponDao.countRedemptionsByCouponIdAndGuestEmail(1L, "ana@mail.com")).thenReturn(1L);

        PromotionServiceImpl promotions = new PromotionServiceImpl(couponDao, mock(IStoreProfileDao.class));
        assertThrows(BadRequestException.class, () -> promotions.validateCouponAsGuest("ana@mail.com",
                new ValidateCouponRequestDto("sport20", STORE_ID, new BigDecimal("100000"), BigDecimal.ZERO)));
    }
}
