package com.interviewcoach.domain.member.domain;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    /** AI 예산 계산 중 같은 회원의 동시 요청을 줄 세우려고 회원 행을 잠근다 (SELECT ... FOR UPDATE) */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Member m where m.id = :memberId")
    Optional<Member> findByIdForUpdate(@Param("memberId") Long memberId);

    /** 요청마다 토큰이 아직 유효한지 볼 때 쓴다. 회원 전체가 아니라 숫자 하나만 읽는다 */
    @Query("select m.tokenVersion from Member m where m.id = :memberId")
    Optional<Integer> findTokenVersion(@Param("memberId") Long memberId);

    Optional<Member> findByLoginId(String loginId);

    boolean existsByLoginId(String loginId);
}
