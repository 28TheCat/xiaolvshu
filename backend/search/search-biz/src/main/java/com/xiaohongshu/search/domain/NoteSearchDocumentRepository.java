package com.xiaohongshu.search.domain;

import java.util.List;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

/**
 * 笔记搜索文档 Elasticsearch 数据访问仓库。
 */
public interface NoteSearchDocumentRepository extends ElasticsearchRepository<NoteSearchDocument, String> {

    /**
     * 统计指定创作者名下的已索引笔记数量。
     *
     * @param creatorId 创作者用户 ID
     * @return 笔记文档总数
     */
    long countByCreatorId(Long creatorId);

    /**
     * 查询指定创作者名下的全部已索引笔记文档。
     *
     * @param creatorId 创作者用户 ID
     * @return 笔记搜索文档列表
     */
    List<NoteSearchDocument> findAllByCreatorId(Long creatorId);
}
