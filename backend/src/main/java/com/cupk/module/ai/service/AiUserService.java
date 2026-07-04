package com.cupk.module.ai.service;

import com.cupk.module.user.entity.User;
import com.cupk.module.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AiUserService {

    private final UserMapper userMapper;

    public Map<String, Object> checkUnlockStatus(Integer userId) {
        User user = userMapper.selectById(userId);
        Map<String, Object> result = new HashMap<>();
        result.put("unlocked", user.getAiUnlocked() != null && user.getAiUnlocked() == 1);
        return result;
    }
}
