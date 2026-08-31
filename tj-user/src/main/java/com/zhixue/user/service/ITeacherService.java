package com.zhixue.user.service;

import com.zhixue.common.domain.dto.PageDTO;
import com.zhixue.user.domain.query.UserPageQuery;
import com.zhixue.user.domain.vo.TeacherPageVO;

/**
 * <p>
 * 教师详情表 服务类
 * </p>
 *
 * @author 虎哥
 * @since 2022-07-12
 */
public interface ITeacherService{
    PageDTO<TeacherPageVO> queryTeacherPage(UserPageQuery pageQuery);

}
