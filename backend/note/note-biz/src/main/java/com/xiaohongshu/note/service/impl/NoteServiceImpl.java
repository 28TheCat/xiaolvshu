package com.xiaohongshu.note.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.note.rpc.DistributedIdGeneratorRpcService;
import com.xiaohongshu.note.rpc.NoteContentRpcService;
import com.xiaohongshu.note.rpc.CountRpcService;
import com.xiaohongshu.count.model.dto.rsp.FindNoteCountsByIdRspDTO;
import com.xiaohongshu.note.constant.MQConstants;
import com.xiaohongshu.note.mapper.TopicDOMapper;
import com.xiaohongshu.note.enums.NoteStatusEnum;
import com.xiaohongshu.note.enums.NoteTypeEnum;
import com.xiaohongshu.note.enums.NoteVisibilityEnum;
import com.xiaohongshu.note.enums.ResponseCodeEnum;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.note.mapper.NoteDOMapper;
import com.xiaohongshu.note.mapper.NoteLikeMapper;
import com.xiaohongshu.note.model.dataobject.NoteDO;
import com.xiaohongshu.note.model.dto.NoteUnlikeEvent;
import com.xiaohongshu.note.api.PublishNoteRequest;
import com.xiaohongshu.note.api.NoteCursorPage;
import com.xiaohongshu.note.api.NoteCardDTO;
import com.xiaohongshu.note.api.PagedItems;
import com.xiaohongshu.note.api.UserInteractionNoteView;
import com.xiaohongshu.note.model.dataobject.UserInteractionNoteRow;
import com.xiaohongshu.user.model.dto.req.FindUsersByIdsReqDTO;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import com.xiaohongshu.note.model.vo.FindNoteDetailRspVO;
import com.xiaohongshu.note.model.vo.FindPublishedNoteListReqVO;
import com.xiaohongshu.note.model.vo.UpdateNoteReqVO;
import com.xiaohongshu.note.model.vo.TopNoteReqVO;
import com.xiaohongshu.note.model.vo.UpdateNoteVisibleOnlyMeReqVO;
import com.xiaohongshu.note.service.NoteDetailCache;
import com.xiaohongshu.user.api.UserFeignApi;
import com.xiaohongshu.user.model.dto.req.FindUserByIdReqDTO;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.constant.RedisKeyConstants;
import com.xiaohongshu.note.enums.NoteUnlikeLuaResultEnum;
import java.time.format.DateTimeFormatter;
import com.xiaohongshu.note.service.NoteService;
import com.xiaohongshu.note.service.NoteService.Note;
import com.xiaohongshu.note.service.NoteService.PublishPayload;
import com.xiaohongshu.note.service.NoteService.PublishedNote;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;
import java.util.concurrent.CompletionException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.concurrent.TimeoutException;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.apache.rocketmq.client.producer.SendCallback;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronization;

/** 实现笔记业务流程，并通过正文 UUID 关联 MySQL 元数据与 KV 正文存储。 */
@Service
public class NoteServiceImpl implements NoteService {
    private static final Logger log = LoggerFactory.getLogger(NoteServiceImpl.class);
    private static final long DEFAULT_DETAIL_TIMEOUT_MS = 3000;
    private static final int MAX_NOTE_PAGE_SIZE = 100;

    private final NoteContentRpcService kv;
    private final NoteDOMapper notes;
    private final DistributedIdGeneratorRpcService ids;
    private final ObjectMapper objectMapper;
    private final TopicDOMapper topics;
    private final UserFeignApi users;
    private final Executor noteDetailExecutor;
    private final long detailTimeoutNanos;
    @Autowired(required = false)
    private CountRpcService countRpcService;
    @Autowired(required = false)
    private StringRedisTemplate redis;
    @Autowired(required = false)
    private NoteLikeMapper noteLikes;
    @Autowired(required = false)
    private NoteDetailCache detailCache;
    @Autowired(required = false)
    private RocketMQTemplate rocketMQTemplate;

    /** 创建不依赖话题查询的兼容构造器。 */
    public NoteServiceImpl(NoteContentRpcService kv, NoteDOMapper notes,
            DistributedIdGeneratorRpcService ids,
            ObjectMapper objectMapper) {
        this(kv, notes, ids, objectMapper, null, null, Runnable::run);
    }

    /** 创建不带用户 RPC 客户端的兼容构造器。 */
    public NoteServiceImpl(NoteContentRpcService kv, NoteDOMapper notes,
            DistributedIdGeneratorRpcService ids, ObjectMapper objectMapper, TopicDOMapper topics) {
        this(kv, notes, ids, objectMapper, topics, null, Runnable::run);
    }

    /** 注入笔记正文、元数据、话题、ID 生成和用户资料 RPC 依赖。 */
    public NoteServiceImpl(NoteContentRpcService kv, NoteDOMapper notes,
            DistributedIdGeneratorRpcService ids, ObjectMapper objectMapper, TopicDOMapper topics,
            UserFeignApi users) {
        this(kv, notes, ids, objectMapper, topics, users, Runnable::run);
    }

    public NoteServiceImpl(NoteContentRpcService kv, NoteDOMapper notes,
            DistributedIdGeneratorRpcService ids, ObjectMapper objectMapper, TopicDOMapper topics,
            UserFeignApi users, Executor noteDetailExecutor) {
        this(kv, notes, ids, objectMapper, topics, users, noteDetailExecutor, DEFAULT_DETAIL_TIMEOUT_MS);
    }

    /** 注入详情查询专用执行器和下游汇总等待上限。 */
    @Autowired
    public NoteServiceImpl(NoteContentRpcService kv, NoteDOMapper notes,
            DistributedIdGeneratorRpcService ids, ObjectMapper objectMapper, TopicDOMapper topics,
            UserFeignApi users, @Qualifier("noteDetailExecutor") Executor noteDetailExecutor,
            @Value("${note.detail.timeout-ms:3000}") long detailTimeoutMs) {
        if (detailTimeoutMs <= 0) {
            throw new IllegalArgumentException("note.detail.timeout-ms must be positive");
        }
        this.kv = kv;
        this.notes = notes;
        this.ids = ids;
        this.objectMapper = objectMapper;
        this.topics = topics;
        this.users = users;
        this.noteDetailExecutor = noteDetailExecutor;
        this.detailTimeoutNanos = TimeUnit.MILLISECONDS.toNanos(detailTimeoutMs);
    }

    /** 创建正文并写入笔记元数据；元数据写入失败时尝试删除已保存正文。 */
    @Override
    public Note create(long ownerId, String content) {
        long noteId = ids.nextNoteId();
        UUID contentUuid = UUID.randomUUID();
        kv.addNoteContent(contentUuid, content);

        try {
            NoteDO metadata = new NoteDO();
            metadata.setId(noteId);
            metadata.setContentUuid(contentUuid.toString());
            metadata.setTitle("");
            metadata.setIsContentEmpty(false);
            metadata.setCreatorId(ownerId);
            metadata.setIsTop(false);
            metadata.setType(0);
            metadata.setImgUris("");
            metadata.setVisible(0);
            metadata.setCreateTime(LocalDateTime.now());
            metadata.setUpdateTime(metadata.getCreateTime());
            metadata.setStatus(NoteStatusEnum.BE_EXAMINE.getCode());
            if (notes.insertSelective(metadata) != 1) {
                throw new IllegalStateException("MySQL did not save note metadata");
            }
        } catch (RuntimeException exception) {
            rollbackContent(contentUuid, exception);
            throw exception;
        }
        return new Note(contentUuid, content);
    }

    /** 校验发布内容，保存正文及元数据，并返回可供接口层组装的发布结果。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PublishedNote publish(long ownerId, PublishNoteRequest request) {
        // 发布接口类型编码从 1 开始，持久化枚举编码从 0 开始。
        // The publish API uses 1/2 while persisted note types use enum codes 0/1.
        NoteTypeEnum noteType = request == null || request.type() == null
                ? null : NoteTypeEnum.getByCode(request.type() - 1);
        if (noteType == null) {
            throw new BizException(ResponseCodeEnum.NOTE_TYPE_INVALID);
        }
        if (request.categoryId() == null || request.categoryId() <= 0) {
            throw new BizException(ResponseCodeEnum.TOPIC_INVALID);
        }
        if (noteType == NoteTypeEnum.IMAGE_TEXT && (request.images() == null || request.images().isEmpty()
                || request.images().stream().anyMatch(image -> image == null || image.isNull()
                        || imageUri(image) == null || imageUri(image).isBlank()))) {
            throw new BizException(ResponseCodeEnum.NOTE_IMAGE_REQUIRED);
        }
        if (noteType == NoteTypeEnum.VIDEO && (videoUrl(request.video()) == null || videoUrl(request.video()).isBlank())) {
            throw new BizException(ResponseCodeEnum.NOTE_VIDEO_URL_REQUIRED);
        }

        long noteId = ids.nextNoteId();
        boolean hasContent = request.content() != null && !request.content().isBlank();
        UUID contentUuid = hasContent ? UUID.randomUUID() : null;
        String storedContent = encodeContent(request);

        NoteDO metadata = new NoteDO();
        metadata.setId(noteId);
        metadata.setContentUuid(contentUuid == null ? null : contentUuid.toString());
        metadata.setTitle(request.title());
        metadata.setIsContentEmpty(request.content() == null || request.content().isBlank());
        metadata.setCreatorId(ownerId);
        metadata.setTopicId(request.categoryId());
        metadata.setTopicName(topics == null ? null : topics.selectNameByPrimaryKey(request.categoryId()));
        metadata.setIsTop(false);
        metadata.setType(request.type() == 1 ? 0 : 1);
        metadata.setImgUris(noteType == NoteTypeEnum.IMAGE_TEXT
                ? request.images().stream().map(NoteServiceImpl::imageUri).collect(java.util.stream.Collectors.joining(",")) : null);
        metadata.setVideoUri(videoUrl(request.video()));
        metadata.setVisible(0);
        LocalDateTime now = LocalDateTime.now();
        metadata.setCreateTime(now);
        metadata.setUpdateTime(now);
        metadata.setStatus(NoteStatusEnum.BE_EXAMINE.getCode());
        if (hasContent) {
            kv.addNoteContent(contentUuid, storedContent);
        }
        try {
            if (notes.insert(metadata) != 1) {
                throw new IllegalStateException("MySQL did not save note metadata");
            }
            List<Long> mentionUserIds = request.mentionUserIds() == null ? List.of()
                    : request.mentionUserIds().stream().filter(Objects::nonNull).distinct().sorted().toList();
            if (!mentionUserIds.isEmpty()) notes.insertMentions(noteId, mentionUserIds);
        } catch (RuntimeException exception) {
            if (hasContent) rollbackContent(contentUuid, exception);
            throw exception;
        }
        sendNoteOperateEvent(ownerId, noteId, 1);
        return new PublishedNote(contentUuid, new PublishPayload(request.title(), request.content(),
                request.images(), request.video(), request.imageDescriptions(), request.tags(),
                request.categoryId(), request.type(), 2));
    }

    /** 查询用户自己的笔记摘要，使用多取一条的方式生成下一页游标。 */
    @Override
    public NoteCursorPage<NoteCardDTO> findMine(long ownerId, Long cursor, int size) {
        if (ownerId <= 0) {
            throw new IllegalArgumentException("ownerId must be positive");
        }
        if (cursor != null && cursor <= 0) {
            throw new IllegalArgumentException("cursor must be positive");
        }
        if (size < 1 || size > MAX_NOTE_PAGE_SIZE) {
            throw new IllegalArgumentException("size must be between 1 and " + MAX_NOTE_PAGE_SIZE);
        }
        List<NoteDO> rows = notes.selectMineByCursor(ownerId, cursor, size + 1);
        boolean hasMore = rows.size() > size;
        List<NoteDO> pageRows = hasMore ? rows.subList(0, size) : rows;
        List<NoteCardDTO> items = pageRows.stream()
                .map(note -> toCard(note, null, null, null))
                .toList();
        Long nextCursor = hasMore && !pageRows.isEmpty()
                ? pageRows.get(pageRows.size() - 1).getId() : null;
        return new NoteCursorPage<>(items, nextCursor, hasMore);
    }

    @Override
    public boolean isOwner(long ownerId, long noteId) {
        if (ownerId <= 0 || noteId <= 0) return false;
        NoteDO note = notes.selectByPrimaryKey(noteId);
        return note != null && Objects.equals(note.getCreatorId(), ownerId);
    }

    @Override
    public Long findAuthorId(long noteId) {
        if (noteId <= 0) return null;
        NoteDO note = notes.selectByPrimaryKey(noteId);
        return note == null ? null : note.getCreatorId();
    }

    /** 并发读取作者资料和笔记计数，组装个人主页已发布笔记列表。 */
    @Override
    public NoteCursorPage<NoteCardDTO> findPublishedNotes(FindPublishedNoteListReqVO request,
            String authorization) {
        if (request == null || request.getUserId() == null || request.getUserId() <= 0) {
            throw new IllegalArgumentException("userId must be positive");
        }
        Long cursor = request.getCursor();
        if (cursor != null && cursor <= 0) throw new IllegalArgumentException("cursor must be positive");
        int size = request.resolveSize();
        if (size < 1 || size > MAX_NOTE_PAGE_SIZE) {
            throw new IllegalArgumentException("size must be between 1 and " + MAX_NOTE_PAGE_SIZE);
        }

        List<NoteDO> rows = notes.selectPublishedByCreatorCursor(request.getUserId(), cursor, size + 1);
        boolean hasMore = rows.size() > size;
        List<NoteDO> page = hasMore ? rows.subList(0, size) : rows;
        List<NoteCardDTO> items = new ArrayList<>(page.size());
        for (NoteDO row : page) items.add(toCard(row, null, null, "0"));
        Long nextCursor = hasMore && !page.isEmpty() ? page.get(page.size() - 1).getId() : null;
        if (page.isEmpty()) return new NoteCursorPage<>(items, null, false);

        CompletableFuture<FindUserByIdRspDTO> userFuture = CompletableFuture.supplyAsync(() -> {
            if (users == null || authorization == null || authorization.isBlank()) return null;
            FindUserByIdReqDTO userRequest = new FindUserByIdReqDTO();
            userRequest.setId(request.getUserId());
            Response<FindUserByIdRspDTO> response = users.findById(authorization, userRequest);
            return response == null || !response.isSuccess() ? null : response.getData();
        }, noteDetailExecutor).exceptionally(failure -> {
            log.warn("查询主页作者资料失败, userId: {}", request.getUserId(), failure);
            return null;
        });
        CompletableFuture<List<FindNoteCountsByIdRspDTO>> countFuture = CompletableFuture.supplyAsync(() ->
                countRpcService == null ? List.<FindNoteCountsByIdRspDTO>of()
                        : countRpcService.findByNoteIds(page.stream().map(NoteDO::getId).toList()),
                noteDetailExecutor).exceptionally(failure -> {
            log.warn("查询主页笔记计数失败, userId: {}", request.getUserId(), failure);
            return List.<FindNoteCountsByIdRspDTO>of();
        });
        CompletableFuture.allOf(userFuture, countFuture).join();
        FindUserByIdRspDTO author = userFuture.join();
        if (author != null) {
            items.replaceAll(item -> new NoteCardDTO(item.noteId(), item.type(), item.cover(), item.videoUri(),
                    item.title(), item.creatorId(), author.nickName(), author.avatar(), item.likeTotal(),
                    item.isTop(), item.visible(), item.status(), item.createTime()));
        }
        Map<Long, Long> likes = new HashMap<>();
        for (FindNoteCountsByIdRspDTO count : countFuture.join()) {
            if (count != null && count.noteId() != null && count.likeTotal() != null) {
                likes.putIfAbsent(count.noteId(), count.likeTotal());
            }
        }
        items.replaceAll(item -> new NoteCardDTO(item.noteId(), item.type(), item.cover(), item.videoUri(),
                item.title(), item.creatorId(), item.nickname(), item.avatar(),
                Long.toString(likes.getOrDefault(item.noteId(), 0L)), item.isTop(), item.visible(),
                item.status(), item.createTime()));
        return new NoteCursorPage<>(items, nextCursor, hasMore);
    }

    /** Page through a user's active likes or collections, returning public note cards. */
    @Override
    public PagedItems<UserInteractionNoteView> findUserInteractionNotes(long userId, boolean collections, int page, int limit) {
        if (userId <= 0) throw new IllegalArgumentException("userId must be positive");
        if (page < 1 || limit < 1 || limit > 100) {
            throw new IllegalArgumentException("page must be positive and limit must be between 1 and 100");
        }
        int offset = Math.multiplyExact(page - 1, limit);
        long total = collections ? notes.countUserCollectedNotes(userId) : notes.countUserLikedNotes(userId);
        List<UserInteractionNoteRow> rows = collections
                ? notes.selectUserCollectedNotes(userId, offset, limit)
                : notes.selectUserLikedNotes(userId, offset, limit);
        Map<Long, FindUserByIdRspDTO> authors = Map.of();
        List<Long> creatorIds = rows.stream().map(UserInteractionNoteRow::getCreatorId).filter(Objects::nonNull)
                .distinct().toList();
        if (!creatorIds.isEmpty() && users != null) {
            try {
                Response<List<FindUserByIdRspDTO>> response = users.findPublicFeedAuthors(new FindUsersByIdsReqDTO(creatorIds));
                if (response != null && response.isSuccess() && response.getData() != null) {
                    authors = response.getData().stream().filter(Objects::nonNull)
                            .collect(java.util.stream.Collectors.toMap(FindUserByIdRspDTO::id,
                                    java.util.function.Function.identity(), (first, ignored) -> first));
                }
            } catch (RuntimeException exception) {
                log.warn("查询互动列表作者资料失败, userId: {}", userId, exception);
            }
        }
        Map<Long, FindUserByIdRspDTO> authorMap = authors;
        List<UserInteractionNoteView> items = rows.stream().map(row -> {
            FindUserByIdRspDTO author = authorMap.get(row.getCreatorId());
            return new UserInteractionNoteView(row.getNoteId(), row.getType(), row.getCover(), row.getVideoUri(),
                    row.getTitle(), row.getCreatorId(), author == null ? null : author.nickName(),
                    author == null ? null : author.avatar(), row.getLikeTotal() == null ? 0 : row.getLikeTotal(),
                    row.getCollectTotal() == null ? 0 : row.getCollectTotal(),
                    row.getCommentTotal() == null ? 0 : row.getCommentTotal(), !collections, collections,
                    row.getIsTop(), row.getVisible(), NoteStatusEnum.toApiCode(row.getStatus()), row.getCreateTime());
        }).toList();
        int pages = total == 0 ? 0 : Math.toIntExact((total + limit - 1) / limit);
        return new PagedItems<>(items, page, limit, total, pages);
    }

    private static NoteCardDTO toCard(NoteDO note, String nickname, String avatar, String likeTotal) {
        String images = note.getImgUris();
        String cover = images == null || images.isBlank() ? note.getVideoUri() : images.split(",", 2)[0];
        return new NoteCardDTO(note.getId(), note.getType(), cover, note.getVideoUri(), note.getTitle(),
                note.getCreatorId(), nickname, avatar, likeTotal, note.getIsTop(), note.getVisible(),
                NoteStatusEnum.toApiCode(note.getStatus()), note.getCreateTime());
    }

    /** 更新笔记正文和元数据，并校验请求用户为笔记作者。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateNote(long ownerId, UpdateNoteReqVO request) {
        NoteDO metadata = notes.lockById(request.getId());
        if (metadata == null || !Long.valueOf(ownerId).equals(metadata.getCreatorId())) throw notFound();
        NoteTypeEnum noteType = NoteTypeEnum.getByCode(request.getType());
        if (noteType == null) throw new BizException(ResponseCodeEnum.NOTE_TYPE_INVALID);
        if (noteType == NoteTypeEnum.IMAGE_TEXT
                && (request.getImgUris() == null || request.getImgUris().isEmpty())) {
            throw new BizException(ResponseCodeEnum.NOTE_IMAGE_REQUIRED);
        }
        if (noteType == NoteTypeEnum.VIDEO
                && (request.getVideoUri() == null || request.getVideoUri().isBlank())) {
            throw new BizException(ResponseCodeEnum.NOTE_VIDEO_URL_REQUIRED);
        }
        String topicName = metadata.getTopicName();
        if (request.getTopicId() != null) {
            topicName = request.getTopicId() > 0 && topics != null
                    ? topics.selectNameByPrimaryKey(request.getTopicId()) : null;
            if (topicName == null || topicName.isBlank()) throw new BizException(ResponseCodeEnum.TOPIC_INVALID);
        }
        List<JsonNode> images = request.getImgUris() == null ? List.<JsonNode>of()
                : request.getImgUris().stream().map(uri -> objectMapper.<JsonNode>valueToTree(uri)).toList();
        JsonNode video = request.getVideoUri() == null ? null : objectMapper.valueToTree(request.getVideoUri());
        ContentEnvelope envelope = new ContentEnvelope(request.getContent(), List.of(), Map.of(), images, video);
        String encoded = writeJson(envelope);
        metadata.setTitle(request.getTitle());
        metadata.setIsContentEmpty(request.getContent() == null || request.getContent().isBlank());
        if (request.getTopicId() != null) {
            metadata.setTopicId(request.getTopicId());
            metadata.setTopicName(topicName);
        }
        metadata.setType(noteType.getCode());
        metadata.setImgUris(noteType == NoteTypeEnum.IMAGE_TEXT ? String.join(",", request.getImgUris()) : "");
        metadata.setVideoUri(noteType == NoteTypeEnum.VIDEO ? request.getVideoUri() : "");
        if (NoteStatusEnum.REJECTED.matches(metadata.getStatus())) {
            metadata.setStatus(NoteStatusEnum.BE_EXAMINE.getCode());
        }
        replaceContent(metadata, encoded);
        if (detailCache != null) detailCache.evict(request.getId());
        sendCacheInvalidationAfterCommit(request.getId());
    }

    /** 更新当前用户笔记的置顶状态，并同步失效详情缓存。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void topNote(long ownerId, TopNoteReqVO request) {
        NoteDO target = notes.selectByPrimaryKey(request.getId());
        if (target == null || !Objects.equals(target.getCreatorId(), ownerId)
                || !NoteStatusEnum.NORMAL.matches(target.getStatus())) {
            throw new BizException(ResponseCodeEnum.NOTE_OPERATION_FORBIDDEN);
        }
        List<Long> previouslyPinnedIds = notes.selectTopNoteIdsByCreator(ownerId);
        NoteDO note = new NoteDO();
        note.setId(request.getId());
        note.setCreatorId(ownerId);
        note.setIsTop(request.getIsTop());
        note.setUpdateTime(LocalDateTime.now());
        if (notes.updateTopStatus(note) == 0) {
            throw new BizException(ResponseCodeEnum.NOTE_OPERATION_FORBIDDEN);
        }
        for (Long previouslyPinnedId : previouslyPinnedIds) {
            if (previouslyPinnedId != null && !Objects.equals(previouslyPinnedId, request.getId())) {
                sendCacheInvalidationBroadcastAfterCommit(previouslyPinnedId);
            }
        }
        sendCacheInvalidationBroadcastAfterCommit(request.getId());
    }

    /** 将笔记设置为仅自己可见，并同步清除 Redis 与所有实例的本地缓存。 */
    @Override
    public void visibleOnlyMe(long ownerId, UpdateNoteVisibleOnlyMeReqVO request) {
        NoteDO note = new NoteDO();
        note.setId(request.getId());
        note.setCreatorId(ownerId);
        note.setVisible(NoteVisibilityEnum.INVISIBLE.getCode());
        if (notes.updateVisibleOnlyMe(note) == 0) {
            throw new BizException(ResponseCodeEnum.NOTE_VISIBLE_ONLY_ME_FAILED);
        }

        if (detailCache != null) {
            detailCache.evictRedis(request.getId());
        }
        if (rocketMQTemplate == null) {
            log.warn("RocketMQ 未启用，无法广播清除笔记本地缓存, noteId: {}", request.getId());
            return;
        }
        rocketMQTemplate.syncSend(MQConstants.TOPIC_DELETE_NOTE_LOCAL_CACHE, Long.toString(request.getId()));
    }

    /** 删除当前用户拥有的笔记元数据及独立存储正文。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteNote(long ownerId, long noteId) {
        NoteDO metadata = notes.lockById(noteId);
        if (metadata == null || !Long.valueOf(ownerId).equals(metadata.getCreatorId())) throw notFound();
        retireContent(metadata);
        if (notes.deleteByPrimaryKey(noteId) != 1) throw notFound();
        sendNoteOperateEventAfterCommit(ownerId, noteId, 0);
        sendCacheInvalidationBroadcastAfterCommit(noteId);
    }

    /** 校验笔记，并通过点赞 ZSet 原子检查和移除当前用户的点赞关系。 */
    @Override
    public InteractionResult unlikeNote(long userId, long noteId) {
        ensureLikeableNote(noteId);
        ensureUserNoteLikeStateLoaded(userId);
        Long result = enqueueLikeEvent(userId, noteId, NoteUnlikeEvent.Action.UNLIKE,
                "lua/note_unlike_check_and_remove.lua");
        NoteUnlikeLuaResultEnum state = NoteUnlikeLuaResultEnum.valueOf(result);
        if (state == null) {
            throw new IllegalStateException("取消点赞 Lua 脚本返回未知结果: " + result);
        }
        // A repeated unlike is already the desired state; Lua emits no second event.
        return new InteractionResult(false, state == NoteUnlikeLuaResultEnum.NOTE_LIKED);
    }

    @Override
    public InteractionResult likeNote(long userId, long noteId) {
        ensureLikeableNote(noteId);
        ensureUserNoteLikeStateLoaded(userId);
        Long result = enqueueLikeEvent(userId, noteId, NoteUnlikeEvent.Action.LIKE,
                "lua/note_like_check_and_add.lua");
        if (result == null || (result != 0L && result != 1L)) {
            throw new IllegalStateException("点赞 Lua 脚本返回未知结果: " + result);
        }
        return new InteractionResult(true, result == 1L);
    }

    @Override
    public InteractionResult collectNote(long userId, long noteId) {
        requireCollectionMapper();
        ensureCollectionableNote(noteId);
        ensureUserNoteCollectionStateLoaded(userId);
        Long result = enqueueCollectionEvent(userId, noteId, NoteUnlikeEvent.Action.COLLECT,
                "lua/note_collect_check_and_add.lua");
        if (result == null || (result != 0L && result != 1L)) throw new IllegalStateException("收藏 Lua 脚本返回未知结果: " + result);
        return new InteractionResult(true, result == 1L);
    }

    @Override
    public InteractionResult uncollectNote(long userId, long noteId) {
        requireCollectionMapper();
        ensureCollectionableNote(noteId);
        ensureUserNoteCollectionStateLoaded(userId);
        Long result = enqueueCollectionEvent(userId, noteId, NoteUnlikeEvent.Action.UNCOLLECT,
                "lua/note_uncollect_check_and_remove.lua");
        if (result == null || (result != 0L && result != 1L)) throw new IllegalStateException("取消收藏 Lua 脚本返回未知结果: " + result);
        return new InteractionResult(false, result == 1L);
    }

    private void requireCollectionMapper() {
        if (noteLikes == null) throw new IllegalStateException("笔记收藏数据访问未配置");
    }

    private void evictCollectCountAfterCommit(long noteId) {
        if (redis == null) return;
        Runnable evict = () -> {
            try {
                redis.opsForHash().delete("count:note:" + noteId, "collectTotal");
            } catch (RuntimeException exception) {
                log.warn("失效笔记收藏计数缓存失败, noteId: {}", noteId, exception);
            }
        };
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            evict.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                evict.run();
            }
        });
    }

    private void ensureCollectionableNote(long noteId) {
        if (notes.selectByPrimaryKey(noteId) == null) throw notFound();
        if (redis == null) throw new IllegalStateException("Redis 未配置，无法更新笔记收藏状态");
    }

    private void ensureUserNoteCollectionStateLoaded(long userId) {
        String loadedKey = RedisKeyConstants.buildUserNoteCollectLoadedKey(userId);
        if (Boolean.TRUE.equals(redis.hasKey(loadedKey))) return;
        String lockKey = RedisKeyConstants.buildUserNoteCollectLoadLockKey(userId);
        String token = UUID.randomUUID().toString();
        for (int attempt = 0; attempt < 200; attempt++) {
            if (Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(lockKey, token, Duration.ofSeconds(60)))) {
                try {
                    if (Boolean.TRUE.equals(redis.hasKey(loadedKey))) return;
                    String zsetKey = RedisKeyConstants.buildUserNoteCollectZSetKey(userId);
                    List<String> ids;
                    if (Boolean.TRUE.equals(redis.hasKey(zsetKey))) {
                        var existing = redis.opsForZSet().range(zsetKey, 0, -1);
                        ids = existing == null ? new ArrayList<>() : new ArrayList<>(existing);
                    } else {
                        List<Long> stored = noteLikes.selectCollectionNoteIdsByUserId(userId);
                        ids = stored == null ? new ArrayList<>() : stored.stream().filter(Objects::nonNull).map(Object::toString).toList();
                        for (String id : ids) redis.opsForZSet().add(zsetKey, id, 0D);
                    }
                    DefaultRedisScript<Long> rebuild = new DefaultRedisScript<>();
                    rebuild.setLocation(new ClassPathResource("lua/note_like_rbitmap_rebuild.lua"));
                    rebuild.setResultType(Long.class);
                    redis.execute(rebuild, List.of(RedisKeyConstants.buildUserNoteCollectRBitmapKey(userId)), ids.toArray());
                    redis.opsForValue().set(loadedKey, "1");
                    return;
                } finally {
                    redis.execute(new DefaultRedisScript<>("if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end", Long.class), List.of(lockKey), token);
                }
            }
            if (Boolean.TRUE.equals(redis.hasKey(loadedKey))) return;
            LockSupport.parkNanos(Duration.ofMillis(50).toNanos());
            if (Thread.currentThread().isInterrupted()) throw new IllegalStateException("等待笔记收藏状态初始化被中断");
        }
        throw new IllegalStateException("初始化笔记收藏状态超时");
    }

    private Long enqueueCollectionEvent(long userId, long noteId, NoteUnlikeEvent.Action action, String scriptPath) {
        long now = System.currentTimeMillis();
        try {
            String event = objectMapper.writeValueAsString(new NoteUnlikeEvent(UUID.randomUUID(), userId, noteId, action, now));
            DefaultRedisScript<Long> script = new DefaultRedisScript<>();
            script.setLocation(new ClassPathResource(scriptPath));
            script.setResultType(Long.class);
            return redis.execute(script, List.of(RedisKeyConstants.buildUserNoteCollectZSetKey(userId),
                    RedisKeyConstants.NOTE_LIKE_UNLIKE_OUTBOX_KEY, RedisKeyConstants.NOTE_LIKE_UNLIKE_OUTBOX_SEQUENCE_KEY,
                    RedisKeyConstants.buildUserNoteCollectRBitmapKey(userId), RedisKeyConstants.buildUserNoteCollectLoadedKey(userId)),
                    Long.toString(noteId), event, Long.toString(now));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("无法序列化笔记收藏事件", e);
        }
    }

    /** 首次操作时恢复精确 ZSet，并从完整关系集建立 64 位 Roaring Bitmap。 */
    private void ensureUserNoteLikeStateLoaded(long userId) {
        if (noteLikes == null) return;
        String loadedKey = RedisKeyConstants.buildUserNoteLikeLoadedKey(userId);
        if (Boolean.TRUE.equals(redis.hasKey(loadedKey))) return;
        String lockKey = RedisKeyConstants.buildUserNoteLikeLoadLockKey(userId);
        String token = UUID.randomUUID().toString();
        for (int attempt = 0; attempt < 200; attempt++) {
            Boolean acquired = redis.opsForValue().setIfAbsent(lockKey, token, Duration.ofSeconds(60));
            if (Boolean.TRUE.equals(acquired)) {
                try {
                    if (Boolean.TRUE.equals(redis.hasKey(loadedKey))) return;
                    String zsetKey = RedisKeyConstants.buildUserNoteLikeZSetKey(userId);
                    List<String> bitmapArgs = new ArrayList<>();
                    if (Boolean.TRUE.equals(redis.hasKey(zsetKey))) {
                        var existingLikeIds = redis.opsForZSet().range(zsetKey, 0, -1);
                        if (existingLikeIds != null) bitmapArgs.addAll(existingLikeIds);
                    } else {
                        List<Long> ids = noteLikes.selectNoteIdsByUserId(userId);
                        if (ids != null) {
                            for (Long id : ids) {
                                if (id == null) continue;
                                String noteId = id.toString();
                                redis.opsForZSet().add(zsetKey, noteId, 0D);
                                bitmapArgs.add(noteId);
                            }
                        }
                    }
                    DefaultRedisScript<Long> rebuild = new DefaultRedisScript<>();
                    rebuild.setLocation(new ClassPathResource("lua/note_like_rbitmap_rebuild.lua"));
                    rebuild.setResultType(Long.class);
                    redis.execute(rebuild,
                            List.of(RedisKeyConstants.buildUserNoteLikeRBitmapKey(userId)), bitmapArgs.toArray());
                    redis.opsForValue().set(loadedKey, "1");
                    return;
                } finally {
                    redis.execute(new DefaultRedisScript<>(
                            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
                            Long.class), List.of(lockKey), token);
                }
            }
            if (Boolean.TRUE.equals(redis.hasKey(loadedKey))) return;
            LockSupport.parkNanos(Duration.ofMillis(50).toNanos());
            if (Thread.currentThread().isInterrupted()) {
                throw new IllegalStateException("等待笔记点赞状态初始化被中断");
            }
        }
        throw new IllegalStateException("初始化笔记点赞状态超时");
    }

    private void ensureLikeableNote(long noteId) {
        if (notes.selectByPrimaryKey(noteId) == null) {
            throw new BizException(ResponseCodeEnum.NOTE_NOT_FOUND);
        }
        if (redis == null) throw new IllegalStateException("Redis 未配置，无法更新笔记点赞状态");
    }

    private Long enqueueLikeEvent(long userId, long noteId, NoteUnlikeEvent.Action action, String scriptPath) {
        long occurredAt = System.currentTimeMillis();
        String event;
        try {
            event = objectMapper.writeValueAsString(
                    new NoteUnlikeEvent(UUID.randomUUID(), userId, noteId, action, occurredAt));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("无法序列化笔记点赞事件", exception);
        }
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource(scriptPath));
        script.setResultType(Long.class);
        return redis.execute(script,
                List.of(RedisKeyConstants.buildUserNoteLikeZSetKey(userId),
                        RedisKeyConstants.NOTE_LIKE_UNLIKE_OUTBOX_KEY,
                        RedisKeyConstants.NOTE_LIKE_UNLIKE_OUTBOX_SEQUENCE_KEY,
                        RedisKeyConstants.buildUserNoteLikeRBitmapKey(userId),
                        RedisKeyConstants.buildUserNoteLikeLoadedKey(userId)),
                Long.toString(noteId), event, Long.toString(occurredAt));
    }

    /** 删除指定笔记当前实例的本地详情缓存。 */
    @Override
    public void deleteNoteLocalCache(long noteId) {
        if (detailCache != null) {
            detailCache.evictLocal(noteId);
        }
    }

    /** Invalidate cached detail after an audit decision changes visibility. */
    public void evictAuditCache(long noteId) {
        invalidateCacheAndBroadcast(noteId);
    }

    /** Delete the shared Redis entry and synchronously broadcast local cache eviction. */
    private void invalidateCacheAndBroadcast(long noteId) {
        if (detailCache != null) {
            detailCache.evictRedis(noteId);
        }
        if (rocketMQTemplate == null) {
            log.warn("RocketMQ 未启用，无法广播清除笔记本地缓存, noteId: {}", noteId);
            return;
        }
        rocketMQTemplate.syncSend(MQConstants.TOPIC_DELETE_NOTE_LOCAL_CACHE, Long.toString(noteId));
    }

    /** Delete Redis and broadcast local cache eviction after a transaction commits. */
    private void sendCacheInvalidationBroadcastAfterCommit(long noteId) {
        Runnable invalidate = () -> {
            try {
                invalidateCacheAndBroadcast(noteId);
            } catch (RuntimeException exception) {
                log.error("笔记详情缓存失效广播失败, noteId: {}", noteId, exception);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    invalidate.run();
                }
            });
        } else {
            invalidate.run();
        }
    }

    /** Send the daily alignment event after the note write succeeds. */
    private void sendNoteOperateEvent(long creatorId, long noteId, int type) {
        if (rocketMQTemplate == null) {
            log.warn("RocketMQ 未启用，无法发送笔记发布/删除事件, noteId: {}", noteId);
            return;
        }
        try {
            String body = objectMapper.writeValueAsString(Map.of(
                    "creatorId", creatorId, "noteId", noteId, "type", type));
            rocketMQTemplate.syncSend(MQConstants.TOPIC_NOTE_OPERATE, body);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("序列化笔记发布/删除事件失败", exception);
        }
    }

    /** Send deletion events only after the metadata transaction commits. */
    private void sendNoteOperateEventAfterCommit(long creatorId, long noteId, int type) {
        Runnable send = () -> {
            try {
                sendNoteOperateEvent(creatorId, noteId, type);
            } catch (RuntimeException exception) {
                log.error("发送笔记发布/删除事件失败, noteId: {}", noteId, exception);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send.run();
                }
            });
        } else {
            send.run();
        }
    }

    /** Publish cache invalidation only after the metadata transaction commits. */
    private void sendCacheInvalidationAfterCommit(long noteId) {
        if (rocketMQTemplate == null) {
            log.warn("RocketMQ 未启用，无法广播笔记详情缓存失效, noteId: {}", noteId);
            return;
        }
        Runnable sendMessage = () -> {
            try {
                var message = MessageBuilder.withPayload(Long.toString(noteId)).build();
                rocketMQTemplate.asyncSend(MQConstants.TOPIC_DELAY_DELETE_NOTE_REDIS_CACHE, message,
                        new SendCallback() {
                            @Override
                            public void onSuccess(org.apache.rocketmq.client.producer.SendResult sendResult) {
                                log.info("已提交笔记详情延时缓存失效广播, noteId: {}, delayLevel: {}",
                                        noteId, MQConstants.NOTE_CACHE_INVALIDATION_DELAY_LEVEL);
                            }

                            @Override
                            public void onException(Throwable exception) {
                                log.error("发送笔记详情延时缓存失效广播失败, noteId: {}", noteId, exception);
                            }
                        }, MQConstants.NOTE_CACHE_INVALIDATION_SEND_TIMEOUT_MS,
                        MQConstants.NOTE_CACHE_INVALIDATION_DELAY_LEVEL);
            } catch (RuntimeException exception) {
                log.error("提交笔记详情延时缓存失效广播失败, noteId: {}", noteId, exception);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    sendMessage.run();
                }
            });
        } else {
            sendMessage.run();
        }
    }

    /** 查询笔记元数据和正文，并通过用户服务补充发布者昵称及头像。 */
    @Override
    public FindNoteDetailRspVO findDetail(long noteId, Long currentUserId, String authorization) {
        NoteDO metadata = notes.selectByPrimaryKey(noteId);
        requireReadableNote(metadata, currentUserId);
        if (detailCache != null) {
            FindNoteDetailRspVO cached = detailCache.get(noteId);
            if (cached != null) return cached;
        }

        FindUserByIdReqDTO userRequest = new FindUserByIdReqDTO();
        userRequest.setId(metadata.getCreatorId());
        long started = System.nanoTime();
        CompletableFuture<String> contentFuture = submitDetailTask("kv", () -> {
            if (metadata.getContentUuid() == null || metadata.getContentUuid().isBlank()) return "";
            String stored = measureDownstreamCall("kv", () ->
                    kv.findNoteContent(versionOf(metadata)));
            ContentEnvelope envelope = decodeContent(stored);
            return envelope == null ? stored : envelope.content();
        });
        CompletableFuture<Response<FindUserByIdRspDTO>> userFuture = submitDetailTask("user", () ->
                measureDownstreamCall("user", () -> users.findById(authorization, userRequest)));

        long remainingNanos = Math.max(0, detailTimeoutNanos - (System.nanoTime() - started));
        CompletableFuture<Void> detailsReady = failFastAllOf(contentFuture, userFuture)
                .orTimeout(remainingNanos, TimeUnit.NANOSECONDS);
        try {
            await(detailsReady);
        } catch (CompletionException exception) {
            if (!(exception.getCause() instanceof TimeoutException)) {
                contentFuture.cancel(false);
                userFuture.cancel(false);
                throw exception;
            }
            contentFuture.cancel(false);
            userFuture.cancel(false);
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "等待笔记详情下游响应超时", exception);
        }
        String content = await(contentFuture);
        Response<FindUserByIdRspDTO> userResponse = await(userFuture);
        FindUserByIdRspDTO creator = userResponse == null ? null : userResponse.getData();
        if (userResponse == null || !userResponse.isSuccess() || creator == null
                || !metadata.getCreatorId().equals(creator.id())) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "用户服务未返回有效的发布者资料");
        }

        FindNoteDetailRspVO result = new FindNoteDetailRspVO();
        result.setId(metadata.getId());
        result.setType(metadata.getType());
        result.setTitle(metadata.getTitle());
        result.setContent(content);
        result.setImgUris(metadata.getType() != null && metadata.getType() == 0
                && metadata.getImgUris() != null && !metadata.getImgUris().isBlank()
                ? java.util.Arrays.stream(metadata.getImgUris().split(","))
                        .filter(uri -> !uri.isBlank()).toList() : List.of());
        result.setTopicId(metadata.getTopicId());
        result.setTopicName(metadata.getTopicName());
        result.setCreatorId(creator.id());
        result.setCreatorName(creator.nickName());
        result.setAvatar(creator.avatar());
        result.setVideoUri(metadata.getVideoUri());
        result.setUpdateTime(metadata.getUpdateTime() == null ? null
                : metadata.getUpdateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        result.setVisible(metadata.getVisible());
        result.setStatus(NoteStatusEnum.toApiCode(metadata.getStatus()));
        if (detailCache != null) detailCache.put(noteId, result);
        return result;
    }

    /** 两个结果都成功才完成，任一任务异常时立即失败。 */
    private static CompletableFuture<Void> failFastAllOf(CompletableFuture<?>... futures) {
        CompletableFuture<Void> result = new CompletableFuture<>();
        CompletableFuture.allOf(futures).whenComplete((ignored, exception) -> {
            if (exception == null) {
                result.complete(null);
            } else {
                result.completeExceptionally(exception);
            }
        });
        for (CompletableFuture<?> future : futures) {
            future.whenComplete((ignored, exception) -> {
                if (exception != null) {
                    result.completeExceptionally(exception);
                }
            });
        }
        return result;
    }

    private <T> CompletableFuture<T> submitDetailTask(String downstream, java.util.function.Supplier<T> task) {
        long submittedAt = System.nanoTime();
        return CompletableFuture.supplyAsync(() -> {
            log.info("note_detail_queue_wait downstream={} duration_ms={}", downstream,
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - submittedAt));
            return task.get();
        }, noteDetailExecutor);
    }

    private static <T> T measureDownstreamCall(String downstream, java.util.function.Supplier<T> call) {
        long startedAt = System.nanoTime();
        try {
            return call.get();
        } finally {
            log.info("note_detail_feign_call downstream={} duration_ms={}", downstream,
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt));
        }
    }

    /** 还原原始运行时异常，保持同步调用时的错误语义。 */
    private static <T> T await(CompletableFuture<T> future) {
        try {
            return future.join();
        } catch (CompletionException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) throw runtimeException;
            if (cause instanceof Error error) throw error;
            throw exception;
        }
    }

    /** 查询笔记正文及元数据，并在正文采用结构化格式时还原发布信息。 */
    @Override
    public Note find(long ownerId, UUID contentUuid) {
        NoteDO metadata = requireOwnedMetadata(ownerId, contentUuid);
        requireReadableNote(metadata, ownerId);
        String content = kv.findNoteContent(versionOf(metadata));
        ContentEnvelope envelope = decodeContent(content);
        if (envelope != null) {
            return new Note(contentUuid, envelope.content(), toPayload(metadata, envelope));
        }
        return new Note(contentUuid, content);
    }

    /** 更新正文并同步元数据更新时间；结构化正文中的媒体信息保持不变。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Note update(long ownerId, UUID contentUuid, String value) {
        NoteDO metadata = lockOwnedMetadata(ownerId, contentUuid);
        ContentEnvelope previous = decodeContent(kv.findNoteContent(versionOf(metadata)));
        String updatedContent = previous == null ? value : writeJson(new ContentEnvelope(value, previous.tags(),
                previous.imageDescriptions(), previous.images(), previous.video()));
        metadata.setIsContentEmpty(value == null || value.isBlank());
        replaceContent(metadata, updatedContent);
        sendCacheInvalidationBroadcastAfterCommit(metadata.getId());
        return previous == null ? new Note(contentUuid, value)
                : new Note(contentUuid, value, toPayload(metadata, new ContentEnvelope(value, previous.tags(),
                        previous.imageDescriptions(), previous.images(), previous.video())));
    }

    /** 删除正文和对应的笔记元数据。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(long ownerId, UUID contentUuid) {
        NoteDO metadata = lockOwnedMetadata(ownerId, contentUuid);
        retireContent(metadata);
        if (notes.deleteByPrimaryKey(metadata.getId()) != 1) {
            throw notFound();
        }
        sendCacheInvalidationBroadcastAfterCommit(metadata.getId());
    }

    /** 正常笔记按可见性读取，待审核笔记仅允许作者读取。 */
    private static void requireReadableNote(NoteDO metadata, Long viewerId) {
        if (metadata == null) {
            throw notFound();
        }
        boolean isCreator = viewerId != null && viewerId.equals(metadata.getCreatorId());
        Integer status = metadata.getStatus();
        if (isCreator && NoteStatusEnum.BE_EXAMINE.matches(status)) {
            return;
        }
        if (!NoteStatusEnum.NORMAL.matches(status)) {
            throw notFound();
        }
        Integer visibility = metadata.getVisible();
        if (!isCreator && (visibility == null || visibility.intValue() != NoteVisibilityEnum.VISIBLE.getCode())) {
            throw new BizException(ResponseCodeEnum.NOTE_PRIVATE);
        }
    }

    /** 查询正文 UUID 对应的元数据，并校验其所有权。 */
    private NoteDO lockOwnedMetadata(long ownerId, UUID uuid) {
        NoteDO metadata = notes.lockByContentUuid(uuid.toString());
        if (metadata == null || !Long.valueOf(ownerId).equals(metadata.getCreatorId())) throw notFound();
        return metadata;
    }

    private static UUID versionOf(NoteDO metadata) {
        return UUID.fromString(metadata.getContentVersionUuid() == null
                ? metadata.getContentUuid() : metadata.getContentVersionUuid());
    }

    private void retireContent(NoteDO metadata) {
        if (metadata.getContentUuid() != null && !metadata.getContentUuid().isBlank()) {
            notes.retireVersion(versionOf(metadata).toString());
        }
    }

    // The independent reservation survives rollback or process death. Its deletion
    // locks the row until the metadata switch commits, excluding the cleaner.
    private void replaceContent(NoteDO metadata, String body) {
        UUID next = UUID.randomUUID();
        String key = next.toString();
        notes.reserveVersion(key);
        if (notes.claimVersion(key) != 1) throw new BizException(ResponseCodeEnum.NOTE_UPDATE_FAILED);
        retireContent(metadata);
        if (metadata.getContentUuid() == null || metadata.getContentUuid().isBlank()) {
            metadata.setContentUuid(key);
        }
        metadata.setContentVersionUuid(key);
        metadata.setUpdateTime(LocalDateTime.now());
        if (notes.updateByPrimaryKeySelective(metadata) != 1) throw notFound();
        try {
            kv.addNoteContent(next, body);
        } catch (RuntimeException cause) {
            BizException error = new BizException(ResponseCodeEnum.NOTE_UPDATE_FAILED);
            error.addSuppressed(cause);
            throw error;
        }
    }

    private NoteDO requireOwnedMetadata(long ownerId, UUID contentUuid) {
        NoteDO metadata = notes.selectByContentUuid(contentUuid.toString());
        if (metadata == null || !Long.valueOf(ownerId).equals(metadata.getCreatorId())) {
            throw notFound();
        }
        return metadata;
    }

    /** 元数据保存失败后回滚正文；回滚错误作为原始异常的抑制异常保留。 */
    private void rollbackContent(UUID contentUuid, RuntimeException original) {
        try {
            kv.deleteNoteContent(contentUuid);
        } catch (RuntimeException rollbackFailure) {
            original.addSuppressed(rollbackFailure);
        }
    }

    /** 将发布请求序列化为正文存储使用的结构化载荷。 */
    private String encodeContent(PublishNoteRequest request) {
        return writeJson(new ContentEnvelope(request.content(), request.tags(), request.imageDescriptions(),
                request.images(), request.video()));
    }

    /** 解析结构化正文；旧版纯文本或无效 JSON 不视为发布载荷。 */
    private ContentEnvelope decodeContent(String content) {
        try {
            ContentEnvelope envelope = objectMapper.readValue(content, ContentEnvelope.class);
            return envelope.content() == null ? null : envelope;
        } catch (JsonProcessingException exception) {
            return null;
        }
    }

    /** 使用服务配置的 JSON 映射器序列化载荷。 */
    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("笔记内容格式无效", exception);
        }
    }

    /** 从字符串或对象形式的媒体节点中提取视频地址。 */
    private static String videoUrl(JsonNode video) {
        if (video == null || video.isNull()) {
            return null;
        }
        if (video.isTextual()) {
            return video.asText();
        }
        JsonNode url = video.get("url");
        return url == null || url.isNull() ? null : url.asText();
    }

    /** 从字符串或对象形式的媒体节点中提取图片地址。 */
    private static String imageUri(JsonNode image) {
        if (image == null || image.isNull()) return null;
        if (image.isTextual()) return image.asText();
        JsonNode uri = image.hasNonNull("url") ? image.get("url") : image.get("uri");
        return uri == null || uri.isNull() ? null : uri.asText();
    }

    /** 将内部元数据和正文载荷转换为接口使用的发布信息。 */
    private PublishPayload toPayload(NoteDO metadata, ContentEnvelope envelope) {
        return new PublishPayload(metadata.getTitle(), envelope.content(), envelope.images(), envelope.video(),
                envelope.imageDescriptions(), envelope.tags(), metadata.getTopicId(),
                metadata.getType() != null && metadata.getType() == 1 ? 2 : 1,
                NoteStatusEnum.toApiCode(metadata.getStatus()));
    }

    /** 创建统一的资源未找到异常，避免泄露记录是否存在或归属。 */
    private static BizException notFound() {
        return new BizException(ResponseCodeEnum.NOTE_NOT_FOUND);
    }

    /** 存储在正文服务中的结构化内容封装。 */
    private record ContentEnvelope(String content, List<String> tags, Map<String, String> imageDescriptions,
            List<JsonNode> images, JsonNode video) {}
}
