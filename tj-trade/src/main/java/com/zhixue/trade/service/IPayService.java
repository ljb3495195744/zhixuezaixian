package com.zhixue.trade.service;

import com.zhixue.trade.domain.dto.OrderDelayQueryDTO;
import com.zhixue.trade.domain.dto.PayApplyFormDTO;
import com.zhixue.trade.domain.vo.PayChannelVO;

import java.util.List;

public interface IPayService {
    List<PayChannelVO> queryPayChannels();

    String applyPayOrder(PayApplyFormDTO payApply);

    void queryPayResult(OrderDelayQueryDTO message);
}
