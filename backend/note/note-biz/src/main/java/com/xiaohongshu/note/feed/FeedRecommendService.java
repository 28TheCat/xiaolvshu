package com.xiaohongshu.note.feed;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.note.mapper.NoteDOMapper;
import com.xiaohongshu.note.mapper.NoteLikeMapper;
import com.xiaohongshu.note.model.dataobject.NoteDO;
import com.xiaohongshu.user.api.UserFeignApi;
import com.xiaohongshu.user.model.dto.req.FindUsersByIdsReqDTO;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import com.xiaohongshu.common.Response;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** 推荐流召回、基线排序、去重和快照游标管理。 */
@Service
public class FeedRecommendService {
    private static final int MAX_CANDIDATES = 500;
    private static final Duration SESSION_TTL = Duration.ofMinutes(30);
    private static final TypeReference<List<FeedNoteView>> FEED_LIST = new TypeReference<>() { };

    private final NoteDOMapper notes;
    private final NoteLikeMapper interactions;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final UserFeignApi users;
    private final CoverThumbnailIndex thumbnails;
    private final FollowingRelationClient relations;

    public FeedRecommendService(NoteDOMapper notes, NoteLikeMapper interactions, StringRedisTemplate redis,
            ObjectMapper objectMapper, UserFeignApi users, FollowingRelationClient relations, CoverThumbnailIndex thumbnails) {
        this.notes = notes;
        this.interactions = interactions;
        this.redis = redis;
        this.objectMapper = objectMapper;
        this.users = users;
        this.thumbnails = thumbnails;
        this.relations = relations;
    }

    public FollowingFeedPage following(long userId, int page, int size) {
        if (userId <= 0 || page <= 0 || size < 1 || size > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "用户 ID、页码或每页数量无效");
        }
        List<Long> creatorIds = new ArrayList<>();
        for (long offset = 0; ; offset += 100) {
            Response<List<Long>> response = relations.followingIds(userId, offset, 100);
            if (response == null || !response.isSuccess() || response.getData() == null) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "无法读取关注列表");
            }
            creatorIds.addAll(response.getData());
            if (response.getData().size() < 100) break;
        }
        long total = creatorIds.isEmpty() ? 0 : notes.countFollowingFeed(creatorIds);
        long offset = (long) (page - 1) * size;
        List<FeedNoteView> posts = List.of();
        if (offset < total) {
            List<NoteDO> rows = notes.selectFollowingFeed(creatorIds, offset, size + 1);
            List<NoteDO> pageRows = rows.size() > size ? rows.subList(0, size) : rows;
            if (!pageRows.isEmpty()) {
                List<Long> noteIds = pageRows.stream().map(NoteDO::getId).toList();
                Map<Long, FeedEngagementRow> engagement = notes.selectFeedEngagement(noteIds).stream()
                        .collect(Collectors.toMap(FeedEngagementRow::getNoteId, Function.identity(), (a, b) -> a));
                posts = enrichCardState(pageRows.stream().map(note -> toView(note, engagement.get(note.getId())))
                        .toList(), userId);
            }
        }
        long pages = total == 0 ? 0 : (total + size - 1) / size;
        return new FollowingFeedPage(posts, new FollowingFeedPage.Pagination(page, size, total, pages));
    }

    public FeedRecommendRsp recommend(FeedRecommendReq request, Long userId) {
        String scene = request.resolvedScene();
        Cursor cursor = decodeCursor(request.cursor());
        String seed = cursor == null
                ? (request.seed() == null || request.seed().isBlank() ? UUID.randomUUID().toString() : request.seed())
                : cursor.seed();
        int offset = cursor == null ? 0 : cursor.offset();
        String key = sessionKey(scene, userId, seed);

        List<FeedNoteView> snapshot = readSnapshot(key);
        if (cursor != null && snapshot == null) {
            throw new ResponseStatusException(HttpStatus.GONE, "本轮推荐已过期，请刷新后重试");
        }
        if (snapshot == null) {
            snapshot = createSnapshot(seed, request.excludePostIds(), userId);
            writeSnapshot(key, snapshot);
        }

        Set<String> excluded = request.excludePostIds() == null
                ? Set.of() : new HashSet<>(request.excludePostIds());
        Set<Long> currentlyVisible = findCurrentlyVisibleIds(snapshot);
        List<FeedNoteView> page = new ArrayList<>(request.resolvedSize());
        int position = Math.min(offset, snapshot.size());
        while (position < snapshot.size() && page.size() < request.resolvedSize()) {
            FeedNoteView candidate = snapshot.get(position++);
            if (currentlyVisible.contains(candidate.noteId())
                    && !excluded.contains(String.valueOf(candidate.noteId()))) page.add(candidate);
        }
        boolean hasMore = position < snapshot.size();
        String nextCursor = hasMore ? encodeCursor(seed, position) : null;
        return new FeedRecommendRsp(enrichCardState(page, userId), seed, nextCursor, hasMore);
    }

    private List<FeedNoteView> enrichCardState(List<FeedNoteView> page, Long userId) {
        if (page.isEmpty()) return List.of();
        List<Long> ids = page.stream().map(FeedNoteView::noteId).toList();
        Set<Long> liked = Set.of();
        Set<Long> collected = Set.of();
        if (userId != null && userId > 0) {
            liked = new HashSet<>(interactions.selectLikedNoteIds(userId, ids));
            collected = new HashSet<>(interactions.selectCollectedNoteIds(userId, ids));
        }

        Map<Long, FindUserByIdRspDTO> authors = new HashMap<>();
        List<Long> authorIds = page.stream().map(FeedNoteView::creatorId).filter(Objects::nonNull)
                .distinct().toList();
        if (!authorIds.isEmpty()) {
            try {
                Response<List<FindUserByIdRspDTO>> response = users.findPublicFeedAuthors(new FindUsersByIdsReqDTO(authorIds));
                if (response != null && response.isSuccess() && response.getData() != null) {
                    authors = response.getData().stream().filter(Objects::nonNull)
                            .collect(Collectors.toMap(FindUserByIdRspDTO::id, Function.identity(), (first, ignored) -> first));
                }
            } catch (RuntimeException ignored) {
                // Public feed remains readable if optional profile enrichment is temporarily unavailable.
            }
        }
        Map<Long, FindUserByIdRspDTO> authorMap = authors;
        Set<Long> likedIds = liked;
        Set<Long> collectedIds = collected;
        Map<String, String> coverUrls = findCoverUrls(page);
        return page.stream().map(item -> {
            FindUserByIdRspDTO author = authorMap.get(item.creatorId());
            return new FeedNoteView(item.noteId(), item.title(), item.creatorId(), item.type(), item.images(),
                    item.cover(), item.cover() == null ? null : coverUrls.get(item.cover()),
                    item.videoUri(), item.topicName(), item.createTime(),
                    author == null ? null : author.nickName(), author == null ? null : author.avatar(),
                    item.likeTotal(), item.collectTotal(), item.commentTotal(), likedIds.contains(item.noteId()),
                    collectedIds.contains(item.noteId()), item.isTop(), item.visible(),
                    com.xiaohongshu.note.enums.NoteStatusEnum.toApiCode(item.status()));
        }).toList();
    }

    private Map<String, String> findCoverUrls(List<FeedNoteView> page) {
        try {
            return thumbnails.findReady(page.stream().map(FeedNoteView::cover).toList());
        } catch (DataAccessException unavailable) {
            return Map.of();
        }
    }

    private Set<Long> findCurrentlyVisibleIds(List<FeedNoteView> snapshot) {
        if (snapshot.isEmpty()) return Set.of();
        List<Long> ids = snapshot.stream().map(FeedNoteView::noteId).toList();
        Set<Long> visible = new HashSet<>();
        for (int start = 0; start < ids.size(); start += 500) {
            visible.addAll(notes.selectVisibleFeedCandidateIds(ids.subList(start, Math.min(start + 500, ids.size()))));
        }
        return visible;
    }

    private List<FeedNoteView> createSnapshot(String seed, List<String> excluded, Long userId) {
        Set<String> excludedIds = excluded == null ? Set.of() : new HashSet<>(excluded);
        LocalDateTime now = LocalDateTime.now();
        List<NoteDO> candidates = notes.selectFeedCandidates(MAX_CANDIDATES).stream()
                .filter(note -> !excludedIds.contains(String.valueOf(note.getId()))).toList();
        if (candidates.isEmpty()) return List.of();
        List<Long> ids = candidates.stream().map(NoteDO::getId).toList();
        Map<Long, FeedEngagementRow> engagement = notes.selectFeedEngagement(ids).stream()
                .filter(row -> row.getNoteId() != null)
                .collect(Collectors.toMap(FeedEngagementRow::getNoteId, Function.identity(), (first, ignored) -> first));
        Set<String> interests = userId == null || userId <= 0 ? Set.of()
                : new HashSet<>(notes.selectUserInterestedTopics(userId));
        double maxEngagement = candidates.stream().mapToDouble(note -> engagementScore(engagement.get(note.getId())))
                .max().orElse(0.0);
        Map<Long, FeedEngagementRow> counts = engagement;
        List<NoteDO> ranked = candidates.stream()
                .sorted(Comparator.<NoteDO>comparingDouble(note -> score(note, seed, now, interests,
                                counts.get(note.getId()), maxEngagement)).reversed()
                        .thenComparing(NoteDO::getId, Comparator.reverseOrder()))
                .toList();
        return diversify(ranked).stream().map(note -> toView(note, counts.get(note.getId()))).toList();
    }

    /** 在分数接近的候选中打散连续重复作者与主题。 */
    private static List<NoteDO> diversify(List<NoteDO> ranked) {
        List<NoteDO> remaining = new ArrayList<>(ranked);
        List<NoteDO> result = new ArrayList<>(ranked.size());
        Long lastAuthor = null;
        String lastTopic = null;
        int authorRun = 0;
        int topicRun = 0;
        while (!remaining.isEmpty()) {
            int selected = 0;
            for (int index = 0; index < remaining.size(); index++) {
                NoteDO candidate = remaining.get(index);
                boolean sameAuthor = Objects.equals(lastAuthor, candidate.getCreatorId());
                boolean sameTopic = Objects.equals(lastTopic, candidate.getTopicName());
                if (!(sameAuthor && authorRun >= 2) && !(sameTopic && topicRun >= 2)) {
                    selected = index;
                    break;
                }
            }
            NoteDO next = remaining.remove(selected);
            authorRun = Objects.equals(lastAuthor, next.getCreatorId()) ? authorRun + 1 : 1;
            topicRun = Objects.equals(lastTopic, next.getTopicName()) ? topicRun + 1 : 1;
            lastAuthor = next.getCreatorId();
            lastTopic = next.getTopicName();
            result.add(next);
        }
        return result;
    }

    /** 基线排序兼顾新鲜度，并用 seed 在一轮内稳定打散同质候选。 */
    private static double score(NoteDO note, String seed, LocalDateTime now, Set<String> interests,
            FeedEngagementRow engagement, double maxEngagement) {
        double freshness = 0.0;
        if (note.getCreateTime() != null) {
            long ageHours = Math.max(0, Duration.between(note.getCreateTime(), now).toHours());
            freshness = 1.0 / (1.0 + ageHours / 24.0);
        }
        double engagementScore = maxEngagement <= 0 ? 0 : engagementScore(engagement) / maxEngagement;
        double interestScore = note.getTopicName() != null && interests.contains(note.getTopicName()) ? 1.0 : 0.0;
        double qualityScore = qualityScore(note);
        return freshness * 0.3 + engagementScore * 0.3 + interestScore * 0.2 + qualityScore * 0.1
                + seededJitter(seed, note.getId()) * 0.1;
    }

    private static double qualityScore(NoteDO note) {
        double score = 0;
        if (note.getTitle() != null && !note.getTitle().isBlank()) score += 0.25;
        if (note.getTopicName() != null && !note.getTopicName().isBlank()) score += 0.2;
        if ((note.getImgUris() != null && !note.getImgUris().isBlank())
                || (note.getVideoUri() != null && !note.getVideoUri().isBlank())) score += 0.55;
        return score;
    }

    private static double engagementScore(FeedEngagementRow engagement) {
        if (engagement == null) return 0;
        double likes = engagement.getLikeTotal() == null ? 0 : engagement.getLikeTotal();
        double collects = engagement.getCollectTotal() == null ? 0 : engagement.getCollectTotal();
        double comments = engagement.getCommentTotal() == null ? 0 : engagement.getCommentTotal();
        return Math.log1p(likes + 2 * collects + 1.5 * comments);
    }

    private static double seededJitter(String seed, Long noteId) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((seed + ":" + noteId).getBytes(StandardCharsets.UTF_8));
            long value = Integer.toUnsignedLong(java.nio.ByteBuffer.wrap(digest).getInt());
            return value / (double) 0x1_0000_0000L;
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private static FeedNoteView toView(NoteDO note, FeedEngagementRow engagement) {
        List<String> images = note.getImgUris() == null || note.getImgUris().isBlank()
                ? List.of()
                : java.util.Arrays.stream(note.getImgUris().split(","))
                        .map(String::trim).filter(value -> !value.isBlank()).toList();
        String cover = images.isEmpty() ? note.getVideoUri() : images.get(0);
        return new FeedNoteView(note.getId(), note.getTitle(), note.getCreatorId(), note.getType(), images,
                cover, null, note.getVideoUri(), note.getTopicName(), note.getCreateTime(), null, null,
                engagement == null ? 0L : engagement.getLikeTotal(),
                engagement == null ? 0L : engagement.getCollectTotal(),
                engagement == null ? 0L : engagement.getCommentTotal(), false, false,
                note.getIsTop(), note.getVisible(), note.getStatus());
    }

    private List<FeedNoteView> readSnapshot(String key) {
        String json = redis.opsForValue().get(key);
        if (json == null) return null;
        try {
            return objectMapper.readValue(json, FEED_LIST);
        } catch (JsonProcessingException exception) {
            redis.delete(key);
            throw new IllegalStateException("Unable to read recommendation session", exception);
        }
    }

    private void writeSnapshot(String key, List<FeedNoteView> snapshot) {
        try {
            redis.opsForValue().set(key, objectMapper.writeValueAsString(snapshot), SESSION_TTL);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to save recommendation session", exception);
        }
    }

    private static String sessionKey(String scene, Long userId, String seed) {
        String owner = userId == null ? "anonymous" : userId.toString();
        return "feed:recommend:v2:" + scene + ":" + owner + ":" + seed;
    }

    private static String encodeCursor(String seed, int offset) {
        String value = seed + ":" + offset;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static Cursor decodeCursor(String encoded) {
        if (encoded == null || encoded.isBlank()) return null;
        try {
            String value = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
            int separator = value.lastIndexOf(':');
            if (separator <= 0) throw new IllegalArgumentException("Invalid cursor");
            String seed = value.substring(0, separator);
            int offset = Integer.parseInt(value.substring(separator + 1));
            if (offset < 0 || seed.isBlank()) throw new IllegalArgumentException("Invalid cursor");
            return new Cursor(seed, offset);
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "推荐游标无效", exception);
        }
    }

    private record Cursor(String seed, int offset) { }
}
