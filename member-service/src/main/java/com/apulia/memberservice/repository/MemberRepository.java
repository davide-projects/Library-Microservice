package com.apulia.memberservice.repository;

import com.apulia.memberservice.model.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MemberRepository extends JpaRepository<Member, Integer> {

    boolean existsByPhone(String phone);

    @Query("SELECT member FROM Member member WHERE (:includeDeleted = true OR member.deletedAt IS NULL)")
    List<Member> findAllForVisibility(@Param("includeDeleted") boolean includeDeleted);

    Optional<Member> findByIdAndDeletedAtIsNull(Integer id);
}
