package com.zhixue.promotion.service;

import com.zhixue.api.dto.promotion.CouponDiscountDTO;
import com.zhixue.api.dto.promotion.OrderCouponDTO;
import com.zhixue.api.dto.promotion.OrderCourseDTO;

import java.util.List;

public interface IDiscountService {
    List<CouponDiscountDTO> findDiscountSolution(List<OrderCourseDTO> orderCourses);

    CouponDiscountDTO queryDiscountDetailByOrder(OrderCouponDTO orderCouponDTO);
}
