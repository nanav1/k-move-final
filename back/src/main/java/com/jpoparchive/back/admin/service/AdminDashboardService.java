package com.jpoparchive.back.admin.service;

import com.jpoparchive.back.concert.repository.ConcertRepository;
import com.jpoparchive.back.member.repository.MemberRepository;
import com.jpoparchive.back.review.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminDashboardService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final MemberRepository memberRepository;
    private final ReviewRepository reviewRepository;
    private final ConcertRepository concertRepository;
    private final NamedParameterJdbcTemplate jdbc;

    public Response getDashboard() {
        Summary summary = new Summary(
                memberRepository.count(),
                reviewRepository.count(),
                concertRepository.count()
        );

        LocalDate today = LocalDate.now(KST);

        List<ApiUsage> apiUsage = jdbc.query(
                """
                SELECT api_name,
                       SUM(CASE WHEN success = TRUE THEN 1 ELSE 0 END) AS success_count,
                       SUM(CASE WHEN success = FALSE THEN 1 ELSE 0 END) AS failure_count
                FROM api_call_logs
                WHERE called_at >= :startAt AND called_at < :endAt
                GROUP BY api_name
                ORDER BY api_name
                """,
                Map.of(
                        "startAt", today.atStartOfDay(),
                        "endAt", today.plusDays(1).atStartOfDay()
                ),
                (rs, rowNum) -> new ApiUsage(
                        rs.getString("api_name"),
                        rs.getLong("success_count"),
                        rs.getLong("failure_count")
                )
        );

        return new Response(summary, apiUsage);
    }

    public record Response(Summary summary, List<ApiUsage> apiUsage) {}

    public record Summary(long memberCount, long reviewCount, long concertCount) {}

    public record ApiUsage(String name, long successCount, long failureCount) {}
}