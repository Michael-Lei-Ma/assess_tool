package com.cbf;

import cn.hutool.core.lang.Assert;
//import com.cbf.assess.mapper.SysUserMapper;
import com.cbf.model.entity.SysUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;

/**
 * 主类测试
 *

 */
@SpringBootTest
class MainApplicationTests {

//    @Autowired
//    private SysUserMapper userMapper;
    @Test
    void contextLoads() {
        System.out.println("=============");
        System.out.println(("----- selectAll method test ------"));
//        List<SysUser> userList = userMapper.selectList(null);
        List<SysUser> userList = new ArrayList<>();
        Assert.isTrue(5 == userList.size(), "");
        userList.forEach(System.out::println);
    }

}
