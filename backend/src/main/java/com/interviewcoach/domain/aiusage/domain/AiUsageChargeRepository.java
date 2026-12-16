package com.interviewcoach.domain.aiusage.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface AiUsageChargeRepository extends JpaRepository<AiUsageCharge, Long> {

    /** 한 회원이 기간 안에 쓴 금액: 확정된 줄은 실제 비용, 진행 중인 줄은 잡아 둔 금액 */
    @Query("""
            select coalesce(sum(case when c.status = com.interviewcoach.domain.aiusage.domain.AiUsageCharge.Status.SETTLED
                                     then c.costMicroUsd else c.reservedMicroUsd end), 0)
            from AiUsageCharge c
            where c.memberId = :memberId and c.createdAt >= :from
            """)
    long sumChargedMicroUsd(@Param("memberId") Long memberId, @Param("from") LocalDateTime from);

    /** 서비스 전체(탈퇴한 회원 몫 포함)가 기간 안에 쓴 금액 */
    @Query("""
            select coalesce(sum(case when c.status = com.interviewcoach.domain.aiusage.domain.AiUsageCharge.Status.SETTLED
                                     then c.costMicroUsd else c.reservedMicroUsd end), 0)
            from AiUsageCharge c
            where c.createdAt >= :from
            """)
    long sumAllChargedMicroUsd(@Param("from") LocalDateTime from);

    /** 탈퇴: 사용 기록에서 회원을 지워 익명으로 남긴다 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update AiUsageCharge c set c.memberId = null where c.memberId = :memberId")
    int anonymizeByMemberId(@Param("memberId") Long memberId);
}
