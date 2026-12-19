package com.jpoparchive.back.admin.service;

import com.jpoparchive.back.admin.entity.CollectionLog;
import com.jpoparchive.back.admin.repository.CollectionLogRepository;
import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.concert.service.ConcertCollectionService;
import com.jpoparchive.back.member.security.MemberPrincipal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClientResponseException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Service
public class AdminCollectionService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private final AtomicBoolean running = new AtomicBoolean();

    private final ConcertCollectionService collector;
    private final CollectionLogRepository logs;
    private final AdminActionService actions;
    private final TransactionTemplate transactions;
    private final Executor executor;
    private final int pages;
    private final boolean nolEnabled;

    @Value("${crawler.melon.backfill:false}")
    private boolean melonBackfillEnabled;

    @Value("${crawler.yes24.backfill:false}")
    private boolean yes24BackfillEnabled;

    @Value("${crawler.ticketlink.backfill:false}")
    private boolean ticketlinkBackfillEnabled;

    @Value("${crawler.nol.backfill:false}")
    private boolean nolBackfillEnabled;

    public AdminCollectionService(
            ConcertCollectionService collector,
            CollectionLogRepository logs,
            AdminActionService actions,
            TransactionTemplate transactions,
            @Qualifier("concertCollectionExecutor") Executor executor,
            @Value("${crawler.collection.pages:1}") int pages,
            @Value("${crawler.nol.enabled:false}") boolean nolEnabled
    ) {
        this.collector = collector;
        this.logs = logs;
        this.actions = actions;
        this.transactions = transactions;
        this.executor = executor;
        this.pages = pages;
        this.nolEnabled = nolEnabled;
    }

    public void startManual(MemberPrincipal principal, String source) {
        actions.requireAdminAccess(principal);
        List<String> sources = selectSources(source);

        if (!submit(sources, "MANUAL",
                () -> transactions.executeWithoutResult(ignored ->
                        actions.recordManualCollection(principal, source)))) {
            throw new BusinessException(ErrorCode.CONFLICT);
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    public void startCatalogBackfill() {
        List<String> sources = new ArrayList<>();
        if (melonBackfillEnabled) {
            sources.add("MELON");
        }
        if (yes24BackfillEnabled) {
            sources.add("YES24");
        }
        if (ticketlinkBackfillEnabled) {
            sources.add("TICKETLINK");
        }
        if (nolBackfillEnabled) {
            sources.add("NOL");
        }
        if (!sources.isEmpty() && !submit(sources, "BACKFILL", () -> {})) {
            log.warn("다른 공연 수집이 실행 중이어서 초기 수집을 시작하지 못했습니다.");
        }
    }

    public void startAutomatic() {
        if (!submit(selectSources("ALL"), "AUTO", () -> {})) {
            log.info("다른 공연 수집이 실행 중이어서 이번 정기 수집을 건너뜁니다.");
        }
    }

    public History getHistory(int page, int limit) {
        if (page < 1 || limit < 1 || limit > 100) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        boolean runningAtStart = running.get();
        var slice = logs.findAllByOrderByStartedAtDescCollectionIdDesc(
                PageRequest.of(page - 1, limit)
        );
        List<Item> items = slice.getContent().stream().map(Item::from).toList();
        return new History(items, slice.hasNext(), runningAtStart || running.get());
    }

    private boolean submit(List<String> sources, String runType, Runnable recordAcceptance) {
        if (!running.compareAndSet(false, true)) {
            return false;
        }

        CompletableFuture<Boolean> accepted = new CompletableFuture<>();
        try {
            executor.execute(() -> {
                try {
                    if (accepted.join()) {
                        for (String source : sources) {
                            collect(source, runType);
                        }
                    }
                } finally {
                    running.set(false);
                }
            });
        } catch (RejectedExecutionException e) {
            running.set(false);
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }

        try {
            recordAcceptance.run();
            accepted.complete(true);
            return true;
        } catch (RuntimeException | Error e) {
            accepted.complete(false);
            throw e;
        }
    }

    private void collect(String source, String runType) {
        LocalDateTime startedAt = LocalDateTime.now(KST);
        CollectionLog entry;

        try {
            var result = switch (source) {
                case "MELON" -> "BACKFILL".equals(runType)
                        ? collector.collectMelonBackfill()
                        : collector.collectMelon(pages);
                case "TICKETLINK" -> "BACKFILL".equals(runType)
                        ? collector.collectTicketlinkBackfill()
                        : collector.collectTicketlink(pages);
                case "NOL" -> "BACKFILL".equals(runType)
                        ? collector.collectNolBackfill()
                        : collector.collectNol();
                case "YES24" -> "BACKFILL".equals(runType)
                        ? collector.collectYes24Backfill()
                        : collector.collectYes24(pages);
                default -> throw new IllegalStateException("Unsupported collection source");
            };

            String status = result.failedCount() == 0 ? "SUCCESS"
                    : result.failedCount() == result.collectedCount() ? "FAILED" : "PARTIAL";
            String summary = result.failedCount() == 0
                    ? null
                    : "공연 저장 실패 " + result.failedCount() + "건. 서버 로그를 확인하세요.";

            entry = new CollectionLog(
                    source, runType, startedAt, LocalDateTime.now(KST),
                    result.collectedCount(), result.insertedCount(), result.updatedCount(),
                    status, summary
            );
        } catch (RuntimeException e) {
            log.error("공연 공지 목록 수집 실패: source={}", source, e);
            String summary = e instanceof RestClientResponseException response
                    ? "예매처 요청 실패 (HTTP " + response.getStatusCode().value() + ")."
                    : "공연 수집을 완료하지 못했습니다. 서버 로그를 확인하세요.";
            entry = new CollectionLog(
                    source, runType, startedAt, LocalDateTime.now(KST),
                    0, 0, 0, "FAILED", summary
            );
        }

        try {
            logs.save(entry);
        } catch (RuntimeException e) {
            log.error("공연 수집 이력 저장 실패: source={}", source, e);
        }
    }

    private List<String> selectSources(String source) {
        if ("ALL".equals(source)) {
            return nolEnabled
                    ? List.of("MELON", "TICKETLINK", "NOL", "YES24")
                    : List.of("MELON", "TICKETLINK", "YES24");
        }
        if ("MELON".equals(source) || "TICKETLINK".equals(source)
                || (nolEnabled && "NOL".equals(source))) {
            return List.of(source);
        }
        throw new BusinessException(ErrorCode.BAD_REQUEST);
    }

    public record History(List<Item> items, boolean hasMore, boolean running) {}

    public record Item(
            Integer collectionId, String entryType, String sourceName, String collectionTarget,
            String runType, String startedAt, String endedAt, int collectedCount,
            int insertedCount, int updatedCount, String result, String errorSummary
    ) {
        private static Item from(CollectionLog log) {
            return new Item(
                    log.getCollectionId(), "RUN", log.getSourceName(), log.getCollectionTarget(),
                    log.getRunType(), kst(log.getStartedAt()), kst(log.getEndedAt()),
                    log.getCollectedCount(), log.getInsertedCount(), log.getUpdatedCount(),
                    log.getResult(), log.getErrorSummary()
            );
        }

        private static String kst(LocalDateTime value) {
            return value == null ? null : value.atOffset(ZoneOffset.ofHours(9)).toString();
        }
    }
}