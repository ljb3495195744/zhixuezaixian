package com.zhixue.user.controller;

import com.zhixue.common.domain.dto.PageDTO;
import com.zhixue.user.domain.dto.StudentFormDTO;
import com.zhixue.user.domain.query.UserPageQuery;
import com.zhixue.user.domain.vo.StudentPageVo;
import com.zhixue.user.service.IStudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 学员详情表 前端控制器
 */

@RestController
@RequestMapping("/students")
@Tag(name = "用户管理接口")
public class StudentController {

    @Autowired
    private IStudentService studentService;

    @Operation(summary = "分页查询学生信息")
    @GetMapping("/page")
    public PageDTO<StudentPageVo> queryStudentPage(UserPageQuery pageQuery){
        return studentService.queryStudentPage(pageQuery);
    }

    @Operation(summary = "学员注册")
    @PostMapping("/register")
    public void registerStudent(@RequestBody StudentFormDTO studentFormDTO) {
        studentService.saveStudent(studentFormDTO);
    }

    @Operation(summary = "修改学员密码")
    @PutMapping("/password")
    public void updateMyPassword(@RequestBody StudentFormDTO studentFormDTO) {
        studentService.updateMyPassword(studentFormDTO);
    }
}
