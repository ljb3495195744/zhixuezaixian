package com.zhixue.message.service;

import com.zhixue.api.dto.sms.SmsInfoDTO;
import com.zhixue.api.dto.user.UserDTO;
import com.zhixue.message.domain.po.NoticeTemplate;

import java.util.List;

public interface ISmsService {
    void sendMessageByTemplate(NoticeTemplate noticeTemplate, List<UserDTO> users);

    void sendMessage(SmsInfoDTO smsInfoDTO);

    void sendMessageAsync(SmsInfoDTO smsInfoDTO);
}
