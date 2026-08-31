package com.zhixue.trade.service;

import com.zhixue.common.domain.dto.PageDTO;
import com.zhixue.pay.sdk.dto.PayResultDTO;
import com.zhixue.trade.constants.OrderCancelReason;
import com.zhixue.trade.domain.dto.PlaceOrderDTO;
import com.zhixue.trade.domain.po.Order;
import com.baomidou.mybatisplus.extension.service.IService;
import com.zhixue.trade.domain.po.OrderDetail;
import com.zhixue.trade.domain.query.OrderPageQuery;
import com.zhixue.trade.domain.vo.OrderConfirmVO;
import com.zhixue.trade.domain.vo.OrderPageVO;
import com.zhixue.trade.domain.vo.OrderVO;
import com.zhixue.trade.domain.vo.PlaceOrderResultVO;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>
 * 订单 服务类
 * </p>
 *
 * @author 虎哥
 * @since 2022-08-29
 */
public interface IOrderService extends IService<Order> {

    PlaceOrderResultVO placeOrder(PlaceOrderDTO placeOrderDTO);

    @Transactional
    void saveOrderAndDetails(Order order, List<OrderDetail> orderDetails);

    void cancelOrder(Long orderId, OrderCancelReason cancelReason);

    void deleteOrder(Long id);

    PageDTO<OrderPageVO> queryMyOrderPage(OrderPageQuery pageQuery);

    OrderVO queryOrderById(Long id);

    PlaceOrderResultVO queryOrderStatus(Long orderId);

    void handlePaySuccess(PayResultDTO payResult);

    PlaceOrderResultVO enrolledFreeCourse(Long courseId);

    OrderConfirmVO prePlaceOrder(List<Long> courseIds);

}
