package com.cupk.module.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.common.exception.DatabaseException;
import com.cupk.module.user.entity.User;
import com.cupk.module.user.mapper.UserMapper;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserMapper userMapper;

    public UserService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public void save(User user) {
        int insert = userMapper.insert(user);
        if (insert <= 0) {
            throw new DatabaseException("内部数据库操作失败");
        }
    }

    public boolean existsByEmail(String email) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getEmail, email);
        return userMapper.selectCount(wrapper) > 0;
    }
}
