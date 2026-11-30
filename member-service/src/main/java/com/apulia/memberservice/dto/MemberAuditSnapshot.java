package com.apulia.memberservice.dto;

import com.apulia.memberservice.model.Member;

import java.time.Instant;

public record MemberAuditSnapshot(
        Integer id,
        String firstName,
        String lastName,
        String city,
        String phone,
        Instant createdAt,
        Instant updatedAt,
        String createdBy,
        String updatedBy,
        Instant deletedAt) {

    public static MemberAuditSnapshot from(Member member) {
        return new MemberAuditSnapshot(
                member.getId(),
                member.getFirstName(),
                member.getLastName(),
                member.getCity(),
                member.getPhone(),
                member.getCreatedAt(),
                member.getUpdatedAt(),
                member.getCreatedBy(),
                member.getUpdatedBy(),
                member.getDeletedAt());
    }
}
