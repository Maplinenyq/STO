package com.sto.module.courseware.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import com.sto.module.course.mapper.CourseMapper;
import com.sto.module.courseware.entity.Courseware;
import com.sto.module.courseware.entity.CoursewareFolder;
import com.sto.module.courseware.mapper.CoursewareFolderMapper;
import com.sto.module.courseware.mapper.CoursewareMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CoursewareFolderService extends ServiceImpl<CoursewareFolderMapper, CoursewareFolder> {

    private final CourseMapper courseMapper;
    private final CoursewareMapper coursewareMapper;

    /** 列出某课程指定父目录下的子文件夹，并附带文件夹内课件数量。 */
    public List<CoursewareFolder> listByParent(Long courseId, Long parentId) {
        List<CoursewareFolder> folders = list(Wrappers.<CoursewareFolder>lambdaQuery()
                .eq(CoursewareFolder::getCourseId, courseId)
                .isNull(parentId == null, CoursewareFolder::getParentId)
                .eq(parentId != null, CoursewareFolder::getParentId, parentId)
                .orderByDesc(CoursewareFolder::getPinned)
                .orderByAsc(CoursewareFolder::getId));
        for (CoursewareFolder folder : folders) {
            folder.setItemCount(countItems(folder.getId()));
        }
        return folders;
    }

    /** 列出某课程的全部文件夹，用于「移动到文件夹」选择器。 */
    public List<CoursewareFolder> listAll(Long courseId) {
        return list(Wrappers.<CoursewareFolder>lambdaQuery()
                .eq(CoursewareFolder::getCourseId, courseId)
                .orderByAsc(CoursewareFolder::getId));
    }

    public CoursewareFolder create(Long courseId, Long parentId, String name) {
        if (courseId == null || courseMapper.selectById(courseId) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "课程不存在");
        }
        if (!StringUtils.hasText(name)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件夹名称不能为空");
        }
        String folderName = name.trim();
        if (folderName.length() > 128) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件夹名称过长");
        }
        Long exists = count(Wrappers.<CoursewareFolder>lambdaQuery()
                .eq(CoursewareFolder::getCourseId, courseId)
                .isNull(parentId == null, CoursewareFolder::getParentId)
                .eq(parentId != null, CoursewareFolder::getParentId, parentId)
                .eq(CoursewareFolder::getName, folderName));
        if (exists != null && exists > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "同级目录下已存在同名文件夹");
        }
        CoursewareFolder folder = new CoursewareFolder();
        folder.setCourseId(courseId);
        folder.setParentId(parentId);
        folder.setName(folderName);
        folder.setPinned(false);
        save(folder);
        folder.setItemCount(0L);
        return folder;
    }

    /** 编辑文件夹：只更新传入的字段（改名 / 置顶）。 */
    public CoursewareFolder update(Long id, String name, Boolean pinned) {
        CoursewareFolder folder = getById(id);
        if (folder == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "文件夹不存在");
        }
        if (StringUtils.hasText(name)) {
            String newName = name.trim();
            if (newName.length() > 128) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "文件夹名称过长");
            }
            Long exists = count(Wrappers.<CoursewareFolder>lambdaQuery()
                    .eq(CoursewareFolder::getCourseId, folder.getCourseId())
                    .isNull(folder.getParentId() == null, CoursewareFolder::getParentId)
                    .eq(folder.getParentId() != null, CoursewareFolder::getParentId, folder.getParentId())
                    .eq(CoursewareFolder::getName, newName)
                    .ne(CoursewareFolder::getId, id));
            if (exists != null && exists > 0) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "同级目录下已存在同名文件夹");
            }
            folder.setName(newName);
        }
        if (pinned != null) {
            folder.setPinned(pinned);
        }
        updateById(folder);
        folder.setItemCount(countItems(id));
        return folder;
    }

    /** 删除文件夹：非空（含课件或子文件夹）时拒绝，避免误删课件内容。 */
    public void delete(Long id) {
        CoursewareFolder folder = getById(id);
        if (folder == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "文件夹不存在");
        }
        Long children = count(Wrappers.<CoursewareFolder>lambdaQuery()
                .eq(CoursewareFolder::getParentId, id));
        Long items = countItems(id);
        if ((children != null && children > 0) || items > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件夹不为空，请先移走或删除其中的内容");
        }
        removeById(id);
    }

    private long countItems(Long folderId) {
        Long count = coursewareMapper.selectCount(Wrappers.<Courseware>lambdaQuery()
                .eq(Courseware::getFolderId, folderId));
        return count == null ? 0 : count;
    }
}
