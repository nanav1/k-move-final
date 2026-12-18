package com.jpoparchive.back.admin.service;

import com.jpoparchive.back.admin.dto.AdminActionResponse;
import com.jpoparchive.back.admin.entity.AdminAction;
import com.jpoparchive.back.admin.repository.AdminActionRepository;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

import com.jpoparchive.back.member.entity.Member;
import com.jpoparchive.back.member.entity.MemberRole;
import com.jpoparchive.back.member.entity.MemberStatus;
import com.jpoparchive.back.member.repository.MemberRepository;
import com.jpoparchive.back.member.security.MemberPrincipal;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminActionService {

    private final AdminActionRepository actionRepository;

    private final MemberRepository memberRepository;


    // 공연 수정 항목
    public enum ConcertChange {

        CONCERT_INFO("공연 정보 수정"),

        ARTIST_LINK("아티스트 연결 변경"),

        STATUS("상태 변경"),

        SESSION("회차 변경"),

        TICKET("예매 변경"),

        AUTO_UPDATE("자동 갱신 변경");

        private final String description;

        ConcertChange(String description) {

            this.description = description;
        }

        public String getDescription() {

            return description;
        }
    }


    // 1. 공연 등록 작업 이력 저장
    @Transactional(
            propagation = Propagation.MANDATORY
    )
    public void recordConcertCreated(

            MemberPrincipal principal,

            Integer concertId
    ) {

        Member admin = requireAdmin(principal);

        validateConcertId(concertId);

        saveAction(

                admin,

                "CONCERT_CREATE",

                "CONCERT",

                concertId.toString(),

                "공연 등록"
        );
    }


    // 2. 공연 수정 작업 이력 저장
    @Transactional(
            propagation = Propagation.MANDATORY
    )
    public void recordConcertUpdated(

            MemberPrincipal principal,

            Integer concertId,

            Set<ConcertChange> changes
    ) {

        Member admin = requireAdmin(principal);

        validateConcertId(concertId);

        if (changes == null) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        // 실제 변경 사항이 없는 경우
        // 관리자 작업 이력을 생성하지 않음
        if (changes.isEmpty()) {

            return;
        }

        // 변경된 항목을 쉼표로 구분
        String summary =
                Arrays.stream(ConcertChange.values())

                        .filter(changes::contains)

                        .map(ConcertChange::getDescription)

                        .collect(Collectors.joining(", "));


        saveAction(

                admin,

                "CONCERT_UPDATE",

                "CONCERT",

                concertId.toString(),

                summary
        );
    }


    // 3. 관리자 수동 수집 접수 이력 저장
    @Transactional(
            propagation = Propagation.MANDATORY
    )
    public void recordManualCollection(

            MemberPrincipal principal,

            String source
    ) {

        Member admin = requireAdmin(principal);

        // 명세서에 정의된 수집 출처만 허용
        if (source == null || !Set.of(

                "ALL",

                "MELON",

                "NOL",

                "YES24",

                "TICKETLINK"

        ).contains(source)) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }


        saveAction(

                admin,

                "MANUAL_COLLECTION",

                "COLLECTION",

                source,

                "수동 수집 접수"
        );
    }


    // 4. 관리자 작업 이력 목록 조회
    @Transactional(readOnly = true)
    public AdminActionResponse.ListResponse getActionLogs(

            MemberPrincipal principal,

            int page,

            int limit
    ) {

        // 관리자 권한 확인
        requireAdmin(principal);

        // 명세서 기준 페이지 검증
        if (page < 1 || limit < 1 || limit > 100) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        // 프론트 페이지는 1부터 시작
        // Spring Data 페이지는 0부터 시작
        PageRequest pageable =
                PageRequest.of(page - 1, limit);


        Slice<AdminAction> actions =
                actionRepository
                        .findAllByOrderByCreatedAtDescActionIdDesc(
                                pageable
                        );


        List<AdminActionResponse> items =
                actions.getContent()

                        .stream()

                        .map(AdminActionResponse::from)

                        .toList();


        return new AdminActionResponse.ListResponse(

                items,

                actions.hasNext()
        );
    }


    // 5. 공통 작업 이력 저장
    private void saveAction(

            Member admin,

            String actionType,

            String targetType,

            String targetId,

            String summary
    ) {

        AdminAction action = new AdminAction(

                admin,

                actionType,

                targetType,

                targetId,

                summary
        );

        actionRepository.save(action);
    }


    // 6. 공연 번호 검증
    private void validateConcertId(
            Integer concertId
    ) {

        if (concertId == null || concertId <= 0) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }
    }

    void requireAdminAccess(MemberPrincipal principal) {
        requireAdmin(principal);
    }

    // 7. 관리자 인증 및 권한 검사
    private Member requireAdmin(
            MemberPrincipal principal
    ) {

        // 로그인 여부
        if (principal == null
                || principal.id() == null) {

            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }


        Member member =
                memberRepository

                        .findById(principal.id())

                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode.UNAUTHORIZED
                                )
                        );


        // 회원 이용 상태 확인
        if (member.getStatus()
                != MemberStatus.ACTIVE) {

            throw new BusinessException(
                    ErrorCode.ACCOUNT_SUSPENDED
            );
        }


        // 이메일 인증 여부 확인
        if (!member.isEmailVerified()) {

            throw new BusinessException(
                    ErrorCode.EMAIL_NOT_VERIFIED
            );
        }


        // 관리자 권한 확인
        if (member.getRole()
                != MemberRole.ADMIN) {

            throw new BusinessException(
                    ErrorCode.FORBIDDEN
            );
        }

        return member;
    }
}