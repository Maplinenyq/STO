package com.sto.module.teacher.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import com.sto.module.teacher.dto.TeacherRequest;
import com.sto.module.teacher.entity.Teacher;
import com.sto.module.teacher.entity.UserTeacher;
import com.sto.module.teacher.mapper.TeacherMapper;
import com.sto.module.teacher.mapper.UserTeacherMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TeacherService extends ServiceImpl<TeacherMapper, Teacher> {

    private final UserTeacherMapper userTeacherMapper;

    /** 教师列表：管理员看全部，学生只看启用的；按排序值、ID 升序。 */
    public List<Teacher> list(String keyword, boolean admin) {
        LambdaQueryWrapper<Teacher> query = Wrappers.<Teacher>lambdaQuery();
        if (!admin) {
            query.eq(Teacher::getEnabled, true);
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            query.and(w -> w.like(Teacher::getName, kw)
                    .or().like(Teacher::getTags, kw));
        }
        query.orderByAsc(Teacher::getSortOrder).orderByAsc(Teacher::getId);
        return list(query);
    }

    public Teacher getRequired(Long id) {
        Teacher teacher = id == null ? null : getById(id);
        if (teacher == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "教师不存在");
        }
        return teacher;
    }

    public Teacher create(TeacherRequest request) {
        if (request == null || !StringUtils.hasText(request.name())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "教师名称不能为空");
        }
        Teacher teacher = new Teacher();
        apply(teacher, request);
        save(teacher);
        return teacher;
    }

    public Teacher update(Long id, TeacherRequest request) {
        Teacher teacher = getRequired(id);
        if (request == null || !StringUtils.hasText(request.name())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "教师名称不能为空");
        }
        apply(teacher, request);
        updateById(teacher);
        return teacher;
    }

    public void delete(Long id) {
        getRequired(id);
        removeById(id);
        // 选过该教师的学生偏好一并清除，避免残留无效引用
        userTeacherMapper.delete(Wrappers.<UserTeacher>lambdaQuery()
                .eq(UserTeacher::getTeacherId, id));
    }

    /** 当前用户选择的教师；未选择或教师已停用时返回 null。 */
    public Teacher getPreference(Long userId) {
        UserTeacher preference = userTeacherMapper.selectOne(Wrappers.<UserTeacher>lambdaQuery()
                .eq(UserTeacher::getUserId, userId));
        if (preference == null) {
            return null;
        }
        Teacher teacher = getById(preference.getTeacherId());
        if (teacher == null || !Boolean.TRUE.equals(teacher.getEnabled())) {
            return null;
        }
        return teacher;
    }

    /** 选择 / 更换教师，每个用户只保留一条记录。 */
    public Teacher setPreference(Long userId, Long teacherId) {
        Teacher teacher = getRequired(teacherId);
        if (!Boolean.TRUE.equals(teacher.getEnabled())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该教师当前不可选择");
        }
        UserTeacher preference = userTeacherMapper.selectOne(Wrappers.<UserTeacher>lambdaQuery()
                .eq(UserTeacher::getUserId, userId));
        if (preference == null) {
            preference = new UserTeacher();
            preference.setUserId(userId);
            preference.setTeacherId(teacherId);
            userTeacherMapper.insert(preference);
        } else {
            preference.setTeacherId(teacherId);
            userTeacherMapper.updateById(preference);
        }
        return teacher;
    }

    private void apply(Teacher teacher, TeacherRequest request) {
        teacher.setName(request.name().trim());
        teacher.setSubject(trimToNull(request.subject()));
        teacher.setAvatarUrl(trimToNull(request.avatarUrl()));
        String modelType = StringUtils.hasText(request.modelType()) ? request.modelType().trim() : "live2d";
        if (!"live2d".equals(modelType) && !"image".equals(modelType)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "形象类型只能是 live2d 或 image");
        }
        if ("live2d".equals(modelType) && !StringUtils.hasText(request.live2dModel())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请填写 Live2D 模型路径");
        }
        teacher.setModelType(modelType);
        teacher.setLive2dModel(trimToNull(request.live2dModel()));
        teacher.setGreeting(trimToNull(request.greeting()));
        teacher.setTags(trimToNull(request.tags()));
        teacher.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        teacher.setEnabled(request.enabled() == null || request.enabled());
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
