package com.apulia.memberservice.service;

import com.apulia.memberservice.model.Member;
import com.apulia.memberservice.repository.MemberRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class MemberServiceTest {

    @Test
    void memberQueriesExcludeDeletedRecordsUnlessExplicitlyRequested() {
        MemberRepository repository = mock(MemberRepository.class);
        when(repository.findAllForVisibility(false)).thenReturn(List.of());
        when(repository.findAllForVisibility(true)).thenReturn(List.of());
        MemberService service = new MemberService(repository);

        assertThat(service.getAllMembers()).isEmpty();
        assertThat(service.getAllMembers(true)).isEmpty();

        verify(repository).findAllForVisibility(false);
        verify(repository).findAllForVisibility(true);
    }

    @Test
    void deleteMemberMarksTheMemberDeletedWithoutRemovingIt() {
        MemberRepository repository = mock(MemberRepository.class);
        Member member = new Member(1, "First", "Last", "City", "+393331234567");
        when(repository.findByIdAndDeletedAtIsNull(1)).thenReturn(Optional.of(member));
        MemberService service = new MemberService(repository);

        service.deleteMember(1);

        assertThat(member.getDeletedAt()).isNotNull();
        verify(repository).save(member);
        verify(repository, never()).deleteById(1);
    }
}
