package com.cupk.module.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.common.exception.BusinessException;
import com.cupk.common.exception.DatabaseException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.module.user.entity.User;
import com.cupk.module.user.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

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

    public void updateById(User user) {
        user.setUpdateTime(LocalDateTime.now());
        int updated = userMapper.updateById(user);
        if (updated <= 0) {
            throw new DatabaseException("内部数据库操作失败");
        }
    }

    public boolean existsByEmail(String email) {
        return userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getEmail, email)) > 0;
    }

    public User findByEmail(String email) {
        return userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getEmail, email));
    }

    public User findByUsername(String username) {
        return userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
    }

    public User findByAccount(String account) {
        User user = findByEmail(account);
        if (user != null) {
            return user;
        }
        return findByUsername(account);
    }

    public User getById(Integer userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        return user;
    }

    public void updateLastLoginTime(Integer userId) {
        User user = new User();
        user.setId(userId);
        user.setLastLoginTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
    }
}
