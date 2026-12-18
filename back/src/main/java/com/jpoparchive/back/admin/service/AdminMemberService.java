package com.jpoparchive.back.admin.service;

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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminMemberService {

    private final MemberRepository members;
    private final AdminActionService actionService;
    private final AdminActionRepository actions;

    @Transactional(readOnly = true)
    public MemberList getMembers(
            MemberPrincipal principal, String keyword, int page, int limit
    ) {
        actionService.requireAdminAccess(principal);

        String query = keyword.strip();
        if (page < 1 || limit < 1 || limit > 100 || query.length() > 255) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        var pageable = PageRequest.of(
                page - 1,
                limit,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))
        );

        Page<Member> result = query.isEmpty()
                ? members.findAll(pageable)
                : members.findByEmailContainingIgnoreCaseOrNicknameContainingIgnoreCase(
                query, query, pageable
        );

        return new MemberList(
                result.getContent().stream().map(Item::from).toList(),
                result.getTotalElements(),
                result.hasNext()
        );
    }

    @Transactional
    public Item changeStatus(MemberPrincipal principal, Long id, MemberStatus nextStatus) {
        actionService.requireAdminAccess(principal);

        Member member = members.findOneById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        if (member.getRole() != MemberRole.USER) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        if (member.getStatus() != nextStatus) {
            member.changeStatus(nextStatus);

            boolean suspended = nextStatus == MemberStatus.SUSPENDED;
            actions.save(new AdminAction(
                    members.getReferenceById(principal.id()),
                    suspended ? "MEMBER_SUSPEND" : "MEMBER_RESTORE",
                    "MEMBER",
                    id.toString(),
                    suspended ? "회원 이용 정지" : "회원 이용 정지 해제"
            ));
        }

        return Item.from(member);
    }

    public record MemberList(List<Item> items, long totalCount, boolean hasMore) {}

    public record Item(
            Long id, String email, String nickname, MemberRole role,
            MemberStatus status, boolean emailVerified, LocalDateTime createdAt
    ) {
        private static Item from(Member member) {
            return new Item(
                    member.getId(), member.getEmail(), member.getNickname(),
                    member.getRole(), member.getStatus(), member.isEmailVerified(),
                    member.getCreatedAt()
            );
        }
    }
}