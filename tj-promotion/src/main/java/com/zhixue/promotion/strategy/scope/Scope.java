package com.zhixue.promotion.strategy.scope;

import com.zhixue.api.dto.promotion.OrderCourseDTO;
import com.zhixue.promotion.constants.ScopeType;

import java.util.List;

public interface Scope {

    boolean canUse(OrderCourseDTO course);

    ScopeType getType();

    List<Long> getScopeIds();
}
