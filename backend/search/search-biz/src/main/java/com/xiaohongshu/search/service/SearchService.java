package com.xiaohongshu.search.service;

import com.xiaohongshu.search.api.SearchDocumentRequest;
import com.xiaohongshu.search.api.SearchPage;
import com.xiaohongshu.search.api.NoteSearchPage;
import com.xiaohongshu.search.api.UserSearchPage;
import com.xiaohongshu.search.domain.NoteSearchDocument;
import com.xiaohongshu.search.domain.UserSearchDocument;

/**
 * 搜索与索引管理业务接口。
 *
 * <p>提供综合检索、笔记检索、用户检索以及 Elasticsearch 文档的增量写入、局部更新与删除能力。
 */
public interface SearchService {

    /**
     * 综合检索文档（支持按类型与标签过滤）。
     *
     * @param queryText 搜索关键词，可为空
     * @param type      文档类型过滤条件，可为空
     * @param tag       标签过滤条件，可为空
     * @param page      页码（从 1 开始）
     * @param size      每页返回条数
     * @return 综合搜索分页结果
     */
    SearchPage search(String queryText, String type, String tag, int page, int size);

    /**
     * 分页检索笔记文档。
     *
     * @param queryText 搜索关键词，可为空
     * @param page      页码（从 1 开始）
     * @param size      每页返回条数
     * @return 笔记搜索分页结果
     */
    NoteSearchPage searchNotes(String queryText, int page, int size);

    /**
     * 分页检索用户文档。
     *
     * @param queryText 搜索关键词
     * @param page      页码（从 1 开始）
     * @param size      每页返回条数
     * @return 用户搜索分页结果
     */
    UserSearchPage searchUsers(String queryText, int page, int size);

    /**
     * 新增或全量更新笔记搜索文档。
     *
     * @param document 笔记搜索文档实体
     */
    void upsertNote(NoteSearchDocument document);

    /**
     * 新增或全量更新用户搜索文档。
     *
     * @param document 用户搜索文档实体
     */
    void upsertUser(UserSearchDocument document);

    /**
     * 局部更新指定用户的粉丝总数。
     *
     * @param id        用户文档 ID
     * @param fansTotal 最新粉丝总数
     */
    void updateUserFansTotal(String id, int fansTotal);

    void updateUserCounts(String id, int noteTotal, int fansTotal);

    void updateNoteLikeTotal(String id, int likeTotal);

    void updateNoteCounts(String id, int likeTotal, int collectTotal, int commentTotal);

    UserSearchDocument findUserForNote(String id);

    /**
     * 删除指定笔记搜索文档。
     *
     * @param id 笔记文档 ID
     */
    void deleteNote(String id);

    /**
     * 删除指定用户搜索文档。
     *
     * @param id 用户文档 ID
     */
    void deleteUser(String id);

    /**
     * 新增或更新通用搜索文档（默认非置顶）。
     *
     * @param id      文档 ID
     * @param request 文档写入请求参数
     */
    void upsert(String id, SearchDocumentRequest request);

    /**
     * 新增或更新通用搜索文档，并指定是否置顶。
     *
     * @param id      文档 ID
     * @param request 文档写入请求参数
     * @param isTop   是否置顶
     */
    void upsert(String id, SearchDocumentRequest request, boolean isTop);

    /**
     * 根据文档 ID 删除通用搜索文档。
     *
     * @param id 文档 ID
     */
    void delete(String id);
}
