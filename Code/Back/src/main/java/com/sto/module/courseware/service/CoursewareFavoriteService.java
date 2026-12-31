package com.sto.module.courseware.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import com.sto.module.courseware.entity.Courseware;
import com.sto.module.courseware.entity.CoursewareFavorite;
import com.sto.module.courseware.entity.CoursewareFolder;
import com.sto.module.courseware.mapper.CoursewareFavoriteMapper;
import com.sto.module.courseware.mapper.CoursewareFolderMapper;
import com.sto.module.courseware.mapper.CoursewareMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CoursewareFavoriteService extends ServiceImpl<CoursewareFavoriteMapper, CoursewareFavorite> {

    private final CoursewareMapper coursewareMapper;
    private final CoursewareFolderMapper folderMapper;
    private final CoursewareTitleService titleService;

    /** 收藏（幂等）：已收藏时不重复插入，folderId 为用户的个人文件夹。 */
    public void add(Long userId, Long coursewareId, Long folderId) {
        long exists = count(Wrappers.<CoursewareFavorite>lambdaQuery()
                .eq(CoursewareFavorite::getUserId, userId)
                .eq(CoursewareFavorite::getCoursewareId, coursewareId));
        if (exists > 0) {
            return;
        }
        CoursewareFavorite favorite = new CoursewareFavorite();
        favorite.setUserId(userId);
        favorite.setCoursewareId(coursewareId);
        favorite.setFolderId(folderId);
        save(favorite);
    }

    public void remove(Long userId, Long coursewareId) {
        remove(Wrappers.<CoursewareFavorite>lambdaQuery()
                .eq(CoursewareFavorite::getUserId, userId)
                .eq(CoursewareFavorite::getCoursewareId, coursewareId));
    }

    /** 我的收藏课件，按收藏先后倒序；folderId 为 null 查根目录，否则查指定个人文件夹。 */
    public List<Courseware> listCourseware(Long userId, Long folderId) {
        List<CoursewareFavorite> favorites = list(Wrappers.<CoursewareFavorite>lambdaQuery()
                .eq(CoursewareFavorite::getUserId, userId)
                .isNull(folderId == null, CoursewareFavorite::getFolderId)
                .eq(folderId != null, CoursewareFavorite::getFolderId, folderId)
                .orderByDesc(CoursewareFavorite::getId));
        if (favorites.isEmpty()) {
            return List.of();
        }
        List<Long> ids = favorites.stream().map(CoursewareFavorite::getCoursewareId).toList();
        Map<Long, Courseware> byId = coursewareMapper.selectByIds(ids).stream()
                .collect(Collectors.toMap(Courseware::getId, c -> c));
        List<Courseware> result = ids.stream().map(byId::get).filter(Objects::nonNull).toList();
        titleService.enrich(result);
        return result;
    }

    /** 把收藏移动到个人文件夹（folderId 为 null 表示移回根目录），只影响自己的收藏，不动原课件。 */
    public void moveFolder(Long userId, Long coursewareId, Long folderId) {
        CoursewareFavorite favorite = getOne(Wrappers.<CoursewareFavorite>lambdaQuery()
                .eq(CoursewareFavorite::getUserId, userId)
                .eq(CoursewareFavorite::getCoursewareId, coursewareId));
        if (favorite == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "尚未收藏该课件");
        }
        if (folderId != null) {
            CoursewareFolder folder = folderMapper.selectById(folderId);
            if (folder == null || !userId.equals(folder.getUserId())) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "只能移动到自己的文件夹");
            }
        }
        favorite.setFolderId(folderId);
        updateById(favorite);
    }
}
