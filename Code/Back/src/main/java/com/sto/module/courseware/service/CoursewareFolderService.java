package com.sto.module.courseware.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import com.sto.module.course.mapper.CourseMapper;
import com.sto.module.courseware.entity.Courseware;
import com.sto.module.courseware.entity.CoursewareFavorite;
import com.sto.module.courseware.entity.CoursewareFolder;
import com.sto.module.courseware.mapper.CoursewareFavoriteMapper;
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
    private final CoursewareFavoriteMapper favoriteMapper;

    /**
     * 列出指定父目录下的文件夹，并附带内容数量。
     * 管理员操作共享文件夹（user_id 为空），学生只能看到自己的个人文件夹，数量按各自收藏计算。
     */
    public List<CoursewareFolder> listByParent(Long courseId, Long parentId, Long userId, boolean admin) {
        List<CoursewareFolder> folders = list(ownerQuery(courseId, userId, admin)
                .isNull(parentId == null, CoursewareFolder::getParentId)
                .eq(parentId != null, CoursewareFolder::getParentId, parentId)
                .orderByDesc(CoursewareFolder::getPinned)
                .orderByAsc(CoursewareFolder::getId));
        for (CoursewareFolder folder : folders) {
            folder.setItemCount(admin ? countItems(folder.getId()) : countFavorites(folder.getId(), userId));
        }
        return folders;
    }

    /** 列出全部文件夹，用于「移动到文件夹」选择器。 */
    public List<CoursewareFolder> listAll(Long courseId, Long userId, boolean admin) {
        return list(ownerQuery(courseId, userId, admin).orderByAsc(CoursewareFolder::getId));
    }

    public CoursewareFolder create(Long courseId, Long parentId, String name, Long userId, boolean admin) {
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
        if (parentId != null) {
            checkOwner(getRequired(parentId), userId, admin);
        }
        Long exists = count(ownerQuery(courseId, userId, admin)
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
        folder.setUserId(admin ? null : userId);
        save(folder);
        folder.setItemCount(0L);
        return folder;
    }

    /** 编辑文件夹：只更新传入的字段（改名 / 置顶）。 */
    public CoursewareFolder update(Long id, String name, Boolean pinned, Long userId, boolean admin) {
        CoursewareFolder folder = getRequired(id);
        checkOwner(folder, userId, admin);
        if (StringUtils.hasText(name)) {
            String newName = name.trim();
            if (newName.length() > 128) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "文件夹名称过长");
            }
            Long exists = count(ownerQuery(folder.getCourseId(), userId, admin)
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
        folder.setItemCount(admin ? countItems(id) : countFavorites(id, userId));
        return folder;
    }

    /** 删除文件夹：非空（含内容或子文件夹）时拒绝，避免误删。 */
    public void delete(Long id, Long userId, boolean admin) {
        CoursewareFolder folder = getRequired(id);
        checkOwner(folder, userId, admin);
        Long children = count(Wrappers.<CoursewareFolder>lambdaQuery()
                .eq(CoursewareFolder::getParentId, id));
        long items = admin ? countItems(id) : countFavorites(id, userId);
        if ((children != null && children > 0) || items > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件夹不为空，请先移走或删除其中的内容");
        }
        removeById(id);
    }

    private CoursewareFolder getRequired(Long id) {
        CoursewareFolder folder = getById(id);
        if (folder == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "文件夹不存在");
        }
        return folder;
    }

    /** 共享文件夹只有管理员能动，个人文件夹只有本人能动。 */
    private void checkOwner(CoursewareFolder folder, Long userId, boolean admin) {
        if (admin) {
            if (folder.getUserId() != null) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "不能操作学生的个人文件夹");
            }
        } else if (!userId.equals(folder.getUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能操作自己的文件夹");
        }
    }

    private LambdaQueryWrapper<CoursewareFolder> ownerQuery(Long courseId, Long userId, boolean admin) {
        return Wrappers.<CoursewareFolder>lambdaQuery()
                .eq(CoursewareFolder::getCourseId, courseId)
                .isNull(admin, CoursewareFolder::getUserId)
                .eq(!admin, CoursewareFolder::getUserId, userId);
    }

    private long countItems(Long folderId) {
        Long count = coursewareMapper.selectCount(Wrappers.<Courseware>lambdaQuery()
                .eq(Courseware::getFolderId, folderId));
        return count == null ? 0 : count;
    }

    private long countFavorites(Long folderId, Long userId) {
        Long count = favoriteMapper.selectCount(Wrappers.<CoursewareFavorite>lambdaQuery()
                .eq(CoursewareFavorite::getFolderId, folderId)
                .eq(CoursewareFavorite::getUserId, userId));
        return count == null ? 0 : count;
    }
}
